# 仟克双卡轮拨

Android 双卡轮拨应用：SIM1 外呼 N 次 → 自动切换 SIM2 → SIM2 外呼 N 次 → 切回 SIM1，循环执行。

## 功能

- 从 CSV / Excel (.xlsx) / 通讯录导入号码
- 可配置每卡拨号次数 N、拨号间隔、SIM 切换间隔
- 指定 SIM 卡外呼，双卡自动轮换
- 前台服务保活，支持暂停/停止
- 可选设为默认拨号器以提升自动挂断成功率

## 构建

需要 Android Studio（推荐）或 Android SDK + JDK 17。

**推荐方式**：用 Android Studio 打开本项目目录，等待 Gradle 同步完成后点击 Run，或执行 `Build > Build APK(s)`。

命令行构建（需先由 Android Studio 生成 Gradle Wrapper）：

```bash
./gradlew assembleDebug
```

APK 输出路径：`app/build/outputs/apk/debug/app-debug.apk`

## 使用说明

1. 安装 APK 到双卡 Android 手机
2. 授予拨号、电话状态、挂断、通知等权限
3. 导入号码列表
4. 在设置中配置 N 值与间隔
5. 点击「开始轮拨」

## 注意事项

- 仅供合法场景使用，请遵守相关法律法规
- 部分国产 ROM 可能限制后台拨号，需关闭电池优化并允许后台运行
- 若自动挂断失败，请在设置中设为默认拨号器
