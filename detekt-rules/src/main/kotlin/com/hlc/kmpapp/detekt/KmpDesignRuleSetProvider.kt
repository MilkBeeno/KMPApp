package com.hlc.kmpapp.detekt

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.api.RuleSet
import io.gitlab.arturbosch.detekt.api.RuleSetProvider

/** KMP 设计规范的 detekt 规则集，配置键为 `kmp-design`。 */
class KmpDesignRuleSetProvider : RuleSetProvider {
    override val ruleSetId: String = "kmp-design"

    override fun instance(config: Config): RuleSet = RuleSet(
        ruleSetId,
        listOf(
            HardcodedColor(config),
            HardcodedDp(config),
            HardcodedSp(config),
            HardcodedCornerRadius(config),
            HardcodedOpacity(config),
            HardcodedAnimationDuration(config),
            HardcodedEasing(config),
            HardcodedTextStyle(config),
            RawShadow(config),
            MaterialThemeAccess(config),
            HardcodedUiText(config),
            TestTagNaming(config),
        ),
    )
}
