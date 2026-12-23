# 开发工具 测试计划

对应 PRD：[prd.md](prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-APP-DEVTOOLS-ENTRY/AC1 | ui | 全部 | `DevToolsUiTest`：开关打开时欢迎页上有悬浮球，进开发工具页后没有 |
| REQ-APP-DEVTOOLS-ENTRY/AC2 | ui | 全部 | `DevToolsUiTest`：开关关闭时没有悬浮球，开发工具页和设计系统预览都会自己关掉 |
| REQ-APP-DEVTOOLS-ENTRY/AC2 | unit | 全部 | `DevToolsTest`：开关关闭时忽略存下的域名和主题，也不恢复开发工具页 |
| REQ-APP-DEVTOOLS-ENTRY/AC3 | ui | 全部 | `DevToolsUiTest`：点悬浮球进入「Developer tools」，返回后回到原页面 |
| REQ-APP-DEVTOOLS-ENTRY/AC4 | ui | 全部 | `DevToolsUiTest`：拖动后位置改变且没有打开工具页，进出工具页后位置不变；拖出屏幕时停在屏幕内 |
| REQ-APP-DEVTOOLS-ENTRY/AC5 | ui | 全部 | `DevToolsUiTest`：从工具页打开设计系统，返回后在工具页；`WelcomeScreenUiTest`：欢迎页没有入口 |
| REQ-APP-DEVTOOLS-THEME/AC1 | ui | 全部 | `DevToolsUiTest`：行内显示「System」；点开弹窗有三项，「System」选中 |
| REQ-APP-DEVTOOLS-THEME/AC2 | ui | 全部 | `DevToolsUiTest`：在弹窗里点「Dark」后弹窗收起，行内显示「Dark」并已保存；直接关掉弹窗时不变 |
| REQ-APP-DEVTOOLS-THEME/AC2 | unit | 全部 | `DevToolsTest`：选深色后当前主题为深色 |
| REQ-APP-DEVTOOLS-THEME/AC2 | manual | 全部 | 在弹窗里点「Dark」，再回到其他页面；期望：所有页面都是深色背景、浅色文字 |
| REQ-APP-DEVTOOLS-THEME/AC4 | ui | 全部 | `DevToolsUiTest`：预览页右上角显示应用的主题，点它后应用主题跟着变，回到工具页显示同一个 |
| REQ-APP-DEVTOOLS-THEME/AC3 | unit | 全部 | `DevToolsTest`：用同一份存储新建后主题仍是深色 |
| REQ-APP-DEVTOOLS-HOST/AC1 | unit | 全部 | `DevToolsTest`：配置串解析出的名称、地址、环境标记与顺序，不合规的地址被丢弃 |
| REQ-APP-DEVTOOLS-HOST/AC1 | ui | 全部 | `DevToolsUiTest`：行内显示当前地址；点开弹窗列出各项，当前项选中 |
| REQ-APP-DEVTOOLS-HOST/AC2 | ui | 全部 | `DevToolsUiTest`：已登录时在弹窗里点另一项，进入欢迎页并提示；之后的登录请求发往新地址并带 `env` 请求头，不带旧凭证 |
| REQ-APP-DEVTOOLS-HOST/AC2 | unit | 全部 | `DevToolsTest`：先结束会话再换地址；切换时还没返回的登录结果作废，旧凭证不发到新地址 |
| REQ-APP-DEVTOOLS-HOST/AC3 | unit | 全部 | `DevToolsTest`：用同一份存储新建后仍是切换后的地址与环境标记 |
| REQ-APP-DEVTOOLS-HOST/AC4 | unit | 全部 | `DevToolsTest`：恢复默认后等于构建配置，存下的值被清掉 |
| REQ-APP-DEVTOOLS-HOST/AC4 | ui | 全部 | `DevToolsUiTest`：列表里没有默认地址时弹窗多出「Use build default」，点它后恢复；列表里有默认地址时不显示 |
| REQ-APP-DEVTOOLS-HOST/AC5 | unit | 全部 | `DevToolsTest`：选当前项时返回「没变」，会话保留 |
| REQ-APP-DEVTOOLS-HOST/AC5 | ui | 全部 | `DevToolsUiTest`：点当前项后弹窗收起，仍在工具页且保持登录 |

验证记录：Android 295 项、Web 290 项、iOS 模拟器 291 项测试通过；Android APK、Web 生产构建和 iOS 模拟器构建通过。iOS 模拟器上实际走查：悬浮球打开工具页、在弹窗里切到深色后全应用变深色、在弹窗里切换域名后回欢迎页并提示、拖动后停在屏幕内且不触发点击、重启后主题与域名保持。Android 真机或模拟器、浏览器里没有实际走查，也没有连真实后端。

P0 变异验证（改一处源码，确认对应测试失败，再恢复）：开关关闭时仍创建开发工具；切换域名不结束会话；切换后请求仍发往旧地址；工具页上仍显示悬浮球；不作废旧环境的响应。五项都被测试发现。
