# 安全策略 · Security Policy

## 一、支持范围

| 版本 | 状态 |
| --- | --- |
| 2.0（versionCode 11） | 当前版本，接受安全报告 |
| ≤ 1.9 | 不再单独修复，建议升级到最新版 |

本项目为个人维护的非商业项目，**不承诺**修复时限，但会对**可验证的真实问题**优先处理。

## 二、如何报告安全问题

**请勿**通过公开 Issue 报告可被利用的问题。

- 通过 GitHub 的 **Private vulnerability reporting**（仓库 → Security → Report a vulnerability）提交；若不可用，请先开一个**不含细节**的 Issue 说明“需要私下沟通安全事项”，作者会给出私密渠道。
- 报告中请包含：受影响版本、影响描述、复现步骤或 PoC、可能的后果、你的修复建议（可选）。

**请勿**在报告中附带：真实 Cookie、`xsec_token`、他人账号信息、他人笔记内容。测试请使用你自己的测试账号。

## 三、处理流程

1. **确认**：作者在合理期限内复现并确认问题（可能请你补充信息）。
2. **修复**：确认后在仓库中修复，必要时发布新版本。
3. **公开**：修复发布后再公开细节；如果你希望署名，请在报告中说明。
4. **不收取费用**：本项目无漏洞赏金。

## 四、安全设计要点（供审计参考）

| 项目 | 现状 |
| --- | --- |
| 服务器与上报 | 无后端、无统计、无崩溃上报、无远程配置 |
| 数据外发 | 仅访问小红书页面 / CDN 与 `xhslink.com`；用抓包工具可验证无其他出站连接 |
| 凭据存储 | Cookie 仅存于应用私有 WebView 存储；`allowBackup=false`，不参与系统 / 云备份 |
| 组件暴露 | 仅 `MainActivity` 为 `exported=true`（启动入口），其余 Activity 均为 `exported=false` |
| WebView 注入 | 不使用 `addJavascriptInterface`；数据读取通过 `evaluateJavascript` 注入只读脚本 |
| 文件访问 | 未开启 `setAllowFileAccess` / `setAllowUniversalAccessFromFileURLs` 等高风险开关 |
| 下载落盘 | Android 10+ 走 `MediaStore`；旧版本仅申请 `WRITE_EXTERNAL_STORAGE`（`maxSdkVersion=28`） |
| 敏感文件 | 仓库 `.gitignore` 已排除 `*.jks`、`*.keystore`、`keystore.properties`、`*.apk`、`build/` |

## 五、已知风险与使用建议

1. **Cookie 等同于账号密码**：在已 root 或被植入恶意软件、或安装了恶意输入法 / 无障碍服务的设备上，Cookie 可能被读取。请在**可信设备**上使用，不要在多人的共用设备上登录。
2. **`usesCleartextTraffic="true"`**：为兼容个别 CDN 的 HTTP 回退而保留。实际请求优先 HTTPS，但如果你在强制 HTTPS 的合规环境中使用，建议在 `AndroidManifest.xml` 中改为 `false` 并重新构建。
3. **`MIXED_CONTENT_ALWAYS_ALLOW`**：让页面在 HTTPS 中加载 HTTP 子资源，用于平台页面兼容。若出现证书异常或代理中间人环境，请先排查网络环境是否被劫持。
4. **不要在不可信网络下登录**：公共 Wi-Fi、可疑代理环境下，即使 HTTPS 也可能被中间人攻击（如设备被安装了恶意根证书）。
5. **使用你自己的签名**：作者不发布预编译 APK。从第三方渠道获取的安装包可能被二次打包、插入后门，风险由该渠道承担，请自行校验签名与哈希。
6. **不要提交凭据**：向仓库提交 Issue / PR 时，注意不要带上 Cookie、`xsec_token`、个人邮箱、真实笔记链接。

## 六、范围外

以下**不属于**本项目安全漏洞，请理解：

- 平台方的风控、限流、登录校验、账号限制（属平台策略）；
- 因设备已 root、系统 WebView 被篡改、安装了恶意应用导致的问题；
- 解析失败、下载失败等功能性问题（请走普通 Issue）；
- 平台页面结构调整导致的功能失效（请走普通 Issue）；
- 用户自行修改代码、使用第三方构建产物导致的问题。
