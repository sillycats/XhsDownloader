# 隐私声明 · Privacy Policy

**项目**：XhsDownloader（小红书笔记解析 / 下载 Android 客户端，包名 `com.xhs.downloader`）
**生效日期**：2026-12-14
**最近更新**：2026-12-14
**适用版本**：2.0（versionCode 11）及后续版本

---

## 一、一句话概括

**本应用没有服务器、没有账号体系、没有统计与广告 SDK；它不收集、不上传、不共享你的任何个人信息。所有数据都留在你自己的手机上，删除应用即全部清除。**

---

## 二、我们不收集什么

本应用**不收集、不请求、不存储、不上传**以下任何信息：

- 姓名、手机号、邮箱、身份证号、地址等身份信息；
- 通讯录、短信、通话记录、日历、应用列表；
- 精确位置、基站信息、Wi-Fi 列表、蓝牙设备；
- 设备唯一标识（IMEI、IMSI、Android ID、OAID、IDFA、MAC、序列号）；
- 相册 / 媒体库内容（应用**不申请**相册读取权限）；
- 相机、麦克风、传感器数据；
- 应用使用行为、点击埋点、页面浏览、崩溃日志、性能数据；
- 你在小红书 App 内的任何行为（本应用与小红书 App 完全隔离，不做跨应用读取）。

应用内**没有**以下组件：统计分析（如友盟、Firebase Analytics、Sensors）、广告 SDK、推送 SDK、崩溃收集（如 Bugly、Crashlytics）、社交登录 SDK、支付 SDK、热更新框架。

---

## 三、本机处理的数据清单

以下数据**只存在于你的设备本地**，不会离开设备（除下文第四节明确列出的、访问小红书服务器的请求外）：

| 数据 | 产生方式 | 存储位置 | 用途 | 删除方式 |
| --- | --- | --- | --- | --- |
| 剪贴板文本 | **仅当你点按「粘贴」按钮**时读取一次 | 不存储，直接填入输入框 | 免去手动输入分享链接 | 无需删除（不落盘） |
| 笔记 / 主页链接 | 你手动输入或粘贴 | 内存；解析中显示于界面 | 发起解析 | 关闭应用即消失 |
| 登录 Cookie | 你在应用内 WebView 登录时由页面写入 | 应用私有 WebView 存储（`/data/data/com.xhs.downloader/app_webview/`） | 维持登录态，读取需登录的公开页面 | 应用内「导入 Cookie」→「清除」；或清除应用数据 / 卸载 |
| 手动导入的 Cookie | 你粘贴的整行 Cookie 字符串 | 同上（WebView Cookie 存储） | 同上 | 同上 |
| 主题偏好 | 你在「主题」中选择的模式 | `SharedPreferences`（`xhs_settings`） | 记住白天 / 夜间 / 跟随系统 | 清除应用数据 / 卸载 |
| 解析结果 | 解析成功后临时保存 | 应用内存（`Session`），不落盘 | 跨页面传递预览数据 | 退出应用即释放 |
| 下载的媒体文件 | 你点「保存选中」后写入 | 公共目录 `Download/XHS/<笔记ID>_<标题>/` | 供你在文件管理器 / 相册中查看 | 用文件管理器删除该目录 |
| `note.json` / `meta.json` | 与媒体一起写入 | 同上目录 | 保留原始数据与下载结果，便于核对 | 同上 |
| 运行日志 | 解析过程中的状态文本 | 仅界面显示，不写文件、不上报 | 让你看到当前进度与错误原因 | 无需删除 |

> 说明：应用**不会**在后台读取剪贴板，**不会**监听剪贴板变化。仅在 Android 系统允许前台应用访问剪贴板的前提下，于你主动点按「粘贴」时读取一次。

---

## 四、网络请求与第三方数据流向

本应用发起的所有网络请求，目的都是**你的设备 ↔ 小红书服务器**之间的直接通信。**没有任何请求经过作者或第三方服务器。**

| 目标域名 | 请求内容 | 触发时机 |
| --- | --- | --- |
| `xhslink.com` | 短链重定向（HTTP HEAD/GET，跟随 302） | 你解析短链分享链接时 |
| `www.xiaohongshu.com` 等页面域名 | 加载笔记页 / 用户主页 HTML 与页面资源 | 你发起解析、扫描登录时 |
| `sns-webpic-*.xhscdn.com`、`sns-img-*.xhscdn.com` 等 | 缩略图与原图（携带 `Referer` 头） | 预览网格加载、全屏查看时 |
| `sns-video-*.xhscdn.com` 等 | 视频 / 实况视频文件（携带 `Referer` 头） | 你点「保存」或播放视频时 |

请知悉：

1. 上述请求会向小红书服务器暴露你的 **IP 地址、User-Agent、Cookie（若已登录）** 等信息。这些信息由**小红书**按其自身隐私政策处理，**不由本应用控制**。请查阅平台的《隐私政策》了解其处理规则。
2. 携带 `Referer` 是为了让图片 / 视频 CDN 正常返回资源（平台图床对无 Referer 请求返回 403），不包含任何额外个人标识。
3. 本应用声明 `usesCleartextTraffic="true"` 以兼容个别 CDN 的 HTTP 回退，但实际请求均优先使用 HTTPS；应用不含任何自建 HTTP 接口。
4. 应用**不启用**任何代理、VPN、数据上报或远程配置通道。你可以用抓包工具自行验证：除上述域名外没有其他出站连接。

---

## 五、权限清单与最小化说明

| 权限 | 是否敏感 | 用途 | 授予时机 | 拒绝后果 |
| --- | --- | --- | --- | --- |
| `INTERNET` | 普通 | 加载页面、下载媒体 | 安装时自动授予 | 无法解析与下载 |
| `ACCESS_NETWORK_STATE` | 普通 | 请求前判断网络是否可用，给出中文提示 | 安装时自动授予 | 无网络时会等待超时而非立即提示 |
| `WRITE_EXTERNAL_STORAGE`（`maxSdkVersion=28`） | 危险 | **仅 Android 9 及以下**写入公共下载目录 | 你点「保存」时弹窗申请 | Android 9 及以下无法保存到 `Download/XHS` |

- **Android 10 及以上不申请任何存储权限**：通过系统 `MediaStore` 写入 `Download/XHS`，这是 Android 官方推荐的无权限写入方式。
- 应用**未声明**：`CAMERA`、`RECORD_AUDIO`、`READ_CONTACTS`、`ACCESS_FINE_LOCATION`、`READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO`、`READ_PHONE_STATE`、`QUERY_ALL_PACKAGES`、`REQUEST_INSTALL_PACKAGES`、`SYSTEM_ALERT_WINDOW`、`READ_SMS` 等。
- `android:allowBackup="false"`：应用数据**不参与**系统 / 云备份，Cookie 与控制状态不会随备份外流。

---

## 六、数据共享、转让与公开披露

- **不共享**：本应用不向任何第三方提供你的数据（唯一的外部通信对象是小红书服务器，且仅限完成你主动发起的解析请求）。
- **不转让**：不存在企业合并、收购、破产清算等场景下的数据转移（因为本应用无任何数据可转移）。
- **不公开披露**：作者无法访问你的任何数据，因此不存在披露的可能。
- **无第三方 SDK 收集**：唯一的外部代码依赖为 UI 与图片加载库（AndroidX、Material、Glide），均为本地运行的库，不含埋点上报逻辑。

---

## 七、数据存储期限与删除

| 数据 | 保留期限 | 删除方式 |
| --- | --- | --- |
| Cookie、主题偏好 | 直到你清除或卸载应用 | 应用内「清除 Cookie」；系统「设置 → 应用 → 小红书解析下载 → 存储 → 清除数据」；卸载 |
| 已下载的媒体与 JSON | 直到你自行删除 | 文件管理器删除 `Download/XHS` 下的对应目录；卸载应用**不会**删除这些文件 |
| 内存中的解析结果 | 应用进程存活期间 | 关闭应用（从最近任务中划掉） |

> 提示：`Download/XHS` 属于公共目录，卸载应用后文件仍会保留，请自行清理。

---

## 八、你的权利

由于作者**不持有**你的任何数据，你无需向作者行使查阅、更正、删除、撤回同意等权利——你可以直接在设备上完成全部操作：

- **查阅**：Cookie 与主题偏好存于应用私有目录，可用系统「应用信息」查看占用；下载文件在 `Download/XHS`。
- **删除**：清除应用数据（删除 Cookie + 偏好）或卸载（同上）；删除下载目录（删除媒体）。
- **撤回授权**：在系统设置中撤销存储权限；停止使用即视为撤回全部同意。
- **可携带**：下载的文件为标准格式（`mp4` / `jpg` / `json`），可直接复制到任意设备。

如你对数据处理仍有疑问，可通过第九节的方式联系作者。

---

## 九、联系方式

- 首选：在本仓库提交 Issue（请勿在 Issue 中粘贴 Cookie、账号信息或完整个人信息）。
- 作者：sillycats · <https://github.com/sillycats>

---

## 十、儿童隐私

本应用不面向 14 周岁以下儿童，也不会有意收集儿童个人信息（实际上不收集任何人的信息）。若监护人发现未成年人使用本应用并存在不当行为，请引导其停止使用。

---

## 十一、第三方隐私政策

本应用的网络请求目标为小红书服务器，其个人信息处理行为适用平台自身的隐私政策，与本声明无关：

- 小红书隐私政策：<https://www.xiaohongshu.com/privacy>

建议你在使用前阅读该政策，了解平台如何处理你的 IP、Cookie、设备信息等数据。

---

## 十二、本声明的变更

1. 若未来版本新增任何联网上报、统计、账号或其他涉及个人信息的功能，作者将**先更新本声明**并在 [CHANGELOG](../CHANGELOG.md) 中说明，再发布对应版本。
2. 本声明更新后在仓库发布即生效；重大变更会在 README 与 Release Notes 中提示。
3. 你可以在仓库的提交历史中查看本文件的所有历史版本。

---

## English Summary (non-binding)

This app has **no backend, no analytics, no ads, no tracking**. It does **not collect or transmit any personal data**. Everything (WebView cookies, theme preference, downloaded media) stays on your device. The only outbound connections go **directly from your device to Xiaohongshu's servers** (`xhslink.com`, `xiaohongshu.com`, `*.xhscdn.com`) in order to load pages and fetch media you explicitly requested; those servers handle your IP address and cookies under **their own** privacy policy. Permissions are minimal: `INTERNET`, `ACCESS_NETWORK_STATE`, and `WRITE_EXTERNAL_STORAGE` (Android 9 and below only; Android 10+ uses MediaStore with no permission). Uninstalling the app removes all app data; downloaded files under `Download/XHS` remain until you delete them.
