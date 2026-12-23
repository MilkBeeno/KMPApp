---
name: kmp-test
description: |
  KMPApp 从 PRD 验收到测试的做法：写测试计划、给每条验收选测试层、用 @Verifies 把测试绑到验收、testTag 命名、变异验证，以及追溯检查脚本。
  改编自 cellor-core 的 cellor-test skill，按 Kotlin Multiplatform 项目裁剪。
  Use when: 为一个需求写测试或测试计划、检查需求覆盖、给界面元素加 testTag。
  Triggers: "写测试", "测试计划", "需求覆盖", "追溯检查", "testTag", "write tests", "test plan"
---

# kmp-test：从验收到测试

一条验收从 PRD 走到测试，要经过三站，每站都用同一个编号 `<REQ-ID>/AC<n>`（如 `REQ-APP-COUNTER-INCREMENT/AC1`）：

```
PRD 里的「- **验收 AC1**：Given…」
  → 测试计划里的一行：这条验收用哪一层测、在哪端测
  → 测试代码里的 @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")
```

`tools/spec-check/trace_check.py` 核对这三站是否对得上。PRD 怎么写验收见 [`kmp-prd`](../kmp-prd/SKILL.md)；整条交付流程见 [`kmp-delivery`](../kmp-delivery/SKILL.md)。

---

## 步骤

### 1. 读验收

打开 PRD 的「详细功能需求」，列出所有 `- **验收 AC<n>**`。每条验收的 Given 是测试的前置，When 是操作，Then 是断言。Then 写不出确定的值，就回 PRD 改验收，不在测试里猜。

### 2. 写测试计划

从 [`references/test-plan-template.md`](references/test-plan-template.md) 复制，放在 PRD 旁边：`docs/product/<module>/<feature>-test-plan.md`（只有 `prd.md` 的模块用 `test-plan.md`）。每条验收至少一行。测试计划在交付流程第 ② 步和 PRD、OpenSpec change 一起写，第 ③ 步一起评审。

### 3. 给每条验收选层

| 层 | 测什么 | 放在哪 | 运行 |
| --- | --- | --- | --- |
| `unit` | 状态变化、计算、格式化、校验规则 | `shared/src/commonTest/` | 三端都跑 |
| `ui` | 要渲染界面才能判的：文案、显示与隐藏、点击后的界面变化 | `shared/src/commonTest/`，用 `runComposeUiTest` | 三端都跑，见下方说明 |
| `platform` | `expect`/`actual` 的平台实现 | `androidUnitTest` / `iosTest` / `wasmJsTest` | 对应平台 |
| `manual` | 依赖真机行为（旋转、系统返回手势、权限弹窗、键盘），或暂时无法自动化 | 测试计划里写步骤 | 人工，选一个能让验收失败的端 |

选层原则：

- **能往下放就往下放**：能用 `unit` 判的不用 `ui`，能自动化的不用 `manual`。逻辑写在 composable 里导致只能用 `ui` 测时，先把逻辑抽成可单测的函数或状态类。
- **每层只测自己那一份**：`unit` 测「计数从 3 变成 4」，`ui` 测「按钮上显示 Clicked 4 times」，不在 `ui` 里重复测计算。
- **`ui` 层怎么写**：界面测试写在 `shared/src/commonTest/`，三端都跑，测试计划的「端」写 `全部`。Android 用 Robolectric 在 JVM 上跑（`:shared:testDebugUnitTest`，不需要模拟器），iOS 在模拟器上跑（`:shared:iosSimulatorArm64Test`），Web 在浏览器里跑（`:shared:wasmJsBrowserTest`）。照着 `WelcomeScreenUiTest.kt` 写，注意四点：
  - 测试类继承 `UiTestBase`。Android 需要的准备（Robolectric 运行器、登记宿主 Activity、启动 Compose 资源的 ContentProvider）都在它的 Android 实现里，不继承的话 Android 上读不到字符串。
  - 字符串资源在 Web 上靠 fetch 异步加载。`waitUntil` 会占住唯一的 JS 线程，资源永远加载不完；等文案出现用 `testing/AwaitNode.kt` 的 `awaitNode(matcher)`，它每轮让出真实时间再查。只判启用状态、不读文案的测试不用等。
  - 浏览器测试默认取不到资源文件，靠 `shared/karma.config.d/compose-resources.js` 提供，不要删。
  - 只在某一端成立的界面测试放那一端的源集，「端」写那一端。例如「界面销毁重建后状态保留」用 `StateRestorationTester`，只有 Android 的测试环境支持，需要此类验收时在 `androidUnitTest` 用 `StateRestorationTester` 模拟；已退役计数器的恢复测试已删除。
- **选哪一端**：平台相关的验收，选一个验收不成立时真的会失败的端。旋转后状态保留只在 Android 上测：Android 旋转会重建界面，iOS 旋转不重建，测了也发现不了回归。

### 4. 写测试

```kotlin
package com.hlc.kmpapp.counter

import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals

class CounterStateTest {
    @Test
    @Verifies("REQ-APP-COUNTER-INCREMENT/AC1")
    fun incrementFromZeroShowsOne() {
        val state = CounterState(count = 0)          // Given
        val next = state.increment()                 // When
        assertEquals(1, next.count)                  // Then
    }
}
```

- **每个验证需求的测试都加 `@Verifies`**，参数可以写多个：`@Verifies("…/AC1", "…/AC2")`。注解定义在 `shared/src/commonTest/kotlin/com/hlc/kmpapp/testing/Verifies.kt`，平台测试源集也能用。
- 测试函数名用英文驼峰描述行为（`incrementFromZeroShowsOne`），不带需求编号：编号写在注解里，函数名在 Android、iOS、Wasm 上都不会出问题。
- **断言写 Then 里的确定值**：PRD 写「Clicked 1 times」，就断言这个值或它的来源，不断言「非空」。
- 一个测试只验一件事；Given / When / Then 三段用空行或注释分开。
- 不验证需求的测试（平台工具、内部函数）可以不加注解。

### 5. 给界面元素加 testTag

`ui` 层测试靠 testTag 找元素。命名 `<module>.<screen>.<element>`，三段都是小写开头的驼峰：

```kotlin
internal object CounterTestTags {
    const val INCREMENT_BUTTON = "counter.home.incrementButton"
}

ActionButton(
    label = stringResource(Res.string.home_click_count, count),
    onClick = onIncrement,
    modifier = Modifier.testTag(CounterTestTags.INCREMENT_BUTTON),
)
```

- tag 集中定义在 `<Screen>TestTags` 对象里，放在界面代码旁边（`commonMain`），界面和测试引用同一个常量。拼 tag 用的前缀等辅助常量写成 `private`。
- 列表项用插值：`"counter.history.item$index"`。
- detekt 规则 `TestTagNaming` 会检查 `testTag("…")`、`semantics { testTag = "…" }` 的字符串，以及 `*TestTags` 对象（含嵌套对象）里非 private 的值。

### 6. 变异验证

测试全绿不代表测试有效。对每条 **P0** 验收：

1. 临时把实现改坏（如把 `count + 1` 改成 `count + 2`，或删掉一个分支）。
2. 跑对应测试，确认它变红。
3. 改回去，确认变绿。

改坏的代码不提交。在交付说明里记一句「P0 验收已做变异验证：<怎么改坏的> → <哪个测试变红>」。测试在改坏后仍然是绿的，说明断言写得太松，回第 4 步改。

### 7. 运行与检查

```bash
./gradlew :shared:testDebugUnitTest      # Android 侧（JVM）
./gradlew :shared:wasmJsBrowserTest      # Web，需要 Chrome
./gradlew :shared:allTests               # 全部 target，需要 Xcode 才能跑 iOS
python3 tools/spec-check/trace_check.py  # 追溯检查
```

### 8. 更新 PRD 状态

追溯检查按 PRD「文档信息」里的状态决定严格程度：

| 状态 | 覆盖缺口 |
| --- | --- |
| 草稿 / 评审中 / 已确认 / 归档 | 不检查，只核对已有引用是否有效 |
| 开发中 | 报 warning：里程碑还没做完，可以有缺口 |
| 已发布 | 报 error：每条验收都必须在测试计划里，自动化行都必须有测试 |

开始写代码时把状态改成「开发中」，全部里程碑完成时改成「已发布」。想提前确认是否已经全覆盖，加 `--strict`。

---

## 追溯检查规则

`trace_check.py` 输出的规则编号：

| 编号 | 检查 | 级别 |
| --- | --- | --- |
| TRACE01 | `@Verifies` 和测试计划里的引用格式为 `REQ-…/AC<n>` | error |
| TRACE02 | 引用的验收在 PRD 里存在 | error |
| TRACE03 | 测试计划有对应的 PRD | error |
| TRACE04 | 层和端的取值合法 | error |
| TRACE05 | manual 行写了步骤与期望 | error |
| TRACE06 | 有 REQ 的 PRD 有测试计划 | 随状态 |
| TRACE07 | 每条验收都在测试计划里 | 随状态 |
| TRACE08 | 计划为自动化的每一行，都有**同一层**的测试用 `@Verifies` 引用（用了 `runComposeUiTest` 的文件算 `ui`，其余 `commonTest` 算 `unit`、平台源集算 `platform`） | 随状态 |
| TRACE09 | 每条 REQ 在 OpenSpec 某个 `specs/` 下的 spec 里被承接 | PRD 开发中 / 已发布时报 warning |
| TRACE10 | OpenSpec 文档里提到的 REQ-ID 在 PRD 里存在；已归档的变更（`openspec/changes/archive/`）除外，它们是历史记录 | error |
| TRACE11 | 测试计划里没有遗留 `{占位}` | error |

## 完成标准

- [ ] 每条验收都在测试计划里，选层理由站得住
- [ ] 自动化的验收都有 `@Verifies` 测试，断言的是 Then 里的确定值
- [ ] manual 的验收写了步骤与期望，并已在对应端实际走过
- [ ] P0 验收做过变异验证
- [ ] `trace_check.py` 无 error；PRD 已发布时 `--strict` 也无 error
- [ ] 新加的 testTag 符合命名，detekt 通过
