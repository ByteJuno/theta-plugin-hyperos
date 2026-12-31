package io.github.bytejuno.theta.plugin.hyperos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.bytejuno.theta.plugin.hyperos.HyperOsHook.Feature
import io.github.bytejuno.thetacore.sdk.*
import io.github.bytejuno.thetacore.sdk.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HyperOsSuitePlugin : ThetaPlugin {
    override suspend fun onEnable(ctx: PluginContext) {
        ctx.register(HyperOsSettings(ctx))
    }
}

internal fun switchValue(raw: String): Boolean = when (raw.trim()) {
    "1" -> true
    "0", "null" -> false
    else -> error("Unexpected settings response")
}

internal class HyperOsSettings(private val ctx: PluginContext?) : SettingsPage {
    override val id = "hyperos_suite_settings"
    override val title: String get() = HyperOsL10n.settingsTitle(ctx?.appContext)
    override val summary: String get() = HyperOsL10n.settingsSummary(ctx?.appContext)

    @Composable
    override fun Content() {
        val pluginCtx = requireNotNull(ctx)
        var values by remember { mutableStateOf(emptyMap<Feature, Boolean>()) }
        var states by remember { mutableStateOf(emptyMap<String, HookRuntimeState>()) }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()

        fun refresh(change: Feature? = null, enable: Boolean = false) {
            if (busy) return
            busy = true
            error = false
            scope.launch {
                try {
                    states = withContext(Dispatchers.IO) {
                        pluginCtx.hooks.refresh().filter { it.id == pluginCtx.pluginId }.associate { it.target to it.state }
                    }
                    values = withContext(Dispatchers.IO) {
                        Feature.values().associateWith { feature ->
                            val cmd = if (feature == change) feature.updateCommand(enable) else feature.readCommand()
                            val result = pluginCtx.terminal.exec(cmd, mode = TerminalMode.ROOT, timeoutMs = 8_000L)
                            check(result.isSuccess)
                            val value = switchValue(result.stdout)
                            if (feature == change) check(value == enable && result.stdout.trim() != "null")
                            value
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    values = emptyMap()
                    error = true
                } finally {
                    busy = false
                }
            }
        }

        LaunchedEffect(pluginCtx) { refresh() }
        ThetaSettingsPage(title = hyperOsUiTr("HyperOS 深度集成套件", "HyperOS Deep Integration Suite")) {
            val tokens = ThetaUi.tokens
            val duration = if (tokens.isHyper) 220 else 200
            AnimatedVisibility(
                visible = busy,
                enter = expandVertically(tween(duration)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(120)),
            ) {
                ThetaLinearProgress(Modifier.fillMaxWidth())
            }
            ThetaSectionTitle(hyperOsUiTr("唤醒与识屏", "Wake & screen search"))
            ThetaCard {
                Feature.values().forEachIndexed { index, feature ->
                    if (index > 0) ThetaDivider()
                    val power = feature == Feature.POWER
                    ThetaSwitchRow(
                        title = if (power) {
                            hyperOsUiTr("长按电源键唤醒 Theta", "Long-press power key to wake Theta")
                        } else {
                            hyperOsUiTr("长按导航条使用 Google 一圈即搜", "Google Circle to Search on nav long-press")
                        },
                        subtitle = if (power) {
                            hyperOsUiTr(
                                "请先在系统中将长按电源键设为唤醒语音助理。关机和 SOS 操作不受影响。",
                                "Set long-press power key to launch voice assistant in system settings first. Power menu and SOS are unaffected.",
                            )
                        } else {
                            hyperOsUiTr(
                                "支持小爱接收的导航条和 Home 长按识屏。系统可能将屏幕内容提供给 Google。",
                                "Supports nav-bar and Home long-press routed through XiaoAi. The system may send screen contents to Google.",
                            )
                        },
                        checked = values[feature] == true,
                        enabled = !busy && feature in values,
                        onCheckedChange = { refresh(feature, it) },
                    )
                }
            }
            AnimatedVisibility(visible = error, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                ThetaText(
                    hyperOsUiTr(
                        "未能确认设置。请检查 Root 授权并刷新。",
                        "Unable to verify settings. Check Root permission and refresh.",
                    ),
                    color = tokens.error,
                    role = ThetaTextRole.BODY_SMALL,
                )
            }
            ThetaSectionTitle(hyperOsUiTr("作用域", "Scopes"))
            ThetaCard {
                Feature.values().forEachIndexed { index, feature ->
                    if (index > 0) ThetaDivider()
                    val status = when (states[feature.target]) {
                        HookRuntimeState.ACTIVE -> hyperOsUiTr("已加载", "Loaded")
                        HookRuntimeState.PENDING_RESTART -> hyperOsUiTr("等待进程重新加载", "Pending process reload")
                        HookRuntimeState.SCOPE_MISSING -> hyperOsUiTr("未授权作用域", "Scope not enabled")
                        HookRuntimeState.DISABLED -> hyperOsUiTr("已停用", "Disabled")
                        HookRuntimeState.QUARANTINED, HookRuntimeState.CIRCUIT_OPEN,
                        HookRuntimeState.ERROR -> hyperOsUiTr("请查看宿主诊断", "Check host diagnostics")
                        else -> hyperOsUiTr("尚未检测到", "Not detected")
                    }
                    val label = if (feature == Feature.POWER) {
                        hyperOsUiTr("系统框架", "System Framework")
                    } else {
                        hyperOsUiTr("小爱语音", "XiaoAi Voice")
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().animateContentSize(tween(duration))
                            .padding(horizontal = tokens.pageInset, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        ThetaText(
                            label,
                            modifier = Modifier.padding(end = 12.dp),
                            role = ThetaTextRole.BODY_MEDIUM,
                            fontWeight = FontWeight.SemiBold,
                        )
                        ThetaStatusBadge(status, positive = states[feature.target] == HookRuntimeState.ACTIVE)
                    }
                }
            }
            ThetaTonalButton(
                onClick = { refresh() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                ThetaText(hyperOsUiTr("刷新配置和运行状态", "Refresh settings & runtime status"))
            }
            ThetaHintText(
                hyperOsUiTr(
                    "请在 Theta 和 LSPosed 中启用需要的作用域。已加载仅代表插件进入目标进程，实际效果取决于系统版本和权限。",
                    "Enable the required scopes in both Theta and LSPosed. Loaded only indicates the hook entered the target process; actual behavior depends on ROM version and permissions.",
                ),
            )
        }
    }
}
