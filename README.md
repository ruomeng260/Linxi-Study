# 霖汐

平板上的专注陪伴学习 App。可以安排学习计划、交替专注与休息，在海景书桌前计时，并通过历史记录回顾学习进度。

## 下载与版本

- [下载 Android 完整版](https://github.com/ruomeng260/-/releases/latest)：在发布页的 Assets 中选择 APK。完整版包含若霖的动作、贴纸和语音，角色资源采用加密封装。
- **社区版**：由本仓库源码构建，不含私有角色素材。两个版本使用不同包名，学习记录不互通。

## 来源与许可

霖汐基于 [Goodtime](https://github.com/adrcotfas/goodtime) 修改，并非上游官方版本。原作者 Adrian Cotfas，原有版权声明保留。霖汐 2.2.4（2026-12-15）针对平板增加了学习计划、历史回顾、海景书桌与角色陪伴等功能。动画调度参考 [dsh-pet](https://github.com/PC2005-cloud/dsh-pet) 的分段动作思路。

本项目程序代码采用 [GNU GPL 第 3 版或任何后续版本](LICENSE)（`GPL-3.0-or-later`）。你可以按该许可使用、修改和再分发程序。程序不提供任何担保。第三方库、字体和其他独立作品遵循各自的许可。

## 在 Android 上运行

安装 JDK 21 和 Android SDK 37，将 ANDROID_HOME 指向 SDK 目录。在仓库根目录运行以下命令。

~~~sh
./gradlew :androidApp:assembleFdroidDebug
~~~

Windows 使用 gradlew.bat。APK 位于 androidApp/build/outputs/apk/fdroid/debug/。社区版包名为 cn.studyfocus.matepad.community，记录与完整版分开保存。

## 素材边界

社区版不附带若霖角色、动作、贴纸、录音、配音台词、角色图标和私有资源包。没有角色包时使用通用图标和海景，提醒使用系统声音。完整版中单独提供的角色美术与录音等独立素材不在上述代码许可范围内，未经权利人许可请勿另行提取、转载或商用。此说明不限制 GPL 授予的程序代码权利。

## 完整版构建差异

完整版使用 `cn.studyfocus.matepad` 包名、角色图标和对应的图标名称。媒体读取逻辑与社区版相同。构建自己的资源版时，请使用有权分发的素材和自己的签名：

1. 将素材按代码引用的相对路径放在 `private-media/` 下的 `startup/`、`travel/`、`sticker/` 和 `voice/` 目录中。
2. 安装 Python 的 `cryptography` 包，运行 `python scripts/pack-media.py <签名证书的SHA256十六进制摘要>`。生成的 `shared/src/androidMain/assets/linxi.lxp` 与签名证书绑定，不需要把私钥交给脚本。
3. 使用对应证书配置签名，运行 `./gradlew :androidApp:assembleFdroidRelease`。资源封装用于减少直接复制，不保证素材无法被提取。请勿提交私有素材、签名文件或本机配置。
