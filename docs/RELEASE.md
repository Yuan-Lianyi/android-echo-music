# Release 打包与验收（C）

> 适用版本：`1.0.0`（versionCode 2，W4 收尾）
> 负责人：成员 C（界面与工程化）
> 相关：`docs/UI_ENGINEERING.md` §7.4、`docs/DEVELOPMENT.md` §7 W4

---

## 1. 产物

| 项 | 值 |
|---|---|
| 包名 | `com.example.android_echo_music` |
| versionName / versionCode | `1.0.0` / `2` |
| APK 路径 | `app/build/outputs/apk/release/app-release.apk` |
| 本次实测体积 | **3.13 MB**（要求 < 15 MB） |
| 压缩/混淆 | R8 开启（`optimization.enable = true`），资源优化同步开启 |
| 签名 | 本地 release keystore（`keystore.properties`，不入库） |

Debug 包约 14.2 MB，体积差异主要来自 R8 与资源优化。

> 演示前请在 `local.properties` 配置 `JAMENDO_CLIENT_ID`，否则首页网络曲库会进入错误态（仍可演示错误重试与空态）。

## 2. 签名配置（只做一次）

签名文件**不进 Git**，每台开发机各自生成，`.gitignore` 已忽略：

```
keystore.properties
keystore/
*.jks
*.keystore
```

在仓库根目录执行（JDK 的 `keytool` 需在 PATH，或使用 Android Studio 自带 JDK）：

```bash
keytool -genkeypair -v \
  -keystore keystore/echo-music-release.jks \
  -alias echo-music \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass <你的密码> -keypass <你的密码> \
  -dname "CN=Echo Music, OU=Course Project, O=Echo Music, L=Shanghai, ST=Shanghai, C=CN"
```

然后在仓库根目录新建 `keystore.properties`：

```properties
storeFile=keystore/echo-music-release.jks
storePassword=<你的密码>
keyAlias=echo-music
keyPassword=<你的密码>
```

`app/build.gradle.kts` 会自动读取：

- 文件存在 → 创建 `signingConfigs.release`，release 包自动签名；
- 文件不存在 → 仍可 `assembleRelease`，但产物是未签名 APK，不能直接安装。

> 课程演示用的密钥请在自己电脑上备份；丢失后无法覆盖安装同包名的新版本，只能卸载重装。

## 3. 打包与校验命令

```bash
# 打包（R8 + 资源优化 + 签名）
./gradlew :app:assembleRelease

# 校验签名与证书
$ANDROID_HOME/build-tools/<版本>/apksigner verify --print-certs \
  app/build/outputs/apk/release/app-release.apk

# 查看体积
ls -lh app/build/outputs/apk/release/app-release.apk
```

安装到已连接设备：

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

> 如果手机上是 debug 包，先 `adb uninstall com.example.android_echo_music`：debug 与 release 签名不同，
> 直接覆盖会报 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`。

## 4. R8 与 keep 规则

- 入口规则：`app/src/main/keepRules/rules.keep`（AGP 自动合并）。
- 三方库的 consumer rules 已由 Media3 / Room / Coil / Navigation 自带，不重复抄。
- 项目额外保留：
  - `ThemeMode`、`PlayMode` 枚举名（以字符串持久化在 SharedPreferences，混淆后必须保持稳定）；
  - Fragment 类名（Navigation 图按类名实例化页面）；
  - `PlaybackService`（Manifest 声明 + 通知栏入口）。
- 新增依赖若使用反射/序列化，先在 `rules.keep` 里补 keep 规则，再回归通知栏、歌单和主题持久化。

## 5. 验收记录（2026-12-02，`feature/w4-ui`）

- [x] `:app:assembleRelease` 通过，产物 `app-release.apk` **3.13 MB**
- [x] `apksigner verify` 通过，证书 `CN=Echo Music, OU=Course Project, ...`
- [x] `:app:assembleDebug` / `:app:testDebugUnitTest`（20 个用例）/ `:app:lintDebug`（0 error，3 个既有 warning）
- [ ] 迁移后真机复核：SAF 选文件夹、Jamendo 首页、播放与通知栏（迁移时手机未连接）
- [x] W4 UI 历史验收（迁移前旧分支，Xiaomi 14 / Android 16 / API 36）：浅色 / 深色 / 动态取色、空态、播放页与通知权限通过
  - 截图见 [`screenshots/w4/`](screenshots/w4/)

## 6. 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | 设备上已有 debug 包，签名不同 | `adb uninstall com.example.android_echo_music` 后重装 |
| `INSTALL_FAILED_USER_RESTRICTED`（MIUI/HyperOS） | 开发者选项未允许「USB 安装」/ 手机锁屏 | 解锁手机，打开开发者选项 → USB 安装，重新执行 `adb install` |
| release 包未签名 | 缺少 `keystore.properties` | 按 §2 生成 keystore 与配置后重新打包 |
| R8 后运行崩溃 | 反射类被裁剪 | 在 `rules.keep` 补 keep 规则，`clean` 后重新打包 |
| 包体突然变大 | 新增未压缩资源/依赖 | 检查 `res/raw`、图片体积，必要时压缩或改用 WebP |

## 7. 版本升级

1. 修改 `app/build.gradle.kts` 的 `versionCode`（必须递增）与 `versionName`；
2. 更新 `docs/UI_ENGINEERING.md` 与 `README.md` 的版本号；
3. 重新执行 §3 的打包与校验，记录新 APK 体积；
4. 打 tag（如 `v1.0.0`）并上传 APK 到课程平台。