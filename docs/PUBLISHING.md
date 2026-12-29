# 音循：个人开发者在中国大陆和 Google Play 首次发布

适用项目：`com.pitchmate.studio`，版本 `1.1`（`versionCode 2`），最低 Android 10，目标 API 36。下面是发布准备，不代表已取得市场资质或已通过审核。各渠道会调整政策，提交当天请复核官方页面及后台提示。

**建议先并行做两件事**：向国内市场确认个人主体及单机工具的准入条件；在海外准备 Play 个人账号和封闭测试人选。等包名、签名方案、公开联系方式、隐私页面和对应源码确认后，再分发测试包。不要在公开仓库中放入身份证件、承诺函、测试者名单或签名材料。

## 1. 先确认渠道

| 目标 | 首先要做的事 | 提交物 |
| --- | --- | --- |
| 中国大陆 Android 市场 | 优先咨询华为应用市场的 Android APK 渠道，确认是否接受个人发布这款应用。 | 通常为正式签名 APK，另附所需的权属材料、个人承诺函、备案或单机说明等，以该平台为准。 |
| Google Play | 注册个人账号，完成身份、联系方式和设备验证，创建应用并选择分发地区。 | 使用上传密钥签名的 AAB，配置 Play 应用签名。 |

### 中国大陆：先确认个人准入，再准备资质

[工信部通知](https://www.miit.gov.cn/zwgk/zcwj/wjfb/tz/art/2023/art_920db564162e4312916a01bed6540ad8.html)涉及境内从事互联网信息服务的 APP 主办者。音循当前不声明 `INTERNET`，没有服务器、账号或广告；不能只据此认定所有渠道都免备案。涉及互联网信息服务时，先按属地主管部门及接入商指引办理并在[工信部备案系统](https://beian.miit.gov.cn/)核对。未来增加联网识曲、账号或云同步时需重新评估。

- [华为应用市场](https://developer.huawei.com/consumer/cn/appgallery/)：先核对[应用审核指南](https://developer.huawei.com/consumer/cn/doc/doccenter-submission/50104)与[资质审核要求](https://developer.huawei.com/consumer/cn/doc/doccenter-submission/80301)中的个人开发者承诺函、版权材料及类目限制。按[核准指引](https://developer.huawei.com/consumer/cn/doc/doccenter-submission/50130)确认符合定义后，才选择「您的APP为单机APP」。有这个选项不代表本应用一定获准上架。确认平台当前接收 Android APK 新应用，本工程不能直接生成原生 HarmonyOS 包。
- [小米暂不收录类应用](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1354)明确列出个人开发者身份发布的 APP。个人不要以小米作为默认首发渠道。满足主体要求后再核对[单机条件及承诺函](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1775)、[名称要求](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1796)和类目资质。单机豁免不等于主体豁免。
- 荣耀、OPPO、vivo、应用宝等分别咨询，不要套用其他市场的结论。开源许可证不能替代市场要求的权属证明。若渠道只收组织主体，先换渠道，不借用他人主体。

可发给平台的咨询：

> 我想以个人开发者身份在中国大陆首次发布 Android APK「音循」（com.pitchmate.studio），用途是人声和单音乐器音准练习。应用无联网权限、服务器、账号、广告或曲库，不提供音乐下载或分发。固定音和自由练习可独立离线使用。经用户授权，应用在本机分析麦克风及允许采集的播放音频，并可选查询其他播放器的歌曲信息和进度；不保存录音，不上传数据。请问是否接受个人提交此类新 APK？应选哪一类目？能否按单机应用申报？需要什么承诺函、软件著作权或其他权属材料？有无额外的麦克风、播放音频和通知使用权审核要求？

### 海外：Google Play 个人账号

1. [注册 Play 管理中心](https://support.google.com/googleplay/android-developer/answer/6112435?hl=zh-Hans)目前收取一次性 25 美元。本人完成验证，并按提示通过 Play 管理中心移动应用验证 Android 设备。确定开发者展示名、分发地区、定价、支持邮箱和默认语言。目前应用界面为简体中文，英文介绍应如实说明。
2. 完成下面的签名与资料准备，创建测试版本。可先做内部测试，再在「测试和发布 → 测试 → 封闭式测试」添加测试人员并发送加入链接。邀请名单不等于实际加入。建议邀请 15 至 20 人，留出中途退出的余量。
3. 对 **2023 年 11 月 13 日之后创建的个人账号**，申请时至少有 **12 人已连续加入封闭式测试至少 14 天**。让测试者实际使用应用，记录不同设备、权限拒绝、后台停止、耳机延迟及修复结果。内部测试不替代封闭测试。
4. 满足条件后在信息中心申请正式版发布权限，实事求是回答测试参与度、反馈与改进、目标受众和发布准备等问题。获批后仍需提交正式版本审核，满期不会自动上线。参见[测试规则](https://support.google.com/googleplay/android-developer/answer/14151465?hl=zh-Hans)。

普通手机新应用与更新自 2026 年 8 月 31 日起要求至少以 API 36 为目标。本项目 `targetSdk 36` 满足此项要求，提交时复查[目标 API 政策](https://support.google.com/googleplay/android-developer/answer/11926878?hl=zh-Hans)。

## 2. 发布前锁定身份和签名

1. 在目标平台确认「音循」、图标和包名可以使用。正式包名、开发者主体和著作权材料需对应。首次上传前决定是否保留 `com.pitchmate.studio`。后续新构建递增 `app/build.gradle` 中的 `versionCode`，两个市场统一管理版本号。
2. 在 Android Studio 打开根目录，选择 **Build → Generate Signed Bundle / APK**。选择 `app` 模块与 `release`，国内 APK 渠道选 APK，Play 选 Android App Bundle。首次按向导创建密钥库，放在工作区之外。将密钥库和密码分别安全备份，记录别名与应用签名证书 SHA-256 指纹。不要向聊天、仓库或 Issue 发送私钥、密码或密钥库。
3. 要在不同市场之间覆盖更新，必须先规划同一包名和兼容的应用签名证书。希望自行签国内 APK 并与 Play 同签时，首次配置 Play 应用签名应按[官方签名指南](https://developer.android.com/studio/publish/app-signing?hl=zh-cn)选用自己的应用签名密钥，另设上传密钥。上传密钥与 Google 实际分发 APK 所用的密钥是两个角色，不要混淆。自己签 APK 时使用应用签名密钥。
4. 使用 Android SDK Build Tools 的 `apksigner verify --verbose --print-certs <正式包.apk>` 检查 APK。对 AAB 使用 JDK `jarsigner -verify -verbose -certs <正式包.aab>` 并核对上传证书。通过签名校验不代表通过审核。调试版与正式版签名通常不同，不能直接覆盖；用独立测试机，卸载会丢失练习记录。

### 仅用于构建验证

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleRelease :app:bundleRelease
```

仓库不配置发布密钥。以上命令默认生成的 `app/build/outputs/apk/release/app-release-unsigned.apk` 和 `app/build/outputs/bundle/release/app-release.aab` **都没有签名，不是提审文件**。正式签名使用上面的向导，依据向导显示的输出路径取包。不要上传 `app-debug.apk`、源码压缩包或测试工程。

## 3. 备齐审核材料

- [ ] 按平台要求确认开发者或运营者名称、可公开的支持邮箱、可私下联系的隐私反馈渠道和生效日期。同步到[应用内政策](../app/src/main/assets/PRIVACY.md)、[英文译稿](PRIVACY.en.md)和公开的 HTTPS 页面，重新构建签名。当前的 GitHub 维护者和公开 Issue 仅用于源码反馈，不能替代正式联系方式。用未登录的浏览器从目标地区验证页面可访问，无地域限制、不可由访客编辑、不是 PDF。
- [ ] 检查[中文文案](LISTING.md)、[英文文案及审核说明](LISTING.en.md)、真实界面截图、图标、宣传图、内容分级、目标受众、广告和应用访问说明。不要声称支持所有播放器、能分离原唱或精准识别所有歌曲。审核素材不包含未授权音乐、专辑封面或真实用户信息。
- [ ] Play 管理中心的「应用内容」如实填写数据安全、用户数据及前台服务声明。区分本地访问与离开设备的数据收集。即使没有向外传输，也要核对最终成品、依赖和表单。参考[用户数据要求](https://support.google.com/googleplay/android-developer/answer/10144311?hl=zh-Hans)、[前台服务声明](https://support.google.com/googleplay/android-developer/answer/13392821?hl=zh-Hans)及[图片规格](https://support.google.com/googleplay/android-developer/answer/9866151?hl=zh-Hans)。
- [ ] 为前台服务的每种用途准备演示视频链接。只使用自有测试信号。若系统录屏与音频共享冲突，使用另一台设备拍摄操作，避免显示私人通知。

| 声明项 | 音循使用场景及审核演示 |
| --- | --- |
| `RECORD_AUDIO` / `FOREGROUND_SERVICE_MICROPHONE` | 用户点开始并授权，实时测量歌声或单音。切到播放器仍需持续显示偏差，中断会使正在练习的音高轨迹不连续。展示开始、后台状态、停止和系统麦克风指示消失。 |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | 仅跟随原曲时，用户每次确认系统共享，采集允许共享的播放音频作为参照，不采集屏幕画面。展示授权、对照、从系统停止共享后结束练习。 |
| `POST_NOTIFICATIONS` | 可跳过。通知显示状态和结束按钮，未允许时回到音循结束。 |
| 通知使用权 | 与普通通知不同，用户主动连接播放器后可选开启。查询活动媒体会话及播放进度，不读取通知正文。演示不开启时依然可以固定音练习。 |
| 本地文件 | 仅本地对照时使用系统选择器读取用户选定的同版音频，不扫描文件库。 |

## 4. 随每个分发版本提供对应源码

音循采用 [GPL-3.0-only](../LICENSE)。以下是按第 6(d) 条安排网络分发的操作建议，适用于向外部测试者提供安装包的阶段。仅公开持续变化的 `main` 或仅展示开源声明，无法保证接收者取得所装版本的对应源码。

1. 确认所有改动和构建配置已提交，从干净的提交构建。记录 `versionName`、`versionCode`、提交 SHA 和渠道。为每份不同源码打唯一且不移动的标签，例如 `v1.1-code2`（仅为示例，尚未发布）。有渠道差异时分别归档。
2. 提供能修改和重建该包的源码、资源、构建脚本、Gradle Wrapper 和说明。逐项核对一并分发的非系统库及其相应源码，例如 Commons Math 3.6.1，必要时随包提供匹配的依赖源码。保留第三方声明。`git archive` 只含已跟踪的仓库文件，不能代替此检查。不要公开正式签名私钥、密码或本机配置。
3. 在提供下载的位置旁明确标明对应源码的获取方式，不额外收费。可用 GitHub Releases 按版本提供可直接下载的源码归档及说明。核对渠道能否展示指引、目标地区能否访问，必要时提供可访问的镜像。维护下载地址并保留历史版本。应用内「练习设置 → 开源许可」可核对版本号、项目地址、GPL 及第三方声明。
4. 以未登录用户身份下载对应源码，在另一目录按说明构建核验。检查渠道条款与 GPL 是否兼容。无法满足许可条件时先处理，不要直接分发。

## 5. 真机验收和提交

- [ ] 至少在 Android 10 和较新 Android 真机测试，覆盖有线与蓝牙耳机、常用播放器、拒绝/撤销权限、后台暂停或切歌、切换练习模式、清空历史、锁屏和音频中断。
- [ ] 使用允许和禁止采集的播放器分别验证。区分能读取歌名、能取得音频、能同时录麦三个条件。用真人跟唱及单音乐器检查误差，不以单元测试结果宣传真实准确率。
- [ ] 从正式测试渠道安装，核对启动、升级签名及停止后释放麦克风。对照实际版本填写提交资料。先小范围测试，收集反馈，再申请正式发布。
- [ ] 归档每个渠道已提交的版本号、签名证书指纹、对应 Git 提交、审核反馈和商店文案。密钥及身份资料始终留在仓库之外。
