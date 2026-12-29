package io.github.bytejuno.theta.plugin.hyperos

import android.app.LocaleManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

internal object HyperOsL10n {
    fun resolveLocale(context: Context? = null): Locale {
        if (context != null) {
            val appLocales = runCatching {
                context.getSystemService(LocaleManager::class.java)?.applicationLocales
            }.getOrNull()
            if (appLocales != null && !appLocales.isEmpty) {
                appLocales[0]?.let { return it }
            }
            val cfgLocales = runCatching { context.resources?.configuration?.locales }.getOrNull()
            if (cfgLocales != null && !cfgLocales.isEmpty) {
                cfgLocales[0]?.let { return it }
            }
        }
        return Locale.getDefault()
    }

    fun isChinese(locale: Locale = Locale.getDefault()): Boolean =
        locale.language.equals("zh", ignoreCase = true)

    fun isChinese(context: Context?): Boolean = isChinese(resolveLocale(context))

    fun tr(zh: String, en: String, context: Context? = null): String =
        if (isChinese(context)) zh else en

    @Composable
    fun isChineseUi(): Boolean {
        val config = LocalConfiguration.current
        val context = LocalContext.current
        val appLocales = runCatching {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales
        }.getOrNull()
        val locale = when {
            appLocales != null && !appLocales.isEmpty -> appLocales[0] ?: Locale.getDefault()
            !config.locales.isEmpty -> config.locales[0] ?: Locale.getDefault()
            else -> Locale.getDefault()
        }
        return isChinese(locale)
    }

    fun settingsTitle(context: Context? = null): String =
        tr("HyperOS 深度集成套件", "HyperOS Deep Integration Suite", context)

    fun settingsSummary(context: Context? = null): String = tr(
        "电源键唤醒 Theta、长按导航条使用 Google 一圈即搜",
        "Power-button wake for Theta and Google Circle to Search on nav long-press",
        context,
    )
}

@Composable
internal fun hyperOsUiTr(zh: String, en: String): String =
    if (HyperOsL10n.isChineseUi()) zh else en
