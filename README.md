# Keybind Mute

临时“静音”某个模组的全部快捷键 —— 适合同时装了多个大型模组（Axiom、Litematica 等）、快捷键大量冲突、又不想一个个重新绑定的场景。

Temporarily mute all keybinds from specific mod with one click, to resolve hotkey conflicts without rebinding a thing.

作者：Wandering_Star71 · 协议：Apache License 2.0

## 支持的版本

| Minecraft | Fabric | NeoForge |
|-----------|--------|----------|
| 1.21.11   | ✅ | ✅ |
| 26.1.x (26.1 / 26.1.1 / 26.1.2) | ✅ | ✅ |
| 26.2      | ✅ | ✅ |
| 26.3      | ✅ | ✅ |

Fabric 版不依赖 Fabric API（没有 Fabric API 时 Fabric 不加载模组语言文件，界面显示英文；装了就显示中文等翻译）。纯客户端模组，服务器无需安装。

## 使用

![暂停菜单（26.2+）](docs/pause-menu.png)
![暂停菜单（1.21.11 / 26.1）](docs/pause-menu-1.21.11.png)
![静音界面](docs/mute-screen.png)

1. 游戏中按 **Esc**，暂停菜单里“反馈 / 报告错误”那一排的最右边有一个键盘图标按钮（有模组被静音时图标上会出现红色斜杠，悬停可看到是哪些）。26.2+ 是图标那一排，1.21.11 / 26.1 是“反馈 | 报告错误”那一行。
2. 点开后列出所有带快捷键的模组，每行显示按键数、与其它模组的**冲突数**；悬停可看到每个按键以及和谁冲突。
3. 点击右侧的 **启用中 / 已静音** 切换。支持搜索、翻页（滚轮）、一键 **全部恢复**。
4. 按钮位置可在界面底部切换（菜单内 / 左上 / 右上 / 左下 / 右下）。屏幕太窄放不下时自动退到左上角。
5. NeoForge 上也可以从 模组列表 → 配置 打开同一个界面。

静音状态保存在 `config/keybindmute.json`，重启游戏后仍然有效。

## 工作原理

- **原版快捷键（KeyMapping）**：静音时只在内存里把它设成“未绑定”，并把真实按键记下来。
  - 因此原版/NeoForge 的按键分发会把这个键让给其它模组 —— 冲突自然消失；
  - 直接读取绑定按键自己轮询的模组也一并失效；
  - `options.txt` 里永远保存真实按键（`saveString` 被接管），卸载本模组也不会丢绑定；
  - 在“控制”界面里静音的按键显示为 `X（已静音）`，此时改绑会更新被记住的按键，仍保持静音。
- **MaLiLib 热键**（Litematica、MiniHUD、Tweakeroo 等使用的独立热键系统，不在原版控制界面里）：被静音的热键始终报告“未按下”，既不会触发，也不会再吞掉按键，按键会正常传给其它模组。
- **按键归属判断**：记录每个 KeyMapping 是由哪个类构造的，再通过加载器查出该类所在的模组；辅以按键名（`key.<modid>.xxx`）和分类命名空间。

## 已知限制

- 只能静音通过 **原版 KeyMapping** 或 **MaLiLib** 注册的快捷键。某些模组（例如 Axiom 编辑器内部的部分快捷键）在自己的界面里处理原始键盘输入，无法从外部按模组区分，这类快捷键不受影响。遇到这种情况，可以改为静音冲突的另一方（例如静音 Litematica 来让出按键给 Axiom）。
- 冲突数只统计原版 KeyMapping 之间的冲突（不考虑 NeoForge 的修饰键/冲突上下文）。

## 构建

需要 JDK 25（Gradle 守护进程会按 `gradle/gradle-daemon-jvm.properties` 自动选择）。

```bash
./gradlew collectJars
```

所有 8 个 jar 会被收集到 `build/libs/`。单独构建某个目标：

```bash
./gradlew :fabric-26.3:build
```

开发环境启动客户端：

```bash
./gradlew :fabric-26.3:runClient
```

### 开发自检

每个目标都可以在真实客户端里跑一遍自检（静音/恢复、options.txt 保存、静音时改绑、类→模组归属、两个界面的构建）：

```bash
./gradlew :neoforge-1.21.11:runClient -Pselftest=exit
```

日志里出现 `[selftest] PASS` 即通过。`-Pselftest=shot` 会自动新建世界，截取暂停菜单和静音界面到 `run/screenshots/`。不传该参数时自检代码完全不运行。

### 项目结构

```
common/            所有版本、所有加载器共用的代码（Mojang 映射名）、mixin、语言文件
loader/fabric/     Fabric 入口与平台实现、fabric.mod.json
loader/neoforge/   NeoForge 入口与平台实现、NeoForge 专用 mixin、neoforge.mods.toml
targets/<loader>-<mc>/build.gradle   每个目标只声明版本号
gradle/*.gradle    共享构建逻辑
versions/<feature>/java 少数随版本变化的类：screen-*（26.2 把 setScreen 挪到了 Minecraft.gui）、render-*（26.1 起 GuiGraphics 换成 GuiGraphicsExtractor）
```

1.21.11 是最后一个混淆版本，Fabric 端用 `fabric-loom-remap` + Mojang 映射；26.x 起游戏不再混淆，用 `fabric-loom` 直接编译。
