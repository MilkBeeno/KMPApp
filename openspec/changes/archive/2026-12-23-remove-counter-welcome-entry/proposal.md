## Why

计数器已经完成演示验证，用户要求删除首页演示并保留当前登录功能，将 Design system 入口移至 Welcome 右上角。需求见 docs/product/startup/prd.md。

## What Changes

- 删除演示首页、计数状态、计数规则、测试、字符串和平台标识演示接口。
- 未登录启动 Welcome，已登录或登录成功直接显示账号页，旧 Home 返回状态不再恢复。
- Welcome 固定顶栏右侧打开 Gallery，允许未登录预览、返回和恢复。
- 原计数器需求退役，历史归档保留；登录需求同步实际落点。

## Capabilities

### New Capabilities
- `startup`: 启动页清理与设计系统入口。

### Modified Capabilities
- `counter`: 移除点击计数和重置需求（Counter increment、Counter reset）。整份规格没有需求了，所以归档时直接删除 `openspec/specs/counter/`，不留空规格；原需求见归档的 `add-counter-reset`。
- `web-app-host`: 浏览器启动改用 Welcome/账号页，不再展示计数器和平台标识。

## Impact

共享 App 导航、Welcome、表单顶栏、账号及导航测试、演示源码与资源、产品与项目说明。依赖已保存的 auth 实现提交 8e8048f，不扩展其未完成的注册功能。
