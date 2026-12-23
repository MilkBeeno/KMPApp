# 启动页 · 移除计数演示与设计系统入口 PRD

**目录**

1. [文档信息](#文档信息)
2. [背景与目标](#背景与目标)
3. [用户场景与故事](#用户场景与故事)
4. [主流程](#主流程)
5. [非目标](#非目标)
6. [详细功能需求](#详细功能需求)
7. [待确认 Open Items](#待确认-open-items)
8. [关联文档](#关联文档)
9. [附录](#附录)

## 文档信息

| 项目 | 内容 |
| --- | --- |
| 文档版本 | 1.1 |
| 状态 | 已发布 |
| 创建日期 | 2026-12-22 |
| 最后更新 | 2026-12-23 |
| 作者 | hulinchun / Codex |
| 评审人 | Codex |
| 模块 | startup |
| 端 | 三端共享 |
| 页面 | Welcome、Design system、Account Info |
| 原型 | 暂无原型（仅文字需求），入口固定在 Welcome 右上角 |

## 背景与目标

计数器已完成三端验证，不再作为产品首页保留。保留现有登录功能，在 Welcome 提供设计系统入口。

### 目标用户

| 用户角色 | 画像描述 | 核心诉求 | 当前痛点 | 使用频率 |
| --- | --- | --- | --- | --- |
| 应用体验者 | 验证应用界面与登录的人 | 从 Welcome 登录或预览设计系统 | 演示计数页面占据启动路径 | 高 |

## 用户场景与故事

| 故事 ID | 角色 | 动作 | 价值 | 优先级 | 验收标准 | 关联 REQ |
| --- | --- | --- | --- | --- | --- | --- |
| US-001 | 应用体验者 | 我希望直接看到 Welcome 或已有账号 | 以便不用经过计数演示 | P0 | 访客进 Welcome，已登录进 Account Info，无计数器 | REQ-APP-STARTUP-CLEAN |
| US-002 | 应用体验者 | 我希望从 Welcome 右上角打开设计系统 | 以便预览组件后继续登录 | P1 | 右上角入口可打开、返回和恢复 | REQ-APP-STARTUP-GALLERY |

优先级判据：P0 = 启动或登录路径不可用；P1 = 组件预览不可访问。

## 主流程

```mermaid
flowchart LR
  START["启动"] --> WELCOME["Welcome（未登录）"]
  START --> ACCOUNT["Account Info（已登录）"]
  WELCOME -->|右上角 Design system| GALLERY["设计系统"]
  GALLERY -->|返回| WELCOME
  WELCOME -->|Sign In| LOGIN["邮箱登录"]
  LOGIN -->|成功| ACCOUNT
  ACCOUNT -->|退出| WELCOME
```

异常支线：网络或登录失败沿用登录需求；保存期与提交期没有新增输入；旧演示页面的恢复状态失效时按当前会话选择启动页。

## 非目标

- 不扩展注册、验证码或账号管理功能——本次只清理演示页面并迁移入口。
- 不更改设计系统组件或主题——保留现有 Gallery 内容和主题切换。

## 详细功能需求

### REQ-APP-STARTUP-CLEAN 移除计数演示

- **功能描述**：主线 **START** 的启动行为——移除演示首页、计数状态、按钮和平台信息展示，保留登录功能。
- **验收 AC1**：Given 未登录；When 冷启动；Then 显示 Welcome，不显示计数按钮、Reset 或平台信息演示卡片。
- **验收 AC2**：Given 已登录；When 冷启动或邮箱登录成功；Then 进入「Account Info」，返回栈不包含演示首页或登录页面。
- **验收 AC3**：Given 系统保留了旧演示首页的返回状态；When 恢复应用；Then 丢弃旧状态，按当前会话进入 Welcome 或 Account Info。

### REQ-APP-STARTUP-GALLERY 启动页设计系统入口

- **功能描述**：主线 **WELCOME** 的预览行为——在 Welcome 固定顶栏右上角提供「Design system」文字入口。
- **验收 AC1**：Given 位于 Welcome；When 点击右上角「Design system」；Then 打开设计系统预览页面，不要求登录。
- **验收 AC2**：Given 从 Welcome 打开设计系统；When 返回；Then 回到 Welcome，仍可点「Sign In」进入邮箱登录。
- **验收 AC3**：Given 未登录且系统保存了 Welcome 到设计系统的返回栈；When 恢复；Then 仍可显示设计系统并返回 Welcome。

## 待确认 Open Items

无；范围已由用户确认。

## 关联文档

| 文档 | 它管什么 | 与本册的界 |
| --- | --- | --- |
| [测试计划](test-plan.md) | 验收验证 | 引用验收编号 |
| `openspec/changes/archive/2026-12-23-remove-counter-welcome-entry/` | 方案与任务 | 实现和移除规格 |
| `openspec/specs/startup/spec.md` | 本需求落成的行为规格 | 验收以本册为准，规格只引用编号 |
| [登录需求](../auth/login-prd.md) | 登录与会话 | 本册替换演示首页的落点 |

## 附录

### 版本记录

| 版本 | 日期 | 变更类型 | 变更摘要 |
| --- | --- | --- | --- |
| 1.1 | 2026-12-23 | 细节级 | 随 MilkBeeno/KMPApp#15 合入主线后归档变更；计数器的历史 PRD 与规格已删除，原文见归档的 `add-counter-reset` |
| 1.0 | 2026-12-22 | 范围级 | 用户确认移除计数器，入口迁移到 Welcome，保留登录 |
