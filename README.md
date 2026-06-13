# 🏷️ TagVault — 女优标签管理器

> 一个精美的 Android 个人收藏管理工具。标签分类、番号追踪、一键冲榜、真人照片自动匹配。

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-1.9.22-blue" alt="Kotlin">
  <img src="https://img.shields.io/badge/Compose-Material3-purple" alt="Compose">
  <img src="https://img.shields.io/badge/Room-2.6.1-green" alt="Room">
  <img src="https://img.shields.io/badge/Min%20SDK-26-orange" alt="MinSDK">
  <img src="https://img.shields.io/badge/License-MIT-lightgrey" alt="License">
</p>

---

## ✨ 核心功能

### 📸 真人照片自动匹配
- 内置 **38 位女优真人照片**（应用安装即用，无需网络）
- 基于 [gfriends](https://github.com/xinxin8816/gfriends) 开源数据集，**50,000+ 女优照片** CDN 按需下载
- **中日双语名字智能映射**——简体中文输入 → 日文汉字/假名显示 (例: `三上悠亜 (三上悠亚)`)
- 复制时自动附带双语名字

### 🏷️ 标签分类系统
- 60+ 预设标签（巨乳/贫乳/御姐/萝莉/JK/OL...）
- **AND/OR 逻辑计算器**——选择多个标签精确筛选
- 点击标签添加/移除，直观高效

### ⚔️ PK 对决
- 随机抽取两位女优二选一
- 胜者积累 `duelWins`，排行榜展示
- 简单上瘾的小游戏

### 🎬 番号管理
- 番号添加、搜索、筛选（全部/未冲/已冲）
- 番号关联女优，冲番号同步冲老师
- 每日随机推荐番号

### 🔑 序列码导入导出
- 一键导出全部数据为文本序列码
- 跨设备粘贴导入，无缝迁移

### 🔥 GitHub 实时推荐
- 解析 gfriends 仓库 Filetree.json（4.6MB, 100+ 目录）
- **热度评分算法**——女优出现目录数 × 顶级工作室加成
- 🆕 发现新人（gfriends 中有但本地没有的女优）
- 支持离线模式，24小时本地缓存

### 🌙 更多
- 深色/浅色模式一键切换
- 多 Profile 分组管理（推荐库 / 自定义分组）
- 收藏按钮（⭐ 筛选）
- 长按复制名字

---

## 🏗️ 技术架构

```
TagVault/
├── data/
│   ├── entity/      8个 Room 实体
│   ├── dao/         5个 DAO 接口 (Flow 响应式)
│   ├── db/          Room Database
│   └── repository/  统一数据访问层
├── ui/
│   ├── theme/       Material 3 iOS 风格主题
│   ├── nav/         底部导航 (2 Tab)
│   ├── home/        首页 (列表 + 推荐区域)
│   ├── detail/      女优详情 (标签/番号/备注)
│   ├── codes/       番号管理
│   ├── add/         添加女优
│   ├── tools/       工具箱 (计算器/PK/序列码)
│   └── settings/    设置 (深色模式/联网开关)
└── util/
    ├── GfriendsPhotoLoader  照片 CDN 加载 + 预索引
    ├── ActressIndex         推荐引擎 (热度/新人)
    ├── NameMapper           中日名字双向映射
    ├── PhotoAssetLoader     内置照片资产复制
    └── SeedDataLoader       首次启动种子数据
```

| 技术 | 用途 |
|------|------|
| Kotlin + Jetpack Compose | UI 框架 |
| Room Database | 本地持久化 (8 表) |
| Coil | 图片异步加载 |
| Navigation Compose | 路由导航 |
| Coroutines + Flow | 异步响应式数据流 |
| Material 3 | UI 设计系统 |

---

## 📦 构建

```bash
# 1. 克隆项目
git clone https://github.com/YOUR_USERNAME/TagVault.git
cd TagVault

# 2. 用 Android Studio 打开，或命令行构建
export ANDROID_HOME=/path/to/Android/Sdk
./gradlew assembleDebug

# 3. 安装
adb install app/build/outputs/apk/debug/app-debug.apk
```

**要求**: Android SDK 34+, JDK 17+

---

## 🚀 首次使用

1. 安装后自动导入 60 位女优 + 标签 + 番号
2. **38 张真人照片内置**，启动即可浏览
3. 点击首页「🔥 发现」区域的**刷新按钮**拉取 GitHub 最新推荐
4. ⚠️ 如果刷新失败，可能需要科学上网（CDN 在国内偶尔受限）
5. 完全离线也能正常使用所有本地功能

---

## 📊 项目状态

```
Kotlin 文件:  40 个
代码行数:     5,428 行
内置照片:     38 张 (9.6MB)
APK 大小:     26MB
最低版本:     Android 8.0 (API 26)
```

---

## 📄 License

MIT License — 自由使用、修改、分发。

数据来源: [xinxin8816/gfriends](https://github.com/xinxin8816/gfriends)
