# 测试计划模板

用法：从下面围栏里的 `# 标题` 一行开始复制，放在 PRD 旁边。`<feature>-prd.md` 对应 `<feature>-test-plan.md`，只有 `prd.md` 的模块对应 `test-plan.md`。以 `📝` 开头的引用块复制后删掉。

````markdown
# {功能名} 测试计划

对应 PRD：[`{feature}-prd.md`](./{feature}-prd.md)

| 验收 | 层 | 端 | 说明 |
| --- | --- | --- | --- |
| REQ-{SCOPE}-{MODULE}-{FEATURE}/AC1 | unit | 全部 | {测试类名，或一句话说明断言什么} |
| REQ-{SCOPE}-{MODULE}-{FEATURE}/AC2 | ui | Web, iOS | {测试类名} |
| REQ-{SCOPE}-{MODULE}-{FEATURE}/AC3 | manual | Android | {操作步骤}；期望：{可判定结果} |

> 📝 每条验收至少一行；同一条验收可以有多行（如 unit 测逻辑、manual 再在真机看一遍）。
> 📝 层：unit / ui / platform / manual。端：全部 / Android / iOS / Web，多端用逗号分隔。
> 📝 manual 行的「说明」必须写操作步骤和期望结果；自动化行要有测试用 `@Verifies` 引用这条验收。
````
