# HyperOS 深度集成套件

将一个 APK 导入 Theta，在插件设置中打开「HyperOS 深度集成套件」。需要 Root 和 LSPosed。两个功能默认关闭，开关在写入后回读确认。每次手势触发时重新读取对应设置。请在 Theta 和 LSPosed 中仅启用所需作用域，注意保留原槽位配置。

| 功能 | 作用域 | 使用条件 |
| --- | --- | --- |
| 长按电源键唤醒 Theta | 系统框架 system | 在 HyperOS 中将长按电源键设为唤起语音助理。支持快捷分发器的四参数和五参数版本，重复信号在成功后的 750 毫秒内合并。关机、SOS、双击与其他快捷动作保留。 |
| Google 一圈即搜 | 小爱 com.miui.voiceassist | 在系统允许小爱使用 Google 识屏且小爱服务有访问保护时，处理导航条或 Home 长按识屏请求。屏幕信息可能由系统提供给 Google，请按需开启。 |

不会修改默认助理、按键映射、系统服务或系统权限。不监听触摸事件。未找到对应系统接口、配置关闭或无法发起调用时保留原动作。设置页「已加载」表示插件已加载进对应进程，实际唤醒和识屏需在目标 ROM 上验证。停用时先关闭两个开关，再停用插件和对应作用域。

## 独立构建

使用 JDK 21、Android SDK 37 和仓库自带的 Gradle Wrapper。CI 固定使用 [Theta 7fc4e608](https://github.com/ByteJuno/Theta/commit/7fc4e60804bc0feda1758d23af2e74119e0e4bf7) 提供的 API Level 2 SDK 和插件扫描器。先在本仓库根目录准备 SDK。

~~~bash
git clone https://github.com/ByteJuno/Theta.git theta-host
git -C theta-host checkout --detach 7fc4e60804bc0feda1758d23af2e74119e0e4bf7
(cd theta-host && bash gradlew :sdk:publishToMavenLocal)
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
APK="$PWD/app/build/outputs/apk/release/app-release.apk"
(cd theta-host && bash gradlew :plugin-scanner:run --args="$APK")
~~~

未指定发布密钥时，Debug 和 Release 构建均使用调试签名，仅供本地测试。正式签名通过构建环境中的 HYPEROS_RELEASE_STORE_FILE、HYPEROS_RELEASE_STORE_PASSWORD、HYPEROS_RELEASE_KEY_ALIAS 和 HYPEROS_RELEASE_KEY_PASSWORD 单独配置。CI 默认只生成测试产物，不发布正式版本。

## 兼容性核对

1. 在 Theta 导入 APK，确认只出现一个插件和一个设置入口。首次使用时两个开关都应关闭。
2. 仅启用电源键唤醒并重新加载对应作用域，核对长按只唤起一次 Theta，其他按键动作继续由系统处理。
3. 关闭电源键开关，单独启用识屏，核对小爱作用域状态。系统缺少服务或权限时保留原行为。
4. 同时启用后重启相关进程，刷新设置并核对两个开关状态。最后关闭两个开关，验证原操作恢复。

功能参考 [Mangi-11/Eta](https://github.com/Mangi-11/Eta/tree/114ef8bd37534a30023d1cf698df48eb69abbb5a)。独立仓库和构建流程沿用 [Theta ColorOS 插件](https://github.com/ByteJuno/theta-plugin-coloros) 的组织方式。本插件仅适用于 HyperOS，具体机型兼容性待实机验证。
