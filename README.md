# Vortex

![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)

**Vortex** 是一款面向 Android 开发与位置调试场景的开源模拟定位应用，基于 Jetpack Compose 与高德地图轻量版 SDK 构建。无需 Root，通过系统「开发者选项」即可持续向系统注入模拟位置坐标。

![Screenshot](https://files.seeusercontent.com/2026/12/23/fQ6s/Screenshot_2026-12-23-17-28-23-0.jpg)

![Screenshot](https://files.seeusercontent.com/2026/12/23/yt6C/Screenshot_2026-12-23-17-29-16-0.jpg)

## 核心功能

- **系统级前台位置模拟**
  - 基于前台服务（`foregroundServiceType="location"`）以 1 秒间隔持续向 `GPS`、`Network` 及 `Fused`（Android 12+）定位提供器注入模拟坐标。
  - 支持自定义经纬度、海拔与定位精度，支持运行中实时热更新坐标。
  - 常驻通知栏实时展示当前模拟坐标，支持一键停止模拟；界面内展示当前注入次数与活动提供器状态。
- **高德地图可视化选点**
  - 拖动地图中心准星选点，自动通过逆地理编码解析地址信息。
  - 支持 POI 关键词联想搜索，快速定位目标地点。
  - 支持标准图层 / 卫星图层切换，并在地图上区分标记设备真实位置与当前模拟位置。
- **WGS-84 / GCJ-02 自动转换**
  - 在中国大陆范围内自动完成高德地图（GCJ-02）与系统定位（WGS-84）坐标系双向转换；海外区域坐标自动透传。
- **智能输入与地点收藏**
  - 支持粘贴经纬度对（英文逗号、中文逗号或空格分隔）自动拆分并校验取值范围（纬度、经度、海拔、精度）。
  - 支持将常用模拟地点保存至本地收藏夹，一键回填或删除（支持撤销恢复）。
- **权限与环境引导**
  - 自动检测当前是否已在系统「选择模拟位置信息应用」中选定 Vortex，支持一键跳转开发者选项页面。

## 环境要求

- **运行设备**：Android 10（API 29）及以上
- **开发环境**：Android Studio（支持 AGP 9.5+、Gradle 9.6、JDK 11+）
- **第三方凭据**：高德开放平台 Android SDK API Key

## 快速开始

### 1. 克隆项目

```bash
git clone https://github.com/zyan1226/Vortex.git
cd Vortex
```

### 2. 配置本地密钥

复制配置模板为 `secrets.properties`：

```bash
cp secrets.properties.example secrets.properties
```

按需填写 `secrets.properties`：

1. **高德 API Key（必需，用于地图与定位选点）**
   前往[高德开放平台](https://lbs.amap.com/)创建 Android 应用 Key，绑定包名 `cn.yzdoit.vortex` 及对应签名证书的 SHA-1，然后填入：
   ```properties
   AMAP_API_KEY=your_amap_api_key_here
   ```
2. **Release 签名配置（可选，构建已签名的 Release APK 时需要）**
   取消注释并填写你的密钥库相对路径与凭据：
   ```properties
   RELEASE_STORE_FILE=jks/release.jks
   RELEASE_STORE_PASSWORD=your_release_store_password
   RELEASE_KEY_ALIAS=release
   RELEASE_KEY_PASSWORD=your_release_key_password
   ```
   Debug 签名同样可选，未配置时默认使用 Android 调试密钥。上述配置项也支持通过同名环境变量注入（便于 CI/CD 构建）。

### 3. 构建与测试

```bash
# 构建 Debug APK
./gradlew assembleDebug

# 构建 Release APK
./gradlew assembleRelease

# 运行单元测试
./gradlew testDebugUnitTest
```

## 使用说明

1. 在手机上打开 **设置 → 系统 → 开发者选项 → 选择模拟位置信息应用**，选择 **Vortex**。
2. 启动 Vortex，授予应用定位权限（Android 13 及以上建议同时授予通知权限，以便查看前台服务状态及通过通知栏停止模拟）。
3. 手动输入经纬度（或直接粘贴 `纬度, 经度`），也可以进入地图选点页面搜索/拖动准星选择目标位置。
4. 点击启动模拟，即可向系统持续注入模拟位置；如需停止，点击停止按钮或在通知栏选择「停止模拟」。

## 项目结构

```text
Vortex/
├── app/
│   ├── build.gradle.kts              # 应用构建脚本（读取 secrets.properties / 环境变量）
│   ├── libs/                         # 本地高德地图轻量版 Android SDK JAR
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # 权限、服务与高德 API Key 占位符配置
│       │   ├── keepRules/            # R8 混淆保留规则
│       │   └── java/cn/yzdoit/vortex/
│       │       ├── MainActivity.kt   # 应用入口
│       │       ├── map/              # 高德 SDK 初始化与真实设备定位封装
│       │       ├── mock/             # 模拟定位引擎、前台服务、坐标转换、解析与收藏存储
│       │       └── ui/               # Jetpack Compose 界面与主题组件
│       ├── test/                     # 单元测试（坐标解析、坐标转换、收藏编解码）
│       └── androidTest/              # Android 仪表化测试
├── gradle/
│   └── libs.versions.toml            # 依赖版本目录
├── secrets.properties.example        # 本地密钥配置模板
├── LICENSE                           # Apache License 2.0 开源协议
└── README.md
```

## 技术栈

| 类别 | 说明 |
| --- | --- |
| 开发语言 | Kotlin `2.2.10` |
| UI 框架 | Jetpack Compose & Material 3（BOM `2026.02.01`） |
| 构建工具 | AGP `9.5.3` / Gradle `9.6.0` |
| SDK 版本 | `minSdk 29` / `targetSdk 37` / `compileSdk 37` |
| 地图与定位 | 高德地图轻量版 Android SDK（Lite3DMap / Search / Location） |
| 单元测试 | JUnit `4.13.2` |

## 免责声明

本项目**仅限用于软件开发、地理位置功能测试与学习交流**。请严格遵守所在地区的法律法规以及相关平台的服务协议，切勿将本项目用于作弊、欺诈或其他任何违规用途。因使用或滥用本项目产生的一切风险与后果，均由使用者自行承担。

## 开源协议

本项目源代码基于 [Apache License 2.0](LICENSE) 许可协议开源。

> **第三方组件说明**：`app/libs/` 目录下的高德地图轻量版 Android SDK（`Lite3DMap_*.jar`）版权归高德软件有限公司所有，**不包含**在本项目的 Apache-2.0 授权范围内；使用、修改或分发相关组件时请遵守高德开放平台服务条款。

## Star History

<a href="https://www.star-history.com/?repos=zyan1226%2Fvortex&type=date&legend=top-left">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=zyan1226/vortex&type=date&theme=dark&legend=top-left" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=zyan1226/vortex&type=date&legend=top-left" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=zyan1226/vortex&type=date&legend=top-left" />
 </picture>
</a>