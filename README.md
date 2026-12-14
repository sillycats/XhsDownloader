<div align="center">

# XhsDownloader

**小红书笔记解析 / 下载 Android 客户端**

把小红书（Xiaohongshu / RED）分享链接里的**视频、图集、实况图**解析出来，先预览、再手动勾选保存到手机。

版本 `2.0`（versionCode 11） · 最低 Android 7.0（API 24） · targetSdk 34 · Java 17

![Platform](https://img.shields.io/badge/Android-7.0%2B-3DDC84)
![Version](https://img.shields.io/badge/version-2.0-FF2442)
![License](https://img.shields.io/badge/license-PolyForm%20Noncommercial%201.0.0-blue)
![Language](https://img.shields.io/badge/language-Java%2017-orange)

</div>

---

> ## ⚠️ 使用前必读
>
> 1. **本项目是个人学习与技术研究用的第三方工具，与小红书（行吟信息科技（上海）有限公司）及其关联公司无任何隶属、合作、授权或代理关系。** 本项目不是官方客户端，也不代表官方立场。
> 2. **仅限个人非商业使用**：个人学习、技术研究、个人资料离线备份。**禁止**商业使用、批量抓取、二次分发、售卖、代下载牟利、绕过付费或权限、去除水印与作者署名。详见 [LICENSE](LICENSE) 与 [docs/DISCLAIMER.md](docs/DISCLAIMER.md)。
> 3. **所有笔记内容（文字、图片、视频、实况图）的著作权均归原作者或权利人所有**，本项目不主张任何权利，也不存储、不托管、不中转任何平台内容。
> 4. 代码按“现状”提供，**不附带任何担保**；使用本工具产生的全部风险与法律责任由使用者自行承担。请先阅读 [免责声明](docs/DISCLAIMER.md)、[隐私声明](docs/PRIVACY.md)、[版权与知识产权声明](docs/COPYRIGHT.md)。
> 5. 若你是权利人并认为本项目侵害了你的合法权益，请通过 [侵权投诉流程](docs/DISCLAIMER.md#八侵权投诉与下架流程) 联系我们，核实后将立即处理。

---

## 目录

- [功能特性](#功能特性)
- [环境要求](#环境要求)
- [快速开始](#快速开始)
- [使用方式](#使用方式)
- [工作原理](#工作原理)
- [权限与数据流](#权限与数据流)
- [项目结构](#项目结构)
- [测试](#测试)
- [已知限制](#已知限制)
- [合规与法律声明](#合规与法律声明)
- [第三方组件](#第三方组件)
- [参与贡献](#参与贡献)
- [许可证](#许可证)

---

## 功能特性

| 能力 | 说明 |
| --- | --- |
| 三类笔记解析 | 视频（`video`）、图集（`normal`）、实况图（`live`，静态帧 + 关联视频） |
| 先预览后保存 | 解析结果以 3 列缩略图展示，**不会自动下载**，确认后再保存 |
| 勾选下载 | 支持逐项勾选、全选 / 取消全选，只下载选中的媒体；实况图按“图片 + 视频”整体处理 |
| 用户主页批量解析 | 解析用户主页链接，读取公开笔记列表，勾选后批量解析 |
| 上滑自动翻页 | 列表滑到底部自动加载下一页，按笔记 ID 去重，直到“已加载全部” |
| 全屏查看 / 播放 | 图片双指缩放、双击放大、拖动；视频内嵌播放；实况图静态帧 → 播放 → 回到静态帧 |
| 媒体链接复制 | 批量复制、复制全部、长按单项复制、全屏页复制当前项；自动去重，每行一条 |
| 主题切换 | 跟随系统 / 夜间 / 白天，持久化保存，全应用语义色统一 |
| Cookie 导入 | 扫码登录（应用内 WebView）或手动导入浏览器 Cookie；弹窗高度自适应且封顶 |
| 失败可恢复 | 网络超时 / DNS / SSL / 空间不足等错误中文化提示，解析与保存支持重试 |
| 状态保持 | 旋转屏幕不重建页面，解析进度、分页位置、勾选状态不丢失 |
| 下载去重 | 同一笔记重复保存覆盖旧文件，不产生 `01 (1).jpg` 副本 |

## 环境要求

| 项目 | 要求 |
| --- | --- |
| 运行环境 | Android 7.0（API 24）及以上，targetSdk 34 |
| 构建工具 | Android Studio（Ladybug 或更新版本）、JDK 17、Android SDK Platform 34 |
| Gradle | 8.7（仓库已内置 wrapper，无需本机安装） |
| AGP | 8.5.2 |
| 依赖 | AndroidX AppCompat / RecyclerView、Material Components、Glide |

## 快速开始

### 1. 克隆与构建

```bash
git clone https://github.com/sillycats/XhsDownloader.git
cd XhsDownloader

# 方式一：命令行构建 Debug 包
./gradlew :app:assembleDebug

# 方式二：Android Studio 直接打开工程目录，Run 'app'
```

产物路径：`app/build/outputs/apk/debug/app-debug.apk`

生成正式包时请使用**你自己的签名**，不要把签名文件与密码提交到仓库：

```bash
./gradlew :app:assembleRelease
# 通过 Android Studio 的 Signing Configs 或 apksigner 手动签名
```

### 2. 安装

1. 将 APK 传到手机（数据线、网盘、文件传输均可）。
2. 手机上点开 APK，按提示允许「安装未知来源应用」。
3. 打开「小红书解析下载」。

> 若手机已安装**同包名但不同签名**的旧版本，需先卸载再安装，否则会提示签名冲突。

## 使用方式

完整操作手册（含每个按钮的行为、错误码含义、常见问题）见 **[docs/USAGE.md](docs/USAGE.md)**。以下是最短路径：

1. 小红书 App 打开笔记 → 分享 → 复制链接。
2. 回到本应用，粘贴整段分享文案（也支持纯短链或带 `xsec_token` 的笔记链接）。
3. 点「解析链接」→ 自动进入解析结果页。
4. 勾选需要的图片 / 视频 / 实况图，点「保存选中 (N)」→ 文件写入 `Download/XHS/`。

保存目录结构：

```text
Download/XHS/<笔记ID>_<标题>/
├── video.mp4            # 视频笔记
├── cover.jpg            # 视频封面
├── images/01.jpg        # 图集 / 实况图静态帧
├── images/01_live.mp4   # 实况图关联视频（与 01.jpg 一一对应）
├── note.json            # 页面返回的原始笔记 JSON
└── meta.json            # 标题、作者、类型、文件清单、下载结果
```

需要登录时：主界面「扫码登录」（应用内扫码，推荐）或「导入 Cookie」（从浏览器复制整行 Cookie）。

## 工作原理

小红书网页由站内 JavaScript 生成请求签名，本项目**不逆向、不修改、不模拟官方客户端**，而是复用系统 WebView 以桌面 UA 加载公开页面，让页面自身的 JS 完成签名，再从页面状态对象中读取公开数据：

```text
分享链接 / 短链
      │  HTTP 跟随重定向（xhslink.com → 目标地址 / 登录页 redirectPath）
      ▼
规范化 URL（笔记 ID + xsec_token）        ShareLink
      │
      ▼
隐藏 WebView 加载页面（桌面 UA，复用 Cookie）  WebLoader
      │  轮询注入 JS 读取 window.__INITIAL_STATE__
      ├─ 笔记页：note.noteDetailMap → 笔记 JSON
      └─ 主页：user.* 笔记列表（兼容 notes / noteList / 嵌套数组），必要时从 DOM 补全
      │  滚到底部触发页面自身无限滚动 → 重读列表 → 按笔记 ID 去重追加
      ▼
JSON 归一化（视频 / 图集 / 实况图，多 CDN 备用地址、封面、实况视频）  NoteParser
      │
      ▼
预览（3 列缩略图，Glide 带 Referer 加载）  PreviewActivity
      │  勾选 → 保存
      ▼
下载（HttpURLConnection 带 Referer）        Downloader
      │  Android 10+ → MediaStore 写入 Download/XHS（无需存储权限）
      │  Android 9- → 公共下载目录（WRITE_EXTERNAL_STORAGE）
      ▼
video.mp4 / images/*.jpg / images/*_live.mp4 / note.json / meta.json
```

关键设计：

- **不碰签名算法**：页面 JS 自己生成签名，因此无需跟随平台更新签名逻辑。
- **不绕过访问控制**：需要登录的页面就走正常的登录流程；不解析私密、仅自己可见、已删除的笔记。
- **不内置任何账号凭据**：Cookie 只存在于本机 WebView 存储中，由用户自己提供。

## 权限与数据流

| 权限 | 用途 | 说明 |
| --- | --- | --- |
| `INTERNET` | 加载页面、下载媒体 | 必需 |
| `ACCESS_NETWORK_STATE` | 请求前判断网络状态 | 普通权限 |
| `WRITE_EXTERNAL_STORAGE` | 写入公共下载目录 | **仅 Android 9 及以下**（`maxSdkVersion=28`） |

- 不申请相机、麦克风、通讯录、定位、相册读取等权限。
- 网络请求只访问：小红书网页（`xiaohongshu.com`）、短链（`xhslink.com`）、图片 / 视频 CDN（`*.xhscdn.com`）。
- **无统计 SDK、无广告 SDK、无崩溃上报、无自建服务器**；应用数据不出本机。详见 [docs/PRIVACY.md](docs/PRIVACY.md)。

## 项目结构

```text
XhsDownloader/
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/xhs/downloader/
│       │   │   ├── MainActivity.java        主界面：输入、解析、主题、登录入口、底部信息
│       │   │   ├── ProfileActivity.java     用户主页笔记列表、分页加载、批量解析
│       │   │   ├── PreviewActivity.java     预览网格、勾选、复制链接、保存
│       │   │   ├── ViewerActivity.java      全屏查看 / 视频播放 / 实况播放
│       │   │   ├── LoginActivity.java       应用内扫码登录
│       │   │   ├── ShareLink.java           分享文案 / 短链 / xsec_token 识别与还原
│       │   │   ├── WebLoader.java           隐藏 WebView 加载、JS 注入、轮询、失败诊断
│       │   │   ├── NoteParser.java          笔记 JSON 归一化（视频 / 图集 / 实况）
│       │   │   ├── ProfilePage.java         主页列表解析与按 ID 去重合并
│       │   │   ├── Downloader.java          媒体下载、MediaStore 落盘、空间检查、重试
│       │   │   ├── PreviewItems.java        笔记 → 扁平预览项
│       │   │   ├── PreviewSelection.java    勾选统计与按笔记汇总待下载媒体
│       │   │   ├── PreviewLinks.java        媒体直链生成、去重、排序
│       │   │   ├── Session.java             跨页面传递解析结果（避开 Binder 限制）
│       │   │   ├── ThemeManager.java        主题模式持久化与 AppCompat 映射
│       │   │   ├── Errors.java              异常 → 可读中文提示
│       │   │   ├── Network.java / ClipboardText.java / Images.java
│       │   │   ├── CookieDialogSizing.java  Cookie 弹窗高度计算
│       │   │   └── ZoomImageView.java       图片缩放控件
│       │   └── res/                         布局、颜色（含 values-night）、图标、主题
│       ├── test/                            JVM 单元测试（42 项）
│       └── androidTest/                     设备端 UI 冒烟测试
├── docs/
│   ├── USAGE.md          完整使用手册
│   ├── DISCLAIMER.md     免责声明
│   ├── PRIVACY.md        隐私声明
│   └── COPYRIGHT.md      版权与知识产权声明
├── LICENSE
├── CONTRIBUTING.md
├── SECURITY.md
└── CHANGELOG.md
```

## 测试

```bash
./gradlew :app:testDebugUnitTest        # JVM 单元测试（42 项）
./gradlew :app:connectedDebugAndroidTest # 设备端 UI 冒烟测试（需连接设备 / 模拟器）
```

单元测试覆盖的核心纯逻辑（不依赖 Android 运行时）：

| 测试类 | 覆盖内容 |
| --- | --- |
| `NoteParserTest` | 视频 / 图集 / 实况图归一化（真实样本） |
| `ShareLinkTest` | 分享文案、短链、`redirectPath`、`xsec_token`、主页链接识别 |
| `PreviewItemsTest` | 媒体类型、视频封面、实况图与关联视频配对 |
| `PreviewSelectionTest` | 默认全选、勾选 / 取消、实况整体处理、多笔记汇总 |
| `PreviewLinksTest` | 直链生成、顺序、去重、勾选过滤、兜底 |
| `ProfilePageTest` | 主页分页解析、按 ID 去重追加 |
| `CookieDialogSizingTest` | 弹窗高度封顶与自适应 |
| `ThemeManagerTest` | 三种主题模式与 AppCompat 映射 |
| `ErrorsTest` | 超时 / DNS / 存储异常映射 |
| `DownloaderSpaceTest` | 空间检查、可重试判定 |

## 已知限制

- **解析依赖网页结构**：小红书调整页面结构或 `__INITIAL_STATE__` 字段时，解析可能失效，需要跟进适配。
- **签名校验**：页面签名由站内 JS 生成，低版本系统 WebView 过于陈旧时可能失败，请保持「Android System WebView」为最新版本。
- **主页列表范围**：只包含页面返回的公开笔记；置顶、私密、已删除的笔记不会出现。
- **风控**：高频解析可能触发平台的登录校验或限流，这是平台策略，本项目不做规避。
- **不支持**：私密笔记、仅自己可见、付费内容、直播回放、评论区图片等非公开资源。

## 合规与法律声明

本项目包含**完整且独立的**法律文本，请在使用、分发、二次开发前逐项阅读：

| 文档 | 内容 |
| --- | --- |
| [LICENSE](LICENSE) | PolyForm Noncommercial License 1.0.0（源码公开、仅限非商业使用） |
| [docs/DISCLAIMER.md](docs/DISCLAIMER.md) | 免责声明：非官方、用途限制、禁止行为、无担保、责任限制、赔偿、投诉与下架流程 |
| [docs/PRIVACY.md](docs/PRIVACY.md) | 隐私声明：零收集、数据清单、权限说明、第三方数据流向、删除方式 |
| [docs/COPYRIGHT.md](docs/COPYRIGHT.md) | 版权与知识产权声明：代码权利归属、内容权利归属、商标声明、第三方组件许可、**权利投诉专用邮箱** |

> **权利人投诉**：请使用 [版权声明第七节](docs/COPYRIGHT.md#七侵权通知与删除) 公布的专用邮箱（邮件标题注明“侵权投诉”）。为保证作者个人隐私，该邮箱**只在版权声明中公布**，源码与安装包中不含任何邮箱地址；核实后 7 个工作日内删除或下架相关内容。

摘要（不构成对上述文本的替代）：

- 你只能将本工具用于**个人、非商业**目的；不得用于批量抓取、二次分发、售卖或任何形式的商业化。
- 下载的内容**仅限个人离线备份**，不得公开传播、不得用于训练商业模型、不得去除水印或署名后再次发布。
- 使用者应自行遵守《中华人民共和国网络安全法》《数据安全法》《个人信息保护法》《著作权法》《民法典》《计算机软件保护条例》以及小红书用户协议与社区规范。
- 本项目**不提供**任何小红书内容、账号、接口或数据服务，也**不承担**因使用本工具产生的任何直接或间接损失。

> **商标声明**：小红书、RED、 Xiaohongshu 及相关标识为其权利人的商标或注册商标。本项目名称、描述中的提及仅用于说明兼容性与技术研究对象，**不表示任何授权、认可或关联**。本项目自带图标为独立绘制的通用图形，未使用官方 Logo 或官方素材。

## 第三方组件

| 组件 | 版本 | 许可证 |
| --- | --- | --- |
| AndroidX AppCompat | 1.6.1 | Apache-2.0 |
| AndroidX RecyclerView | 1.3.2 | Apache-2.0 |
| Material Components for Android | 1.11.0 | Apache-2.0 |
| Glide | 4.16.0 | BSD-3-Clause / MIT / Apache-2.0 |
| JUnit | 4.13.2 | EPL-1.0 |
| org.json | 20240303 | JSON License |
| AndroidX Test (runner / core / ext-junit) | 1.5.2 / 1.5.0 / 1.1.5 | Apache-2.0 |

各组件的完整许可条款随依赖分发；二次分发时请保留其版权与许可声明。详见 [docs/COPYRIGHT.md](docs/COPYRIGHT.md#四第三方组件许可)。

## 参与贡献

欢迎提交 Issue 与 Pull Request，但请先阅读 [CONTRIBUTING.md](CONTRIBUTING.md)。**以下类型的贡献不会被合入**：批量爬取、并发爬虫、账号池、验证码 / 风控绕过、付费内容获取、去水印、代理或云端解析服务、任何商业化改造。

安全问题请按 [SECURITY.md](SECURITY.md) 私下报告，不要公开提交可利用的 Issue。

## 许可证

本项目源码以 **PolyForm Noncommercial License 1.0.0** 公开：可自由阅读、学习、修改并用于**非商业**目的；**禁止任何商业用途**。

> 注意：这是「源码公开 + 非商业许可」（source-available），并非 OSI 定义的开源许可。选择它的原因是本工具涉及第三方平台内容与账号凭据，宽松许可会显著放大滥用与侵权风险。如需其他许可安排（含商业授权），请通过 Issue 联系作者。

```
Required Notice: Copyright (c) 2026 sillycats
Licensed under the PolyForm Noncommercial License 1.0.0.
```

---

<div align="center">

**仅供个人学习与技术研究 · 请尊重创作者版权与平台规则**

</div>
