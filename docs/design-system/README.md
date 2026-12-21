# Cellor 设计规范

KMPApp 的界面统一使用 Cellor 设计系统：一套语义 token（颜色、间距、圆角、尺寸、字体、阴影、动效）、
根主题 `CellorTheme`，以及基于 token 实现的公共组件。

代码位置：`shared/src/commonMain/kotlin/com/hlc/kmpapp/designsystem/`

```
designsystem/
├── foundation/          ← 生成代码，勿手改
│   ├── CellorColors.kt      语义色 light / dark
│   ├── CellorTokens.kt      Space / Radius / LineWidth / Size / Opacity / ZIndex / Breakpoint / Motion / 组件 token
│   ├── CellorTypography.kt  字阶 + 字体族
│   └── CellorShadows.kt     阴影 light / dark
├── theme/
│   ├── CellorTheme.kt       主题入口与访问器
│   └── CellorShadowModifier.kt  Modifier.cellorShadow
├── components/          ← ActionButton / ActionIconButton / StatusPill / CellorCard
└── gallery/             ← 设计系统预览页（首页「Design system」入口）
```

设计系统全部是 `internal`：`shared` 开启了 `explicitApi()`，且只对外导出 `App`。

## 1. 使用

`ui/AppTheme` 已委托给 `CellorTheme`，页面写在 `AppTheme { }` 内即可：

```kotlin
AppTheme {
    Text("标题", style = CellorTheme.typography.title.md, color = CellorTheme.colors.text.primary)
    Spacer(Modifier.height(CellorSpace.Stack.md))
    ActionButton(label = stringResource(Res.string.xxx), onClick = {}, intent = ActionButtonIntent.Brand)
}
```

`CellorTheme` 的可选参数：

```kotlin
CellorTheme(
    mode = CellorThemeMode.System,                        // System / Light / Dark
    marketColorConvention = MarketColorConvention.RedUp,  // RedUp / GreenUp
    fonts = CellorFontFamilies(financial = dinFontFamily), // 可选：注入 DIN 金融数字字体
) { ... }
```

`CellorTheme` 同时设置了 `MaterialTheme` 的 colorScheme / typography / shapes，
页面中的 Material3 组件（如首页的 `Card`、`Button`）也会使用 Cellor 的颜色、字阶和圆角。
新代码优先使用 Cellor 组件。

界面文案按项目约定放在 `composeResources/values/strings.xml`，组件不硬编码文案。

## 2. Token

token 分三层，业务和组件只能使用语义层和组件层：

```
语义层   CellorTheme.colors.*、CellorSpace.*、CellorRadius.*、CellorSize.* …
组件层   CellorComponentTokens.*（按钮、卡片等的专属尺寸与圆角）
```

### 2.1 颜色 `CellorTheme.colors`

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

### 2.2 间距 `CellorSpace`（4pt Grid）

| Token | 值 | 用途 |
| --- | --- | --- |
| `Page.Padding.X.{sm,md,lg}` | 12 / 16 / 20 | 页面左右边距，默认 md |
| `Inset.{xxs…xl}` | 4 / 8 / 12 / 16 / 24 / 32 | 容器内边距 |
| `Stack.{xxs…xl2}` | 2 / 4 / 8 / 12 / 16 / 24 / 32 | 纵向间距 |
| `Inline.{xs,sm,md,lg,tab,xl}` | 4 / 8 / 12 / 16 / 24 / 24 | 横向间距 |
| `Section.{sm…xl}` | 16 / 24 / 32 / 40 | 区块间距 |

### 2.3 圆角 `CellorRadius`

`none 0 · xxs 2 · xs 4 · sm 8 · md 12 · lg 16 · xl 24 · full 999`，语义别名：
`card 16 / sheet 24 / input 8 / control 8 / pill 999`。

组件 token（`CellorComponentTokens`）：按钮 xs/sm = 8、md/lg = 12；卡片 = 8；Toast = 12；FilterDropdown = 8。

### 2.4 字体 `CellorTheme.typography`

| 分组 | 档位（字号 / 行高 / 字重） |
| --- | --- |
| `display` | lg 40/52/700 · md 32/44/700 · sm 28/36/700 |
| `title` | xl 24/32/700 · lg 20/28/500 · md 16/22/500 · sm 14/20/500 |
| `body` | xl 18/28 · lg 16/24 · md 14/20 · sm 12/16（400） |
| `label` | lg 14/20 · md 12/16（500） |
| `button` | sm 12/16 · md 14/20 · lg 16/22 · xl 18/24（500） |
| 单项 | `caption` 12/16/400 · `micro` 10/12/500 · `cardTitle` 15/20/500 |

字号、行高、字距单位为 sp；行高固定并居中，控件高度不受字体自带留白影响。
字体族：`sans` 正文、`mono` 等宽、`financial` 金融数字（DIN，需通过 `CellorFontFamilies` 注入，默认回退系统字体）。

### 2.5 其它

- `CellorSize.*`：按钮 / 控件 / 图标 / 头像 / Tag / Badge / 列表行等通用尺寸
- `CellorLineWidth`：divider 0.5 · border 1 · selected 2
- `CellorOpacity`：disabled 0.4 · pressed 0.12 · hover 0.08 · loading 0.6
- `CellorMotion`：fast 150 / default 200 / slow 300，overlay / surface / drawer / toast 进出场，
  用 `tween(token.durationMillis, easing = token.easing)` 消费
- `CellorTheme.shadows`：none / card / popover / drawer / modal，用 `Modifier.cellorShadow(layers, shape)`，
  放在 `background` 之前

## 3. 规则（必须遵守）

1. **只用语义 token**：组件与页面禁止写死十六进制颜色和裸 dp 数值；颜色取 `CellorTheme.colors`，尺寸取 `CellorSpace` / `CellorRadius` / `CellorSize`。
2. **禁止用品牌色表达涨跌 / 盈亏**；涨跌只用 `market.*`，且不要在 `surface.feedback` 上放涨跌色文字。
3. **实底上的前景必须用同组 `onSolid`**，不要假定永远是白色。
4. **按钮 intent**：`Brand` 只用于关系建立、公开发布、主动沟通、交易转化；普通主操作用 `Primary`（中性黑）；次级用 `Neutral`（自动 outline）。`Ghost` 只用于图片 / 视频 / banner 上。
5. **禁用态**：保留原色，整体 `CellorOpacity.disabled`（0.4）。
6. **标签统一走 `StatusPill`**：禁止 `Box + background + 小字` 自建标签；`StatusPillTone` 不允许扩展涨跌色。
7. **卡片圆角**用 `CellorComponentTokens.Card.radius`，BottomSheet 顶角用 `CellorRadius.sheet`，圆 / 胶囊用 `CircleShape`。
8. 图标点击热区 ≥ `CellorSize.Touch.min`（40）；导航栏图标 24、热区 44。
9. 新组件只消费语义 token，不读取业务私有主题。

## 4. 组件

| 组件 | 说明 |
| --- | --- |
| `ActionButton` | 7 种 intent × filled / outline / ghost × xxs 24 / xs 32 / sm 40 / md 48 / lg 56；支持 loading、disabled、前后图标 |
| `ActionIconButton` | 纯图标圆形按钮，`contentDescription` 必填 |
| `StatusPill` | filled / outline / solid，rounded / pill / dot，md 30 / sm 24 / xs 16；可点击（`selected`）、可关闭（`onDismiss`） |
| `CellorCard` | default / emphasis（带阴影）/ list / plain / raised，sm / md |

图标暂用 material-icons-core 的 `ImageVector`。其余组件（Input、Tabs、BottomSheet、NavBar、Toast、Dialog、Skeleton…）按需补充。

## 5. 更新 token

token 数据源是 `tools/design-tokens/cellor-tokens.json`，修改后重新生成 Kotlin：

```bash
python3 tools/design-tokens/generate_cellor_tokens.py
```

## 6. 待确认

- **涨跌色**：token 中 `market.up` 为绿色（`#0EB862`）、`market.down` 为红色，而默认约定名为 `RedUp`，实际效果是绿涨红跌，需要和设计确认。
- **深色模式 Success / Warning 按钮**：前景使用 `text.inverse`（白色），与规则 3「实底前景用 `onSolid`」不一致，需要和设计确认。
- 首页的 `AppSpacing`（含 28dp 等非 4pt 值）尚未迁移到 `CellorSpace`。

## 7. 预览截图

`DesignSystemGallery` 的渲染结果：[light](./gallery-light.png) · [dark](./gallery-dark.png)
