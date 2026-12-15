# 霖汐 Linxi Study | 安卓平板专注计时与学习陪伴

把平板变成一张海边书桌。选好今天的任务，开一轮 25 分钟的番茄钟，和若霖一起自习。窗外的天色随时间变化，收工时可以回看每轮专注和任务进度。

**[下载 Android 完整版](https://github.com/ruomeng260/Linxi-Study/releases/latest)** · [画面与功能](#画面与功能) · [若霖共创素材](creator-kit/README.md) · [参与开发](CONTRIBUTING.md)

![霖汐实际界面：海景书桌、番茄钟、若霖和今日任务](docs/screens/day.jpg)

**Linxi Study** is a Pomodoro timer and study companion for Android tablets. Plan your tasks, share a seaside desk with Ruolin, and review your focus sessions at the end of the day. The interface is in Chinese. The community build excludes the character and voice pack.

## 关于这个项目

霖汐是我利用业余时间给自己做的平板学习 App，开发过程中使用了 **OpenAI Codex 中的 GPT** 辅助编写代码、排查问题和完善功能。我想在学习时有一张安静的海边书桌，抬头看看时间，也能看到若霖在旁边翻书。

**适配提醒：目前只在我自己的 MatePad 上验证过，不保证其他平板完全适配，也可能存在尚未发现的 Bug。**

欢迎[反馈问题](https://github.com/ruomeng260/Linxi-Study/issues/new?template=bug.md)、分享建议，也欢迎一起画动作、做配音、改代码。

如果霖汐陪你度过了一段自习时间，欢迎给项目点个 Star，或把[项目主页](https://github.com/ruomeng260/Linxi-Study)分享给一起备考的朋友。请分享官方发布页，方便大家获取新版和核对安装包。

![霖汐启动画面：若霖在月光下的海边窗前回头](docs/screens/cover.jpg)

## 下载与版本

- [下载 Android 完整版](https://github.com/ruomeng260/Linxi-Study/releases/latest)：在发布页的 Assets 中选择 APK。完整版包含若霖的动作、贴纸和语音，角色资源采用加密封装。
- **社区版**：由本仓库源码构建，不含私有角色素材。两个版本使用不同包名，学习记录不互通。

## 为什么叫霖汐和若霖

> 若岁大旱，用汝作霖雨。
>
> 出自[《尚书·商书·说命上》](https://zh.wikisource.org/zh-hans/說命上)

商王武丁任用傅说时，把贤臣的辅佐比作大旱之年盼来的透雨。我从这句话里取了「若」和「霖」两个字，给书桌旁的姑娘起名 **若霖**，借的是「如同甘霖」的意思。学不进去的时候，有人轻轻说一句「先做一道，我陪你」，也许就够你重新拿起笔了。

**霖汐**的「霖」和若霖同出一典，「汐」则是傍晚涨起的潮水。窗外是海，桌上是计时器。潮水有涨有落，学习也有专注和休息。一轮结束，抬头看看海，等下一轮开始再翻一页书。

这两个名字里，一个藏着我想要的陪伴，一个藏着我想过的学习节奏。

## 画面与功能

以下为 2.2.4 完整版画面。社区版没有若霖的角色动画和语音。

### 从今天的第一轮开始

点左上角设定今日目标，从「今日任务」里选一件事，或直接点表盘开始。计时中点一下暂停，再点继续。桌面下方上滑可以展开完整计划，「固定安排」适合放每周重复的学习提醒。

| 想做什么 | 在书桌上怎么操作 |
| --- | --- |
| 再学一分钟 | 从时间数字向上滑，需在计时方案中启用加时。 |
| 跳过或结束 | 从数字向左、右滑跳过当前阶段，向下滑结束。松手前滑回起点可取消。 |
| 切换学习与休息 | 从屏幕两侧中下部向内短滑。习惯单手使用时，可以只保留一侧。 |

### 一轮结束之后

| 专注完成 | 进入休息 |
| --- | --- |
| ![完成面板显示本轮专注时长](docs/screens/finish.jpg) | ![休息时表盘切换为浅蓝色，若霖起身活动](docs/screens/break.jpg) |

专注结束后可以查看本轮时长，接着进入短休息或长休息。「记录与回顾」按时间列出每轮的时长、标签、备注和暂停时间。「今日回顾」把专注轮数、每日目标和任务完成情况放在一起，方便决定明天先做什么。保存的回顾可以从计划里按日期找回。

### 同一扇窗，不同的天色

| 清晨下雨 | 黄昏阴云 |
| --- | --- |
| ![雨丝落在清晨的海面前](docs/screens/rain.jpg) | ![黄昏的暖光映在木桌上，已开启减少动态](docs/screens/evening.jpg) |
| **晴夜** | **雪夜** |
| ![月光照亮海面，桌灯亮起](docs/screens/night.jpg) | ![夜空飘雪，窗内亮着暖灯](docs/screens/snow.jpg) |

书桌会随时段和天气改变天空、海面与室内光线。想让画面更安静，可以开启「减少动态」。在「工具与设置 → 书桌与外观 → 应用图标」里还可以切换「窗边若霖」与「眨眼读书」。

### 认识看板娘：若霖（Ruòlín）

> 又走神啦？先做一道，我陪你。

**霖汐**是这款 App 的名字，**若霖**是住在附近、刚上大学的看板娘。她是你的学习搭子，偶尔也当一回小监督。她喜欢听歌、到处逛，碰上有趣的校园小事，总忍不住跟你多聊两句。有时候明明是她先催你收心，最后却是她自己聊得最起劲。

专注时若霖坐在书堆旁看书，休息时会起身、伸懒腰或喝茶。完整版包含 36 段动作视频和 334 条语音。在「设置 → 书桌陪伴 → 语音陪伴」中可以按场景试听，也可以关闭自动播放。

<img src="docs/screens/actions.jpg" width="640" alt="若霖从坐姿阅读到起身活动的动作预览">

### 若霖动态表情包

| 听首歌吧 | 今天就到这儿 | 拿下啦！ | 认真记笔记 |
| :---: | :---: | :---: | :---: |
| ![听歌](creator-kit/stickers/listening.gif) | ![晚安](creator-kit/stickers/sleep.gif) | ![捧杯](creator-kit/stickers/trophy.gif) | ![写字](creator-kit/stickers/write.gif) |

[下载 4 张 GIF 原图](creator-kit/README.md#动态表情包) · [署名及非商业使用许可](creator-kit/LICENSE.md)

## 一起制作

想给若霖设计一个新动作？可以先画「读到一半抬头看海，再低头翻书」的三个关键姿势，不必一开始就交完整视频。[共创区](creator-kit/README.md)提供旅行装三视图、Q 版设定和合成音色样本。欢迎在 [Issues](https://github.com/ruomeng260/Linxi-Study/issues) 贴草图或讨论想法，也可以直接提交 Pull Request。

**共创素材仅限署名、非商业使用，禁止盗卖、转售、付费分发和其他商用。** 具体范围见[素材许可](creator-kit/LICENSE.md)。该限制不适用于 GPL 程序代码。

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

社区版 APK 不打包若霖素材，使用通用图标、海景和系统提示音。仓库中的 `creator-kit/` 和 `docs/screens/` 是独立的共创参考与展示资料，不会编入社区版。除明确公开的参考素材外，完整版中的其余角色原画、动作、配音及资源包未授权提取或再分发。此说明不限制 GPL 授予的程序代码权利。

## 完整版构建差异

完整版使用 `cn.studyfocus.matepad` 包名、角色图标和对应的图标名称。媒体读取逻辑与社区版相同。构建自己的资源版时，请使用有权分发的素材和自己的签名：

1. 将素材按代码引用的相对路径放在 `private-media/` 下的 `startup/`、`travel/`、`sticker/` 和 `voice/` 目录中。
2. 安装 Python 的 `cryptography` 包，运行 `python scripts/pack-media.py <签名证书的SHA256十六进制摘要>`。生成的 `shared/src/androidMain/assets/linxi.lxp` 与签名证书绑定，不需要把私钥交给脚本。
3. 使用对应证书配置签名，运行 `./gradlew :androidApp:assembleFdroidRelease`。资源封装用于减少直接复制，不保证素材无法被提取。请勿提交私有素材、签名文件或本机配置。
