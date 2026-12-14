# 版权与知识产权声明 · Copyright & IP Notice

**项目**：XhsDownloader（小红书笔记解析 / 下载 Android 客户端）
**著作权人（代码部分）**：sillycats
**生效日期**：2026-12-14

---

## 一、代码的著作权归属与许可范围

1. 本项目**源代码、资源文件、构建脚本与文档**（以下统称“本项目代码”）的著作权归 **sillycats** 所有，受《中华人民共和国著作权法》《计算机软件保护条例》及国际著作权公约保护。
2. 本项目代码依据 **PolyForm Noncommercial License 1.0.0** 授权使用，完整条款见 [LICENSE](../LICENSE)。要点：
   - 允许：**非商业目的**的阅读、学习、修改、构建与分发（含修改版）；
   - 禁止：**任何商业目的**的使用、分发或提供服务；
   - 义务：分发时必须随附许可条款（或链接）与 `Required Notice: Copyright (c) 2026 sillycats` 声明；不得移除或篡改版权、许可与作者标识；不得暗示作者为你的衍生作品背书。
3. **人身权不转移**：署名权、修改权、保护作品完整权等著作人身权不因本许可而转移。你可以修改代码，但**不得**声称原始版本由你所创作。
4. 本项目**曾以内测 / 自用形式存在**，其早期版本、截图、测试记录同样适用本声明。
5. 本项目**未使用**任何“开源项目二次封装”的形态：代码为独立编写，参考的是公开可观察的网页数据结构与通用 Android 开发实践，未复制、未再分发任何第三方源代码。

## 二、笔记内容的权利归属（本项目不主张任何权利）

1. 通过本工具访问、解析、下载的**一切笔记内容**——文字、图片、视频、实况图、音频、封面、标签、评论、用户昵称与头像、IP 属地等——其著作权、邻接权、商标权、肖像权、个人信息权益均归**原发布者、平台方或其他权利人**所有。
2. 本项目**不是**内容平台，**不存储、不缓存、不托管、不代理、不分发**任何平台内容；作者**从未**、也**不会**收集或转售任何笔记数据。
3. 本项目**不授予**你对任何笔记内容的任何许可。你下载内容的合法性，取决于你与权利人之间是否存在授权，或你的使用是否落入**合理使用**（《著作权法》第二十四条）等法定例外。
4. **明确禁止**将下载内容用于：商业使用、公开传播、二次发布、印制售卖、数据集构建与售卖、模型训练、去水印后冒充原创、以及任何可能损害原作者人身权或财产权的行为。
5. 你应在合理使用范围内**保留原作者署名与来源信息**，不得删除、遮挡、篡改平台或作者的水印、标识与署名。

## 三、商标、标识与名称

1. **小红书 / RED / Xiaohongshu** 及相关文字、图形标识是其权利人的**商标或注册商标**。本项目在名称、文档中的提及，仅为**说明技术研究对象与兼容性**，属于描述性使用，**不表示**任何授权、合作、认可或关联关系。
2. 本项目**未使用**平台官方 Logo、官方图标、官方字体、官方素材、官方 UI 截图作为项目资源。应用图标为独立绘制的通用图形（圆角矩形 + 播放三角），不构成对任何官方标识的摹仿。
3. **Android、Google Play** 是 Google LLC 的商标；**Gradle** 是 Gradle, Inc. 的商标；**GitHub** 是 GitHub, Inc. 的商标。本项目对上述名称的使用仅为指称相应技术或平台。
4. 你**不得**以本项目名义注册商标、抢注域名，或使用本项目名称、作者名义进行宣传、背书、招商。

> 合规建议：若你计划将本项目用于**公开分发**（如应用商店、公众号、短视频推广），建议自行更名（去掉平台名称）并使用自有图标与签名，以降低商标混淆与平台投诉风险。本项目文档中的名称仅用于描述其技术用途。

## 四、第三方组件许可

本项目在运行时与测试时使用以下第三方开源组件。它们**各自适用其原始许可**，不受本项目的 PolyForm 许可影响。二次分发构建产物时，必须保留各组件的版权声明与许可文本。

| 组件 | 版本 | 许可证 | 主要义务 |
| --- | --- | --- | --- |
| AndroidX AppCompat (`androidx.appcompat:appcompat`) | 1.6.1 | Apache License 2.0 | 保留版权与许可声明；附 NOTICE（如有）；不得使用其商标背书 |
| AndroidX RecyclerView (`androidx.recyclerview:recyclerview`) | 1.3.2 | Apache License 2.0 | 同上 |
| Material Components for Android (`com.google.android.material:material`) | 1.11.0 | Apache License 2.0 | 同上 |
| Glide (`com.github.bumptech.glide:glide`) | 4.16.0 | BSD-3-Clause / MIT / Apache-2.0（多许可） | 保留版权与许可声明；不得以作者名义背书 |
| JUnit (`junit:junit`) | 4.13.2 | Eclipse Public License 1.0 | 仅测试期依赖，不进入发布产物 |
| org.json (`org.json:json`) | 20240303 | JSON License（"The Software shall be used for Good, not Evil"） | 仅测试期依赖；保留版权声明 |
| AndroidX Test Runner / Core / Ext-JUnit | 1.5.2 / 1.5.0 / 1.1.5 | Apache License 2.0 | 仅测试期依赖 |
| Gradle Wrapper | 8.7 | Apache License 2.0 | 保留 `gradle-wrapper.jar` 中的许可信息 |

补充说明：

1. 上述组件均为**通用基础库**（UI、图片加载、JSON、测试），不含任何平台专有代码、不含任何抓取 / 逆向能力。
2. Apache-2.0 组件同时授予你专利许可；若你针对该组件发起专利诉讼，其专利许可将终止。
3. 各组件的完整许可文本可在其官方仓库或构建产物的 `META-INF` 目录中查阅。
4. 本项目**未使用**任何 GPL / AGPL / SSPL 等强传染性许可的组件，因此你的衍生作品不会被强制要求开源；但本项目自身的 PolyForm 非商业条款仍然有效。

## 五、不包含第三方程序与不进行反向工程的声明

1. 本项目**不包含**：小红书官方客户端的代码、资源、SDK、证书、私有接口定义、加密算法实现、加固壳或任何被提取的二进制片段。
2. 本项目**不进行**：APK 反编译、协议逆向、私有 API 抓包复刻、签名算法破解、证书固定绕过、代码注入官方客户端。
3. 本项目的页面数据读取依赖**页面已向浏览器公开**的 `window.__INITIAL_STATE__` 对象，属于浏览器环境下可正常访问的公开数据，不构成对技术措施的规避。
4. 若权利人认为本项目的某项实现**超出技术中立范围**，请依 [DISCLAIMER 第八节](DISCLAIMER.md#八侵权投诉与下架流程) 提出，作者将**善意评估并可能直接移除**相关功能，无需争议前置程序。

## 六、二次开发与衍生作品

1. 你可以在 PolyForm 非商业条款下修改本项目并分发衍生版本，但必须：
   - 保留 `LICENSE`、`Required Notice` 行与原作者署名；
   - 在显著位置说明“基于 sillycats/XhsDownloader 修改”；
   - 不改变、不弱化原有的非商业限制；
   - 不新增违反 [DISCLAIMER](DISCLAIMER.md) 禁止用途的功能（批量抓取、风控绕过、商业变现等）。
2. **禁止**：移除署名后改名发布、以闭源商业产品形态分发、将本项目代码作为付费课程的“独家源码”销售。
3. 衍生作品产生的任何法律风险由衍生作者自行承担，原作者**不承担**任何连带责任。

## 七、侵权通知与删除

1. 作者尊重他人知识产权，接受**著作权、商标权、专利权、商业秘密、个人信息权益**等各类权利投诉。
2. **投诉专用邮箱：3679265780@qq.com**（标题请注明“侵权投诉”）。这是本项目**唯一**对外公开的权利投诉渠道；该邮箱仅用于接收侵权投诉与下架请求，不提供技术支持、不解答使用问题（使用问题请走仓库 Issue）。
   投诉时请一并提供：
   - 权利人的身份证明与联系方式（代理投诉请附授权书）；
   - 权属证明：作品原始链接、创作时间、著作权登记证书或其他可证明权属的材料；
   - 涉嫌侵权内容在本仓库中的**具体位置**（文件路径、行号、功能描述）；
   - 侵权说明与具体要求（删除、修改、停止分发等）；
   - 声明所提供信息真实、你系权利人或经合法授权，并愿意承担不实陈述的法律责任。
3. 收到完整材料后，作者将在 **7 个工作日内**核实；确认存在风险的，将**立即删除或修改**相关内容（可能包括移除特定功能、删除文档、归档或下线仓库），处理结果会回复告知。
4. 本项目**不存储、不托管、不分发**任何平台内容，因此投诉通常不涉及内容层面的删除；如投诉针对功能实现，作者将本着善意原则评估并可能直接移除相关功能，无需争议前置程序。
5. 除本邮箱外，也可通过仓库 Issue（标题注明“侵权投诉”）提交，但**请勿**在公开 Issue 中披露个人敏感信息与完整权属材料。
6. 作者保留对**恶意投诉**追究责任的权利。

## 八、免责与准据法

1. 本声明不构成对任何权利的放弃，也不构成对任何担保的作出。免责与责任限制条款见 [DISCLAIMER](DISCLAIMER.md) 第六、七节与 [LICENSE](../LICENSE) 的 “No Liability” 条款。
2. 本声明适用中华人民共和国大陆地区法律；争议解决方式同 [DISCLAIMER 第十三节](DISCLAIMER.md#十三适用法律与争议解决)。

---

## English Summary (non-binding)

Source code, resources and documentation are **Copyright (c) 2026 sillycats**, licensed under the **PolyForm Noncommercial License 1.0.0** (non-commercial use only; keep the copyright notice and the `Required Notice` line when redistributing). All note content accessed through this tool — text, images, videos, live photos, audio, covers, comments, user profiles — **remains the property of its respective rights holders**; this project claims **no** rights over it, hosts and distributes **no** platform content, and grants **no** license to it. **Xiaohongshu / RED** and related marks are trademarks of their owners; references here are descriptive only and imply **no** affiliation or endorsement. Third-party libraries (AndroidX, Material Components, Glide, JUnit, org.json, AndroidX Test, Gradle Wrapper) remain under **their own** licenses (Apache-2.0, BSD-3-Clause/MIT, EPL-1.0, JSON License). This project contains **no** official client code, resources, SDKs or extracted binaries, and performs **no** reverse engineering or protection circumvention. Rights holders may request removal via the issue tracker; verified requests will be handled within a reasonable period.
