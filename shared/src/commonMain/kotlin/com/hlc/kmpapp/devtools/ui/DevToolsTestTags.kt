package com.hlc.kmpapp.devtools.ui

/** 开发工具的 testTag，界面与界面测试共用。 */
internal object DevToolsTestTags {
    const val BALL: String = "devtools.floating.ballButton"
    const val DESIGN_SYSTEM: String = "devtools.tools.designSystemRow"
    const val THEME: String = "devtools.tools.themeRow"
    const val HOST: String = "devtools.tools.hostRow"
    const val DEFAULT_HOST: String = "devtools.hostSheet.defaultRow"
    private const val THEME_PREFIX = "devtools.themeSheet.modeRow"
    private const val HOST_PREFIX = "devtools.hostSheet.hostRow"

    /** [mode] 是主题模式的名字：System、Light、Dark。 */
    fun theme(mode: String): String = "$THEME_PREFIX$mode"

    /** [index] 是这一项在配置里的顺序，从 0 开始。 */
    fun host(index: Int): String = "$HOST_PREFIX$index"
}
