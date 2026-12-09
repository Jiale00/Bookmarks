<div align="center">

<img src="docs/app-icon.png" alt="书签 App 图标" width="96" />

# 书签（Bookmarks）

**本地优先的 Android 书签管理器，支持 WebDAV 双向同步、回收站与历史回滚。**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20%7C%20API%2026-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

</div>

## 简介

一个完全离线的书签管理应用 —— 不依赖任何第三方账号，数据默认只保存在本机。需要多设备使用时，可自行配置 WebDAV 服务器（如坚果云、Nextcloud 或自建服务），应用会在本地与远端之间做双向增量同步。

项目采用 MVVM + Clean Architecture，UI 全部使用 Jetpack Compose 构建。

## 功能特性

### 书签管理
- 添加 / 编辑 / 删除书签，支持标题、网址、备注、收藏标记
- 网址自动校验与去重，输入网址时自动抓取网页标题
- 从系统分享菜单接收链接、自动识别剪贴板中的网址快速添加
- 内置浏览器打开链接、复制链接、分享、网站图标（favicon）显示
- 按标题 / 网址 / 备注 / 标签全文搜索
- 按创建时间、更新时间、标题拼音排序；列表 / 网格两种视图

### 整理
- **文件夹**：支持多级树形结构，可新增、重命名、删除
- **标签**：多对多关联，可独立管理
- **回收站**：删除的书签进入回收站，支持恢复（含标签）、彻底删除、清空

### 同步与备份
- **WebDAV 双向同步**：基于 Last-Write-Wins 的字段级合并，使用 ETag 乐观锁避免覆盖其它设备的修改
- **自动同步**：数据变更 10 秒后触发，另有每 1 小时的周期性任务（均需联网）
- **同步历史**：每次成功推送自动生成快照，远端保留最近 **10 条**
- **历史回滚**：一键将本地与远端恢复至任意历史版本（全量覆盖），带二次确认
- **导入 / 导出**：JSON 备份（含同步元数据）与浏览器书签 HTML 格式双向互导

### 其它
- 浅色 / 深色 / 跟随系统三种主题
- WebDAV 凭据使用 Android Keystore 加密存储，不从日志泄露

## 技术栈

| 类别 | 技术 |
|---|---|
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose Material 3、Navigation Compose |
| 架构 | MVVM + Clean Architecture（data / domain / ui 分层） |
| 依赖注入 | Hilt |
| 本地存储 | Room 2.6.1、DataStore、Security Crypto |
| 网络 | OkHttp 4.12（WebDAV） |
| 后台任务 | WorkManager 2.10 |
| 序列化 | kotlinx.serialization |
| 图片加载 | Coil |
| 构建 | Gradle 8.9（Version Catalog）、AGP 8.6.1、KSP |

## 项目结构

```
app/src/main/java/com/example/bookmarks/
├── data/
│   ├── local/        # Room 数据库、Entity、DAO（含回收站表）
│   ├── prefs/        # DataStore 配置与加密凭据
│   ├── remote/       # WebDAV 客户端、DTO、配置
│   └── repository/   # 仓储实现（含同步、历史）
├── domain/
│   ├── model/        # 领域模型
│   ├── repository/   # 仓储接口
│   ├── sync/         # LWW 合并引擎
│   └── usecase/      # 业务用例
├── ui/               # Compose 页面与 ViewModel
├── worker/           # WorkManager 同步任务
├── di/               # Hilt 模块
└── util/             # URL 校验、标题抓取、HTML 解析等
```

## 构建

### 环境要求

- JDK 17
- Android SDK Platform 35、Build Tools 35.0.0
- Gradle 8.9（项目自带 Wrapper，首次构建会自动下载）

在 `local.properties` 中配置 Android SDK 路径：

```properties
sdk.dir=/path/to/Android/Sdk
```

### 编译 Debug 包

```bash
./gradlew assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

## WebDAV 配置说明

在「设置」页填写以下信息并保存，点击「测试连接」确认可用后再同步：

| 字段 | 说明 |
|---|---|
| 服务器地址 | WebDAV 服务根地址，如 `https://dav.example.com` |
| 端口 | 可选，服务使用非标准端口时填写 |
| 路径 | 可选，应用会在该目录下创建 `bookmarks.json` 与 `history/` |
| 用户名 / 密码 | 认证凭据，加密保存 |
| 信任自签名证书 | 仅在自有服务器开启；开启后信任所有 SSL 证书，存在安全风险 |

常见服务的填写示例：

- **坚果云**：服务器地址 `https://dav.jianguoyun.com/dav/`，使用「应用密码」
- **Nextcloud**：服务器地址填完整 WebDAV 路径，如 `https://cloud.example.com/remote.php/dav/files/<用户名>/`
- **自建 WebDAV**（nginx / Apache / Synology 等）：填服务根地址即可，目录会自动创建

### 同步规则

- 每条记录带设备 ID、修改时间戳与删除墓碑，冲突时按字段取最新修改（LWW）
- PUT 使用 `If-Match` ETag 乐观锁；遇到 412 冲突会重新拉取并合并，必要时降级为全量 PUT
- 每次成功推送都会归档快照，自动清理超出 10 条的旧记录
- 回滚不走合并逻辑，而是用选中快照全量覆盖本地数据库与远端主文件

## 构建发布版

Release 构建已开启 R8 代码压缩与资源收缩，产物约 **2.3 MB**（Debug 包约 14 MB）：

```bash
./gradlew assembleRelease
```

产物位于 `app/build/outputs/apk/release/app-release.apk`。正式发布前请自行配置签名密钥（`signingConfigs`），不要将密钥库或密码提交到仓库。

## 已知限制

- 部分 UI 文案仍硬编码在 Compose 代码中，`strings.xml` 仅覆盖基础条目

## 许可证

本项目采用 [MIT License](LICENSE) 开源，可自由使用、修改和分发。
