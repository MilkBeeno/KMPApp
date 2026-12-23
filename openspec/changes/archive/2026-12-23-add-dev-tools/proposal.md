## Why

联调时要在几套后端之间切换、检查深浅两种主题、随时看设计系统预览。现在换后端只能改本机配置重新打包。需求见 docs/product/devtools/prd.md。

## What Changes

- 新增构建开关 `kmpapp.devtools` 和域名列表配置 `kmpapp.api.hosts`；开关默认关闭，关闭时应用行为与现在完全一样。
- 开关打开时，所有页面上有一个可拖动的悬浮球，点开进入开发工具页。
- 去掉欢迎页右上角的设计系统入口；预览只从开发工具页进入，主题与开发工具页用同一份设置。
- 开发工具页提供：设计系统预览入口、主题切换（跟随系统 / 浅色 / 深色）、接口域名切换（只在配置的列表里选）；主题和域名都是点开底部弹窗选择。
- 接口地址和环境标记从「构建时固定」改为「运行时可换」；切换时清掉本机会话并回到欢迎页。

## Capabilities

### New Capabilities
- `dev-tools`: 悬浮球、开发工具页、主题切换与接口域名切换。

### Modified Capabilities
- `startup`: 去掉欢迎页右上角的设计系统入口（Welcome design system entry）。对应的产品需求已退役、编号不再存在，追溯检查不允许规格继续引用它，所以这条 Requirement 直接从 `openspec/specs/startup/spec.md` 删掉，不走归档时合并。

## Impact

`AppConfig` 与 `ApiClient`（接口地址改为运行时读取）、`AppContainer`、`App`（主题模式、悬浮球）、导航（新增一页）、构建配置与 README。不引入新依赖。没开开关的包不读取任何开发工具的存储。
