# 霖汐

平板上的专注陪伴学习 App。可以安排学习计划、交替专注与休息，在海景书桌前计时，并通过历史记录回顾学习进度。

## 下载与版本

- [下载 Android 完整版](https://github.com/ruomeng260/-/releases/latest)：在发布页的 Assets 中选择 APK。完整版包含若霖的动作、贴纸和语音，角色资源采用加密封装。
- **社区版**：由本仓库源码构建，不含私有角色素材。两个版本使用不同包名，学习记录不互通。

## 来源与许可

基于 [Goodtime](https://github.com/adrcotfas/goodtime) 修改，保留上游版权声明。Goodtime 及其衍生代码的许可见 [COPYING.md](COPYING.md) 和各源文件声明，仓库初始的 [Apache 2.0 文本](LICENSE) 不替代这些声明。动画调度参考 [dsh-pet](https://github.com/PC2005-cloud/dsh-pet) 的分段动作思路。

## 在 Android 上运行

安装 JDK 21 和 Android SDK 37，将 ANDROID_HOME 指向 SDK 目录。在仓库根目录运行以下命令。

~~~sh
./gradlew :androidApp:assembleFdroidDebug
~~~

Windows 使用 gradlew.bat。APK 位于 androidApp/build/outputs/apk/fdroid/debug/。社区版包名为 cn.studyfocus.matepad.community，记录与完整版分开保存。

## 素材边界

社区版不附带若霖角色、动作、贴纸、录音、配音台词、角色图标和私有资源包。没有角色包时使用通用图标和海景，提醒使用系统声音。完整版单独分发。请勿将私有素材、签名文件或本机配置提交到仓库。
