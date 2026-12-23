# RD Cafe

非官方 [Rhythm Cafe](https://rhythm.cafe) Android 客户端，使用 Kotlin 与 Jetpack Compose 构建。

## 功能

- 首页展示每日 Blend 推荐与探索入口
- 谱面搜索：支持关键词、难度与标签筛选，支持分页加载与回到顶部
- 谱面详情：曲绘、曲师、谱师、难度、BPM、玩家数、标签、简介与相关信息
- 点击标签直接按标签搜索
- 使用 Discord 账号登录，查看个人资料、所属群组与审核状态
- 我的谱面：查看自己提交的全部谱面（含待审核、已拒绝与隐藏），支持编辑、删除与在 RDAndroid 编辑器中打开
- 群组管理：查看成员、生成邀请码、调整成员角色
- 谱面审核：查看待审核队列、提交通过 / 拒绝 / 保留意见
- 「通知下载到移植版」：通过 `rdandroid://silent?url=<编码后的 HTTPS 地址>&id=<谱面 ID>` 让 RDAndroid 移植版通过通知下载安装
- 「在编辑器中打开」：通过 `rdandroid://open?url=<编码后的 HTTPS 地址>` 在 RDAndroid 编辑器中打开谱面
- 中文界面下将常见标签与难度显示为中文

## 界面

- 三套设计方案可在设置中切换并持久化：
  - **MIUI**：基于 [Miuix](https://github.com/top.yukonga/miuix) 0.9.4
  - **麻薯**：基于 [mochi-compose](https://github.com/feice11/mochi-compose) 0.5.10
  - **iOS**：基于 mochi-compose 的 iOS 风格组件
- 外观支持跟随系统 / 浅色 / 深色
- MIUI 与麻薯方案支持动态取色（Monet），可独立开关
- 适配平板 / 宽屏：搜索页在宽屏下使用列表 + 详情双栏布局
- 自适应启动图标，包含单色主题图标（Android 13+）

## 技术栈

| 项目 | 版本 |
| --- | --- |
| Kotlin | 2.4.21 |
| Android Gradle Plugin | 9.2.1 |
| Jetpack Compose BOM | 2026.09.00 |
| Miuix | 0.9.4 |
| Mochi Compose | 0.5.10 |
| OkHttp | 4.12.0 |
| kotlinx.serialization | 1.12.0 |
| Coil | 3.7.0 |

- `minSdk` 26，`targetSdk` / `compileSdk` 37
- 网络层使用 OkHttp，JSON 使用 kotlinx.serialization
- 图片加载使用 Coil

## 项目结构

```
.
├── app/                     # Android 应用模块（Compose UI、ViewModel、导航）
│   └── src/main/kotlin/io/github/cyf112233/rdcafe/
│       ├── data/            # 应用容器与偏好设置
│       ├── ui/
│       │   ├── page/        # Miuix 方案页面
│       │   ├── mochi/       # 麻薯 / iOS 方案页面
│       │   ├── component/   # 通用组件与标签本地化
│       │   ├── navigation/  # 路由与导航
│       │   ├── theme/       # 主题与动态取色
│       │   └── viewmodel/   # 页面 ViewModel
│       └── MainActivity.kt
├── core/                    # 纯 Kotlin 逻辑模块（无 Android 依赖）
│   └── src/main/kotlin/cafe/rdcafe/core/
│       ├── api/             # Rhythm Cafe API 与 Django-Bridge 协议
│       ├── auth/            # 登录会话存储
│       ├── http/            # HTTP 引擎与工具
│       ├── model/           # 数据模型、查询与 Payload
│       ├── repo/            # 账号 / 群组 / 谱面 / 审核 / Daily Blend 仓库
│       ├── state/           # 搜索状态控制
│       └── util/            # 文本工具
└── gradle/                  # 版本目录与 Wrapper
```

两套界面共用 `core` 模块与 ViewModel，仅 UI 组件与主题不同。

## 构建

环境要求：

- JDK 21
- Android SDK（`compileSdk 37`，`buildToolsVersion 37.0.0`）
- 项目自带 Gradle Wrapper（Gradle 9.8.2）

```bash
# 运行核心逻辑测试
./gradlew :core:test

# 构建 Debug APK
./gradlew :app:assembleDebug

# 构建 Release APK
./gradlew :app:assembleRelease
```

Debug APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。

### Release 签名

签名文件不包含在仓库中。构建时会按以下顺序查找签名配置：

1. 环境变量 `RDCAFE_SIGNING_DIR` 指定的目录
2. 仓库父目录下的 `rdcafe-signing/` 目录

该目录需包含 `keystore.properties`（`storeFile`、`storePassword`、`keyAlias`、`keyPassword`）以及对应的 keystore 文件。未找到配置时，release 构建会生成未签名 APK。

## 说明

- 本项目为非官方第三方客户端，与 Rhythm Cafe 官方无关。
- 谱面及相关内容版权归原作者所有。
- 登录通过 Discord OAuth 在 WebView 中完成，会话信息仅保存在本机。
- 依赖库遵循各自的开源许可：Miuix、Mochi Compose、OkHttp、Coil、AndroidX 等。

## 许可证

本项目基于 [MIT License](LICENSE) 开源。
