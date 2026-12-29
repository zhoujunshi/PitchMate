# 音循：Android 首次发布清单

适用项目：`com.pitchmate.studio`，版本 `1.1`（`versionCode 2`），最低 Android 10，目标 API 36。下面是发布准备，不代表已取得市场资质或已通过审核。各渠道会调整政策，提交当天请复核官方页面及后台提示。

## 1. 先确认发布主体和渠道

| 目标 | 首先要做的事 | 提交物 |
| --- | --- | --- |
| 中国大陆 Android 市场 | 先询问目标市场是否接受该主体、音准练习工具类目和单机应用。各平台要求不同。 | 通常为正式签名 APK，另附软著或其他权属材料、备案或允许的豁免材料等，以该平台为准。 |
| Google Play | 注册个人或组织账号，完成身份、联系方式和适用的设备验证，创建应用并选择分发地区。 | 使用上传密钥签名的 AAB，配置 Play 应用签名。 |

**中国大陆。** [工信部备案系统](https://beian.miit.gov.cn/)用于办理和查询相关备案。备案通知针对在境内从事互联网信息服务的 APP 主办者。音循当前不声明 `INTERNET`，没有后台服务器、账号或广告；不要据此直接断言所有渠道均免备案。向市场说明：音频处理、歌曲信息查询和历史均在本机完成，其他播放器独立运行，固定音与自由练习完全不依赖播放器。确认是否可按单机应用申报、是否要提供承诺函；涉及互联网信息服务时先按属地主管部门及接入商指引办理备案。未来增加联网识曲、账号或云同步时需重新评估。

- [小米暂不收录类应用](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1354)明确列出个人开发者身份发布的 APP。个人不要以小米作为默认首发渠道。满足主体要求后再核对[单机条件及承诺函](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1775)、[名称要求](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1796)和类目资质。单机豁免不等于主体豁免。
- 华为、荣耀、OPPO、vivo、应用宝等应分别核对面向 Android APK 的分发规则，不要混用不同市场的要求。本工程不能直接生成原生 HarmonyOS 软件包。
- 可直接咨询渠道：「我们拟以个人 / 企业主体上架音准练习工具。无联网权限，无服务器、广告或曲库，音频仅本机实时处理；用户可授权查询本机播放进度。是否接受此主体及类目？单机申报、软著或其他权属证明各需什么材料？」

**Google Play。** [注册 Play 管理中心](https://support.google.com/googleplay/android-developer/answer/6112435?hl=zh-Hans)目前一次性收取 25 美元。对 2023 年 11 月 13 日之后创建的个人账号，先做内部验证，再组织封闭式测试：申请时至少 12 名测试者已连续加入至少 14 天，收集真实使用反馈并申请正式版发布权限。内部测试不替代封闭测试，满期也不会自动上线。见[测试规则](https://support.google.com/googleplay/android-developer/answer/14151465?hl=zh-Hans)和[目标 API 要求](https://support.google.com/googleplay/android-developer/answer/11926878?hl=zh-Hans)。

## 2. 发布前锁定身份和签名

1. 在目标平台确认「音循」、图标和包名可以使用。正式包名、开发者主体和著作权材料需对应。首次上传前决定是否保留 `com.pitchmate.studio`。后续版本递增 `app/build.gradle` 中的 `versionCode`。
2. 在 Android Studio 打开根目录，选择 **Build → Generate Signed Bundle / APK**。选择 `app` 模块与 `release`，国内 APK 渠道选 APK，Play 选 Android App Bundle。首次按向导创建密钥库，放在工作区之外。将密钥库和密码分别安全备份，记录别名与应用签名证书 SHA-256 指纹。不要向聊天、仓库或 Issue 发送私钥、密码或密钥库。
3. 要在不同市场之间覆盖更新，必须先规划同一包名和兼容的应用签名证书。希望自行签国内 APK 并与 Play 同签时，首次配置 Play 应用签名应按[官方签名指南](https://developer.android.com/studio/publish/app-signing?hl=zh-cn)选用自己的应用签名密钥，另设上传密钥。上传密钥与 Google 实际分发 APK 所用的密钥是两个角色，不要混淆。自己签 APK 时使用应用签名密钥。
4. 使用 Android SDK Build Tools 的 `apksigner verify --verbose --print-certs <正式包.apk>` 检查 APK。对 AAB 使用 JDK `jarsigner -verify -verbose -certs <正式包.aab>` 并核对上传证书。通过签名校验不代表通过审核。调试版与正式版签名通常不同，不能直接覆盖；用独立测试机，卸载会丢失练习记录。

### 仅用于构建验证

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:lintRelease :app:assembleRelease :app:bundleRelease
```

仓库不配置发布密钥。以上命令默认生成的 `app/build/outputs/apk/release/app-release-unsigned.apk` 和 `app/build/outputs/bundle/release/app-release.aab` **都没有签名，不是提审文件**。正式签名使用上面的向导，依据向导显示的输出路径取包。不要上传 `app-debug.apk`、源码压缩包或测试工程。

## 3. 备齐审核材料

- [ ] 运营主体全称、支持邮箱、隐私问题的非公开联系方式、隐私政策生效日期。把真实信息同步到[应用内政策](../app/src/main/assets/PRIVACY.md)和公开的 HTTPS 页面，重新构建签名。现在的 GitHub 维护者和公开 Issue 仅用于源码项目反馈，不能替代正式联系方式。用未登录的浏览器从目标地区验证页面可访问，无地域限制、不可由访客编辑、不是 PDF。
- [ ] 检查[商店文案](LISTING.md)、真实界面截图、图标、宣传图、内容分级、目标受众、广告和应用访问说明。不要声称支持所有播放器、能分离原唱或精准识别所有歌曲。审核素材不包含未授权音乐、专辑封面或真实用户信息。
- [ ] Play 管理中心的「应用内容」如实填写数据安全、用户数据及前台服务声明。区分本地访问与离开设备的数据收集。即使没有向外传输，也要核对最终成品、依赖和表单。参考[用户数据要求](https://support.google.com/googleplay/android-developer/answer/10144311?hl=zh-Hans)、[前台服务声明](https://support.google.com/googleplay/android-developer/answer/13392821?hl=zh-Hans)及[图片规格](https://support.google.com/googleplay/android-developer/answer/9866151?hl=zh-Hans)。
- [ ] 为前台服务的每种用途准备演示视频链接。只使用自有测试信号。若系统录屏与音频共享冲突，使用另一台设备拍摄操作，避免显示私人通知。

| 声明项 | 音循使用场景及审核演示 |
| --- | --- |
| `RECORD_AUDIO` / `FOREGROUND_SERVICE_MICROPHONE` | 用户点开始并授权，实时测量歌声或单音。切到播放器仍需持续显示偏差，中断会使正在练习的音高轨迹不连续。展示开始、后台状态、停止和系统麦克风指示消失。 |
| `FOREGROUND_SERVICE_MEDIA_PROJECTION` | 仅跟随原曲时，用户每次确认系统共享，采集允许共享的播放音频作为参照，不采集屏幕画面。展示授权、对照、从系统停止共享后结束练习。 |
| `POST_NOTIFICATIONS` | 可跳过。通知显示状态和结束按钮，未允许时回到音循结束。 |
| 通知使用权 | 与普通通知不同，用户主动连接播放器后可选开启。查询活动媒体会话及播放进度，不读取通知正文。演示不开启时依然可以固定音练习。 |
| 本地文件 | 仅本地对照时使用系统选择器读取用户选定的同版音频，不扫描文件库。 |

## 4. 真机验收和提交

- [ ] 至少在 Android 10 和较新 Android 真机测试，覆盖有线与蓝牙耳机、常用播放器、拒绝/撤销权限、后台暂停或切歌、切换练习模式、清空历史、锁屏和音频中断。
- [ ] 使用允许和禁止采集的播放器分别验证。区分能读取歌名、能取得音频、能同时录麦三个条件。用真人跟唱及单音乐器检查误差，不以单元测试结果宣传真实准确率。
- [ ] 从正式测试渠道安装，核对启动、升级签名及停止后释放麦克风。对照实际版本填写提交资料。先小范围测试，收集反馈，再申请正式发布。
- [ ] 归档每个渠道已提交的版本号、签名证书指纹、对应 Git 提交、审核反馈和商店文案。密钥及身份资料始终留在仓库之外。
