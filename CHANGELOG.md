# 更新日志 · Changelog

版本号与 `app/build.gradle` 中的 `versionName` / `versionCode` 对应。日期未标注的条目为历史版本按功能迭代整理。

## 未发布（main 分支）

**隐私调整：移除源码内的作者邮箱**

- 删除 `MainActivity.sendEmail()` 与 `mailto:` 跳转逻辑，源码、布局、字符串资源中不再出现任何邮箱地址。
- 主界面底部信息卡片：移除可点击的“邮箱”条目，改为展示项目仓库地址；作者署名统一为 `sillycats`。
- “侵权处理”文案改为引导至项目仓库 Issue，与文档保持一致。
- `MainFooterSmokeTest` 同步改为校验项目仓库地址，不再断言邮箱。
- 权利投诉专用邮箱**仅保留**在 [docs/COPYRIGHT.md 第七节](docs/COPYRIGHT.md#七侵权通知与删除)，便于权利人被发现并第一时间联系处理。

## 2.0（versionCode 11）

**新增：媒体链接复制**

- 解析结果页底部新增「复制链接」，按勾选批量复制；勾选栏新增「复制全部」；长按缩略图复制单项。
- 全屏查看页顶部新增「复制链接」，复制当前项（实况图包含静态帧与实况视频两条）。
- 新增 `PreviewLinks`（链接生成、顺序、去重）与 `ClipboardText`（剪贴板写入兜底），核心逻辑独立可测。
- 复制内容为纯链接文本、每行一条；同一地址自动去重；解析器的备用 CDN 只取第一条。
- 复制与保存互不干扰：复制不改变勾选状态、不触发下载；保存过程中复制按钮临时禁用。
- 新增 `PreviewLinksTest`（7 项），JVM 单元测试共 42 项。

## 1.9（versionCode 10）

**界面统一**

- 新增 `SectionCard` / `TextAction` 样式，输入卡片、运行状态卡片、底部信息卡片统一圆角、描边与背景；文字按钮统一尺寸、主题色与按压反馈。
- 预览缩略图增加点击水波纹。

**状态与异常**

- 解析失败显示「重试解析」按钮，可直接重试上一次输入。
- 发起解析、保存前检查网络，无网络直接提示。
- 新增 `Errors` 统一中文提示：网络超时、DNS / 网络不可用、SSL 失败、存储空间不足等；HTTP 错误保留状态码。
- 预览保存部分失败时结果对话框新增「重试」；主页读取失败对话框新增「重试 / 去登录」。
- 下载前检查剩余空间，低于 20MB 提前提示；瞬时网络错误自动重试一轮，HTTP 4xx、HTML 拦截页、空间不足不重试。

**状态保持与性能**

- 主界面、用户主页、预览页增加 `configChanges`，旋转屏幕不重建页面，解析 / 分页 / 下载 / 勾选状态保持。
- 缩略图回收时取消 Glide 请求，降低内存与流量占用。
- 隐藏 WebView 按页面复用，退出时销毁。

**工程与测试**

- 新增 `Errors`、`Network` 工具类；新增 `ErrorsTest`（4 项）、`DownloaderSpaceTest`（3 项），JVM 测试共 35 项。

## 1.8（versionCode 9）

- 主界面滚动区底部新增信息卡片：功能简介、版权声明、隐私声明、侵权处理、作者与联系方式、版本信息。
- 邮箱通过 `ACTION_SENDTO mailto:` 打开邮件应用，捕获 `ActivityNotFoundException` 并提示。
- 版本号运行时由 `BuildConfig.VERSION_NAME / VERSION_CODE` 拼接，不写死。

## 1.7（versionCode 8）

- 输入框上方新增「粘贴 / 清空」紧凑文字按钮，使用主题色，不遮挡输入框。
- 「粘贴」读取系统剪贴板，空剪贴板给出提示；「清空」清空并保持焦点；解析过程中随其他操作一起禁用。

## 1.6（versionCode 7）

- 新增预览网格勾选下载：缩略图默认全选，可逐项切换，显示已选数量与全选 / 取消全选。
- 实况图按“图片 + 实况视频”整体处理。
- `Downloader.save` 新增 `mediaToSave` 参数，只下载勾选媒体；`note.json` / `meta.json` 仍保存。
- 新增 `PreviewSelection`、`PreviewSelectionTest`。

## 1.5（versionCode 6）

- 新增主题切换：跟随系统 / 夜间模式 / 白天模式，持久化并即时生效。
- 主题基类改为 `Theme.MaterialComponents.DayNight`，新增 `values-night/colors.xml` 语义色。
- 新增 `ThemeManager`、`ThemeManagerTest`、`ThemeSmokeTest`。

## 1.4（versionCode 5）

- Cookie 导入弹窗改为自定义对话框：说明与输入区放入 `ScrollView`，高度按内容测量后封顶（屏幕 55%，预留 300dp 给标题 / 按钮 / 系统栏，最小 140dp），底部按钮固定可见。
- 新增 `CookieDialogSizing`、`CookieDialogSizingTest`。

## 1.3（versionCode 4）

- 用户主页笔记网格改为 3 列（`GridLayoutManager spanCount=3`），卡片封面高度 126dp，勾选框 34dp。

## 1.2（versionCode 3）

- 用户主页支持上滑自动加载更多：滚动隐藏 WebView 触发页面自身无限滚动，重读列表并按笔记 ID 去重追加。
- 加载失败可点击重试；新增 `ProfilePage`、`ProfilePageTest`。

## 1.1（versionCode 2）

- 新增预览页：3 列缩略图、类型 / 作者 / 发布时间信息、编号、下载目录入口。
- 新增全屏查看页：图片缩放拖动、视频播放、实况图静态帧 + 播放。
- 新增 `PreviewActivity`、`ViewerActivity`、`WebLoader`、`ZoomImageView`。

## 1.0（versionCode 1）

- 首个版本：分享链接 / 短链解析，视频、图集、实况图三类笔记归一化与下载。
- `WebView` 加载公开页面读取 `window.__INITIAL_STATE__`，`HttpURLConnection` 带 `Referer` 下载。
- Android 10+ 通过 `MediaStore` 写入 `Download/XHS`，旧版本写公共下载目录。
- 支持扫码登录与应用内 Cookie 导入。

---

完整变更记录见仓库提交历史。
