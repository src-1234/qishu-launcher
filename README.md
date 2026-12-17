# 启枢 · Harness 启动器（Android）

一款第三方 Android 入口工具：把 DeepSeek Harness 官方网页版收进一个可折叠侧栏的启动器里，
本机维护工作区、插件清单、自动化任务清单和反馈草稿，实际对话与登录始终在官方页面完成。

- 包名：`com.qishu.launcher`
- 版本：`0.1.0`（versionCode 1）
- minSdk 24（Android 7.0）/ targetSdk 34
- 语言：Java，无第三方运行时依赖（仅 AndroidX + Material + Browser）

## 它做什么

| 能力 | 说明 |
| --- | --- |
| 折叠侧栏 | 手机为抽屉覆盖，平板（sw600dp）常驻分栏，顶部按钮可收起/展开，状态记忆 |
| 新会话 / 打开官方 | 用 Chrome Custom Tabs 打开官方 Harness，登录态留在官方域内 |
| 工作区页 | 本机增删改、搜索筛选、按最近使用排序，选中后首页自动带上工作区前缀 |
| 插件页 | 内置 8 条常见插件条目与使用建议，开关记录本机启用偏好 |
| 自动化任务页 | 内置 3 条任务模板，可新增；点任务即复制指令并打开官方页面 |
| 发送 | 输入内容 → 复制到剪贴板 → 跳官方页面粘贴发送，可选发送前确认 |
| 图片留存 | 选图后复制进应用私有目录，仅本机保存，上传由你在官方页面完成 |
| 更多 | 设置 / 意见反馈 / 登录 / 关于与声明，可折叠展开 |

## 它不做什么（重要）

1. **不代理对话**：没有任何内置模型通道，不替你收发消息。
2. **不接触登录凭证**：不使用 CookieManager 读取官方会话，不保存 token，不注入 JS。
3. **不冒充官方**：应用名、图标、界面均为原创，不含 DeepSeek 商标与鲸鱼标识。
4. **不绕过额度**：用量按你自己在官方账号下的真实计费。
5. **不联网上传任何数据**：工作区/任务/插件/反馈全部存本机 `SharedPreferences`。

关于登录状态：官方未提供登录状态查询接口，因此应用只记录**你自己确认过的时间**，
界面上明确标注"非官方校验结果"，不会伪装成真实鉴权。

## 构建

```bash
# 依赖：JDK 17+、Android SDK（platform 34 + build-tools 34）、Gradle 8.7
echo "sdk.dir=/path/to/android-sdk" > local.properties

# 生成签名密钥（一次性）
keytool -genkeypair -keystore keystore/qishu-release.jks -alias qishu \
  -keyalg RSA -keysize 2048 -validity 10950

gradle :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk
```

签名配置读取环境变量 `KS_STORE_PASS` / `KS_KEY_PASS`；仓库**不包含**任何密钥文件
（见 `.gitignore`）。本仓库尚未发布 Release，APK 未随源码上传。

## 目录结构

```
app/src/main/java/com/qishu/launcher/
  MainActivity.java      侧栏、抽屉、Custom Tabs、剪贴板、登录标记
  HomeFragment.java      首页入口、工作区/模式选择、发送、图片留存
  ListFragment.java      插件 / 自动化任务 / 工作区 / 反馈通用列表
  SettingsFragment.java  入口地址与本机偏好
  Store.java             SharedPreferences 封装 + 内置种子数据
  Row.java               统一数据模型（org.json 序列化）
```

## 免责声明

本项目为独立第三方工具，与杭州深度求索人工智能基础技术研究有限公司
（DeepSeek）无任何隶属、授权、赞助或背书关系。DeepSeek、DeepSeek Harness
及相关标识为其各自权利人所有。使用者应自行遵守官方服务条款。

## 许可

MIT
