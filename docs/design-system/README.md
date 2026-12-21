# KMP 设计规范

KMPApp 的界面统一使用 KMP 设计系统：一套语义 token（颜色、间距、圆角、尺寸、字体、阴影、动效）、
根主题 `KmpTheme`，以及基于 token 实现的公共组件。

代码位置：`shared/src/commonMain/kotlin/com/hlc/kmpapp/designsystem/`

```
designsystem/
├── foundation/          ← 生成代码，勿手改
│   ├── KmpColors.kt      语义色 light / dark
│   ├── KmpTokens.kt      Space / Radius / LineWidth / Size / Opacity / ZIndex / Breakpoint / Motion / 组件 token
│   ├── KmpTypography.kt  字阶 + 字体族
│   └── KmpShadows.kt     阴影 light / dark
├── theme/
│   ├── KmpTheme.kt       主题入口与访问器
│   └── KmpShadowModifier.kt  Modifier.kmpShadow
├── components/          ← ActionButton / ActionIconButton / StatusPill / KmpCard
└── gallery/             ← 设计系统预览页（首页「Design system」入口）
```

设计系统全部是 `internal`：`shared` 开启了 `explicitApi()`，且只对外导出 `App`。

## 1. 使用

`ui/AppTheme` 已委托给 `KmpTheme`，页面写在 `AppTheme { }` 内即可：

```kotlin
AppTheme {
    Text("标题", style = KmpTheme.typography.title.md, color = KmpTheme.colors.text.primary)
    Spacer(Modifier.height(KmpSpace.Stack.md))
    ActionButton(label = stringResource(Res.string.xxx), onClick = {}, intent = ActionButtonIntent.Brand)
}
```

`KmpTheme` 的可选参数：

```kotlin
KmpTheme(
    mode = KmpThemeMode.System,                        // System / Light / Dark
    marketColorConvention = MarketColorConvention.RedUp,  // RedUp / GreenUp
    fonts = KmpFontFamilies(financial = dinFontFamily), // 可选：注入 DIN 金融数字字体
) { ... }
```

`KmpTheme` 同时设置了 `MaterialTheme` 的 colorScheme / typography / shapes，
页面中的 Material3 组件（`Card`、`Button`、`Surface` 等）也会使用 KMP 的颜色、字阶和圆角。
新代码优先使用 KMP 组件。

界面文案按项目约定放在 `composeResources/values/strings.xml`，组件不硬编码文案。

## 2. Token

token 分三层，业务和组件只能使用语义层和组件层：

```
语义层   KmpTheme.colors.*、KmpSpace.*、KmpRadius.*、KmpSize.* …
组件层   KmpComponentTokens.*（按钮、卡片等的专属尺寸与圆角）
```

### 2.1 颜色 `KmpTheme.colors`

| 分组 | 用途 |
| --- | --- |
| `text.{primary,secondary,tertiary,disabled,inverse,link,onFeedback}` | 文本 |
| `surface.{canvas,base,panel,raised,subtle,disabled,feedback,toast}` | 背景层级：canvas 页面底 → panel 卡片 → raised 抬升 |
| `border.{subtle,default,strong,secondaryButton,focus}` | 描边 |
| `brand.{solid,onSolid,bg,border,emphasis,onEmphasis,onEmphasisMuted}` | 品牌色（`brand.solid` = `#1457E8`） |
| `status.{success,warning,danger,info}.{solid,onSolid,bg}` | 状态 |
| `icon.*` | 图标色（也是 outline / 小字场景的状态色） |
| `market.{up,down}.{solid,onSolid,fill,onFill,bg,border,text}` | 涨跌，**只用于行情 / 盈亏语义** |
| `overlay.*`、`media.control.*`、`contrast.*` | 遮罩、媒体按钮、固定黑白 / 反色表面 |
| `chart.*`、`dataViz.*`、`accent.*`、`illustration.*` | 图表、指标、点缀、插画 |

### 2.2 间距 `KmpSpace`（4pt Grid）

| Token | 值 | 用途 |
| --- | --- | --- |
| `Page.Padding.X.{sm,md,lg}` | 12 / 16 / 20 | 页面左右边距，默认 md |
| `Inset.{xxs…xl}` | 4 / 8 / 12 / 16 / 24 / 32 | 容器内边距 |
| `Stack.{xxs…xl2}` | 2 / 4 / 8 / 12 / 16 / 24 / 32 | 纵向间距 |
| `Inline.{xs,sm,md,lg,tab,xl}` | 4 / 8 / 12 / 16 / 24 / 24 | 横向间距 |
| `Section.{sm…xl}` | 16 / 24 / 32 / 40 | 区块间距 |

### 2.3 圆角 `KmpRadius`

`none 0 · xxs 2 · xs 4 · sm 8 · md 12 · lg 16 · xl 24 · full 999`，语义别名：
`card 16 / sheet 24 / input 8 / control 8 / pill 999`。

组件 token（`KmpComponentTokens`）：按钮 xs/sm = 8、md/lg = 12；卡片 = 8；Toast = 12；FilterDropdown = 8。

### 2.4 字体 `KmpTheme.typography`

| 分组 | 档位（字号 / 行高 / 字重） |
| --- | --- |
| `display` | lg 40/52/700 · md 32/44/700 · sm 28/36/700 |
| `title` | xl 24/32/700 · lg 20/28/500 · md 16/22/500 · sm 14/20/500 |
| `body` | xl 18/28 · lg 16/24 · md 14/20 · sm 12/16（400） |
| `label` | lg 14/20 · md 12/16（500） |
| `button` | sm 12/16 · md 14/20 · lg 16/22 · xl 18/24（500） |
| 单项 | `caption` 12/16/400 · `micro` 10/12/500 · `cardTitle` 15/20/500 |

字号、行高、字距单位为 sp；行高固定并居中，控件高度不受字体自带留白影响。
字体族：`sans` 正文、`mono` 等宽、`financial` 金融数字（DIN，需通过 `KmpFontFamilies` 注入，默认回退系统字体）。

### 2.5 其它

- `KmpSize.*`：按钮 / 控件 / 图标 / 头像 / Tag / Badge / 列表行 / 进度环 / 导航栏（`NavBar.height` 60）等通用尺寸
- `KmpLineWidth`：divider 0.5 · border 1 · selected 2
- `KmpOpacity`：disabled 0.4 · pressed 0.12 · hover 0.08 · loading 0.6
- `KmpMotion`：fast 150 / default 200 / slow 300，overlay / surface / drawer / toast 进出场，
  用 `tween(token.durationMillis, easing = token.easing)` 消费
- `KmpTheme.shadows`：none / card / popover / drawer / modal，用 `Modifier.kmpShadow(layers, shape)`，
  放在 `background` 之前

## 3. 规则（必须遵守）

1. **只用语义 token**：组件与页面禁止写死十六进制颜色和裸 dp 数值；颜色取 `KmpTheme.colors`，尺寸取 `KmpSpace` / `KmpRadius` / `KmpSize`。颜色、尺寸、字号与文字样式、圆角、透明度、动效由 detekt 检查，见下文「规则检查」。
2. **禁止用品牌色表达涨跌 / 盈亏**；涨跌只用 `market.*`，且不要在 `surface.feedback` 上放涨跌色文字。
3. **实底上的前景必须用同组 `onSolid`**，不要假定永远是白色。
4. **按钮 intent**：`Brand` 只用于关系建立、公开发布、主动沟通、交易转化；普通主操作用 `Primary`（中性黑）；次级用 `Neutral`（自动 outline）。`Ghost` 只用于图片 / 视频 / banner 上。
5. **禁用态**：保留原色，整体 `KmpOpacity.disabled`（0.4）。
6. **标签统一走 `StatusPill`**：禁止 `Box + background + 小字` 自建标签；`StatusPillTone` 不允许扩展涨跌色。
7. **卡片圆角**用 `KmpComponentTokens.Card.radius`，BottomSheet 顶角用 `KmpRadius.sheet`，圆 / 胶囊用 `CircleShape`。
8. 图标点击热区 ≥ `KmpSize.Touch.min`（40）；导航栏图标 24、热区 44。
9. 新组件只消费语义 token，不读取业务私有主题。
10. **阴影**统一用 `Modifier.kmpShadow(KmpTheme.shadows.xxx, shape)`，不用 Material 的 `shadow` / `elevation`。
11. **主题只从 `KmpTheme` 读取**，页面与组件不直接读 `MaterialTheme.colorScheme / typography / shapes`。
12. **界面文案放在 `strings.xml`**，用 `stringResource(Res.string.xxx)` 读取；token 名、枚举名等代码标识除外。

## 4. 规则检查

规则 1、10、11、12 由 `detekt-rules/` 模块里的自定义 detekt 规则强制执行（配置在 `config/detekt/detekt.yml`），CI 会运行它：

```bash
./gradlew :shared:detekt
```

| 规则 | 会报告 | 不受限制 |
| --- | --- | --- |
| `HardcodedColor` | `Color(0xFF…)`、`Color(red, green, blue)`、`Color.hsl/hsv(…)`、`Color.Red` / `Color.White` 等具名颜色 | `Color.Transparent`、`Color.Unspecified`、`Color` 类型声明、`copy(alpha = …)` |
| `HardcodedDp` | 数字字面量加 `.dp`（含 `0.dp`、`0.5.dp`、`-4.dp`）、`Dp(16f)`；圆角参数里的 dp 交给 `HardcodedCornerRadius` | 变量或计算结果转换（`count.dp`、`px.toDp()`）、`Dp.Unspecified`、`Dp.Hairline`、`Dp` 类型声明 |
| `HardcodedSp` | 数字字面量加 `.sp` / `.em`（含 `style.copy(fontSize = 18.sp)`、`(-0.5).sp`）、`TextUnit(16f, …)` | 变量或计算结果转换（`size.sp`）、`TextUnit.Unspecified`、`TextUnit` 类型声明 |
| `HardcodedCornerRadius` | `RoundedCornerShape` / `CutCornerShape`（含 Absolute 版本）/ `CornerSize` 的参数写死：百分比 `(50)`、像素 `(16f)`、`8.dp` | `KmpRadius.*`、`KmpComponentTokens.*` 的圆角、变量参数、`CircleShape`、`RectangleShape` |
| `HardcodedOpacity` | `Modifier.alpha(0.4f)`、命名参数 `alpha = 0.5f`（`copy`、`graphicsLayer`）、`graphicsLayer { alpha = 0.6f }`；`if` / `when` 分支逐个检查；`0f` 请用 `KmpOpacity.hidden` | `KmpOpacity.*`、`1f`（完全不透明）、变量或动画值 |
| `HardcodedAnimationDuration` | `tween(300)` / `TweenSpec(300)` 的时长参数、命名参数 `durationMillis = 300`、`keyframes { durationMillis = 300 }`；`if` / `when` 分支逐个检查；`0` 请用 `KmpMotion.instant` | `KmpMotion.*.durationMillis`、变量；`delayMillis` 暂无 token，不检查 |
| `HardcodedEasing` | `CubicBezierEasing(…)`、`Easing { … }`、`FastOutSlowInEasing` / `LinearOutSlowInEasing` / `FastOutLinearInEasing` / `LinearEasing`、`Ease*` 常量 | `KmpEasing.*`、`KmpMotion.*.easing`、`Easing` 类型声明 |
| `HardcodedTextStyle` | `TextStyle(…)`、`FontWeight(600)` / `FontWeight.Bold`、`FontFamily.Default / SansSerif / Serif / Monospace / Cursive`（含全限定写法） | `KmpTheme.typography.*`、`FontFamily(Font(…))`（加载字体后注入 `KmpFontFamilies`）、类型声明 |
| `RawShadow` | `Modifier.shadow / dropShadow / innerShadow`、命名参数 `elevation` / `shadowElevation` / `tonalElevation` | `Modifier.kmpShadow`、`KmpTheme.shadows.*`、带阴影的组件（如 `KmpCard(surface = Emphasis)`）；`KmpShadowModifier.kt` 本身排除 |
| `MaterialThemeAccess` | `MaterialTheme.colorScheme` / `typography` / `shapes`（含全限定写法） | `KmpTheme.*`；`KmpTheme` 内部用 `MaterialTheme(…)` 桥接 Material3 组件 |
| `HardcodedUiText` | 写死部分含字母的字符串，出现在 `Text` / `BasicText` / `ActionButton` / `StatusPill` 的第一个位置参数，或 `text` / `label` / `contentDescription` / `loadingLabel` / `title` / `placeholder` 命名参数；`if` / `when` 分支逐个检查 | `stringResource(…)`、变量、纯插值或纯符号（`"$count"`、`"${a} / ${b}"`）；两个列表在 `detekt.yml` 里配置，新增带文案参数的组件时补充 |

生成的 `designsystem/foundation/` 是颜色、尺寸、字号、文字样式、透明度和动效数值的唯一来源，不在检查范围内。
这些规则只看代码写法，不做类型和数据流分析：先把数值存进变量再传入、或用 `import … as` 起别名，检查不到。
需要新的尺寸或文字样式时，在 `kmp-tokens.json` 里加 token 后重新生成，不要在页面里写数值。

修改 `detekt-rules/` 里的规则后，先运行 `./gradlew --stop` 再检查：Gradle 后台进程会缓存旧版本的规则。

## 5. 组件

| 组件 | 说明 |
| --- | --- |
| `ActionButton` | 7 种 intent × filled / outline / ghost × xxs 24 / xs 32 / sm 40 / md 48 / lg 56；支持 loading、disabled、前后图标 |
| `ActionIconButton` | 纯图标圆形按钮，`contentDescription` 必填 |
| `StatusPill` | filled / outline / solid，rounded / pill / dot，md 30 / sm 24 / xs 16；可点击（`selected`）、可关闭（`onDismiss`） |
| `KmpCard` | default / emphasis（带阴影）/ list / plain / raised，sm / md |

图标暂用 material-icons-core 的 `ImageVector`。其余组件（Input、Tabs、BottomSheet、NavBar、Toast、Dialog、Skeleton…）按需补充。

## 6. 更新 token

token 数据源是 `tools/design-tokens/kmp-tokens.json`，修改后重新生成 Kotlin：

```bash
python3 tools/design-tokens/generate_kmp_tokens.py
```

## 7. 待确认

- **涨跌色**：token 中 `market.up` 为绿色（`#0EB862`）、`market.down` 为红色，而默认约定名为 `RedUp`，实际效果是绿涨红跌，需要和设计确认。
- **深色模式 Success / Warning 按钮**：前景使用 `text.inverse`（白色），与规则 3「实底前景用 `onSolid`」不一致，需要和设计确认。

## 8. 预览截图

`DesignSystemGallery` 的渲染结果：[light](./gallery-light.png) · [dark](./gallery-dark.png)
