package com.hlc.kmpapp.counter

/** 首页计数的规则，需求见 docs/product/counter/prd.md。 */
internal object Counter {
    const val INITIAL: Int = 0

    fun increment(count: Int): Int = count + 1

    fun reset(): Int = INITIAL

    fun canReset(count: Int): Boolean = count != INITIAL
}
