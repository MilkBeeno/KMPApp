# 产品需求文档（PRD）

本目录存放 KMPApp 的产品需求文档。写法、需求编号和自检规则见 [`spec/skills/kmp-prd/SKILL.md`](../../spec/skills/kmp-prd/SKILL.md)，新文档从 [PRD 模板](../../spec/skills/kmp-prd/references/prd-template.md) 复制。需求从 PRD 走到代码的完整流程见 [`spec/workflow.md`](../../spec/workflow.md)。

## 落点

```
docs/product/
├── README.md                 本文件：落点规则与模块清单
└── <module>/                 一个业务模块一个目录，目录名用小写英文（如 auth、settings）
    ├── prd.md                模块总纲：模块职责、功能地图、文档地图；不写 REQ 单元
    ├── <feature>-prd.md      功能需求 PRD：按模板的十二章骨架写，REQ 单元写在这里
    └── <feature>-test-plan.md  测试计划：每条验收用哪一层测（见 spec/skills/kmp-test）
```

- 模块很小、只有一份功能需求时，可以只写 `prd.md`，按功能需求 PRD 的骨架写，测试计划对应为 `test-plan.md`。
- 文件名用小写英文加连字符，不带版本号和日期；版本记在文档的「附录 · 版本记录」里。
- 原型、设计稿等附件放在同一模块目录下的 `assets/`。
- PRD 只写「做成什么样算完成」，不写实现方案。设计方案写在 OpenSpec change 里（`openspec/changes/<change>/`），测试写在代码里，三者靠需求 ID 串起来。

## 模块清单

| 模块 | 目录 | 说明 |
| --- | --- | --- |
| 启动页 | [`startup/`](startup/prd.md) | 启动路径 |
| 开发工具 | [`devtools/`](devtools/prd.md) | 悬浮球、主题切换与接口域名切换，只在开了构建开关的包里 |
| 接口协议 | [`contract/`](contract/prd.md) | Kotlin 单一来源、协议验证与文档 |
| 账号与登录 | [`auth/`](auth/prd.md) | 登录、注册、找回密码、会话与账号管理 |

> 新增模块时在这里加一行。这张表不登记 MODULE 码：码以模块 PRD 里的 REQ 标题为准，取码规则见 PRD skill 的「需求 ID」一节。
