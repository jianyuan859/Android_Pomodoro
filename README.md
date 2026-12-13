# 番茄专注 · Android_Pomodoro

一个纯 Java 写的极简番茄钟：圆形进度环倒计时、自定义专注时长、每轮结束落库并弹通知，历史记录用 RecyclerView 展示，数据用 Room 存本地 SQLite。

| 浅色 | 深色 |
| --- | --- |
| ![浅色界面](screenshot/main.png) | ![深色界面](screenshot/dark.png) |

## 功能

- 圆环倒计时：自定义 View 绘制进度弧 + 剩余时间，200ms 刷新一次
- 时长切换：5 / 25 / 45 分钟，计时中禁止切换
- 开始 / 暂停 / 继续 / 重置，一轮结束后按钮变成"再来一轮"
- 每完成一轮写入一条记录（任务名、分钟数、完成时间）
- 通知：一轮结束发系统通知（Android 13+ 动态申请 POST_NOTIFICATIONS）
- 统计：顶部显示累计专注分钟数与总次数
- 历史列表：按完成时间倒序，显示任务名、时长、时间
- 空状态：没有记录时显示"还没有专注记录"占位提示
- 清空记录：有数据时"历史记录"右侧出现清空入口，二次确认后删除全部记录
- 深浅色适配：界面颜色全部取自主题属性（`?attr/colorSurface` 等），跟随系统深色模式自动切换
- 数据库读写全部在子线程执行器里，主线程不碰 IO

## 技术栈

| 项 | 版本 / 说明 |
| --- | --- |
| 语言 | Java 11 |
| minSdk / targetSdk / compileSdk | 33 / 36 / 36 |
| AGP | 8.13.0（Gradle 8.13，Kotlin DSL 构建脚本） |
| UI | AppCompat + Material Components + ConstraintLayout |
| 数据库 | Room 2.8.5（annotationProcessor 生成实现） |
| 列表 | RecyclerView 1.3.2 |

## 项目结构

```
Android_Pomodoro/
├── build.gradle.kts                  根构建脚本（只声明 AGP）
├── settings.gradle.kts               仓库配置 + include(":app")
├── gradle.properties                 useAndroidX 等全局属性
├── local.properties                  SDK 路径（不进 Git）
├── gradle/
│   ├── libs.versions.toml            版本目录，统一管理依赖版本
│   └── wrapper/                      Gradle Wrapper
├── run.bat                           一键入口（双击它）
├── run.ps1                           run.bat 调用的实现脚本，不要单独双击
├── screenshot/                       运行截图（浅色 / 深色）
└── app/
    ├── build.gradle.kts              模块配置：namespace、SDK、依赖
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml       权限、Application、MainActivity
        ├── java/com/example/android_pomodoro/
        │   ├── App.java              初始化 Room 单例 + 数据库线程池
        │   ├── AppDatabase.java      @Database 数据库容器
        │   ├── FocusDao.java         @Dao 增删查
        │   ├── FocusRecord.java      @Entity 专注记录表
        │   ├── FocusSummary.java     统计投影（SUM / COUNT）
        │   ├── FocusRingView.java    自定义 View：圆环进度
        │   ├── MainActivity.java     计时 + 通知 + 列表
        │   └── RecordAdapter.java    RecyclerView 适配器
        └── res/
            ├── drawable/             bg_input / bg_card / bg_pill / ic_launcher
            ├── layout/               activity_main / item_record
            ├── values/               strings / themes
            └── values-night/         themes（深色）
```

## 数据表

表名 `focus_record`，实体 `FocusRecord`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| id | long | 主键，自增 |
| task | String | 本轮任务名，空则存"未命名的专注" |
| minutes | int | 时长（分钟） |
| finishedAt | long | 完成时间戳（毫秒） |

数据库文件 `focus.db`，版本 1，`exportSchema = false`。没有开启 `allowMainThreadQueries()`，所有读写都通过 `App.executor()` 这个单线程池排队执行，查完再用 `runOnUiThread` 回主线程更新界面。

## 环境要求

- JDK 17（Gradle 8.13 要求）
- Android SDK：compileSdk 36、Platform-Tools（adb）
- 一台真机或模拟器（minSdk 33，即 Android 13 及以上）

`local.properties` 需要指向本机 SDK：

```properties
sdk.dir=D\:\\AndroidStudio\\SDK
```

## 运行方式

**方式一：Android Studio**

直接 Open 本目录，等 Gradle Sync 完成后点绿色三角 Run。

**方式二：一键脚本**

**双击 `run.bat`**（唯一的入口，内部会调用 `run.ps1`）。它的行为分两种情况：

| 情况 | 脚本做什么 |
| --- | --- |
| 有模拟器 / 真机在线 | 编译 Debug APK → 安装到设备 → 自动启动 App |
| 没有检测到任何设备 | 照样编译，然后打印提示并退出，告诉你去哪拿 APK（不会报错） |

也就是说：**不管有没有设备，编译都会执行完，APK 一定会生成**；有设备才多做一步安装和启动。

没有设备时脚本的输出类似：

```
[!]  没有检测到设备或模拟器，跳过安装步骤。

编译是成功的，安装包已经生成好了：
  ...\app\build\outputs\apk\debug\app-debug.apk

想让它自动装到设备上，先做其中一件再重新双击 run.bat：
  1) 启动 Android 模拟器（Android Studio 的 Device Manager 里点绿色三角）
  2) 手机连 USB，打开开发者选项 → USB 调试，弹窗点允许
```

注意：不要双击 `run.ps1`，Windows 默认会用记事本打开它，不会执行。它只是 `run.bat` 调用的实现脚本。

手动等价命令：

```powershell
# 只编译，不需要任何设备
.\gradlew.bat assembleDebug

# 有设备时再执行这两步
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.example.android_pomodoro/.MainActivity
```

产物路径固定为：`app/build/outputs/apk/debug/app-debug.apk`（约 13 MB），每次编译覆盖生成，`clean` 后会消失，重新编译即恢复。

## 已知注意事项

1. **Gradle 缓存目录是软链接时会编译失败**
   如果 `C:\Users\<用户名>\.gradle` 是 junction（比如被迁移到 D 盘），Gradle 会报
   `Failed to make directory: ...\.gradle\.tmp\gradle-kotlin-dsl-xxx.tmp`。
   解决办法：把 `GRADLE_USER_HOME` 指向软链接的真实目标，或在 Android Studio 的 Gradle 设置里改缓存目录。
   `run.ps1` 已经自动处理这一情况。

2. **通知权限**
   Android 13+ 首次运行会弹通知权限申请，拒绝后计时结束不会有提醒，重新进设置授予即可。

3. **第一次 Gradle Sync 较慢**
   依赖从 Google Maven 拉取，网络不好时可把 `settings.gradle.kts` 里的仓库换成国内镜像。

## License

仅用于学习与作品集展示。
