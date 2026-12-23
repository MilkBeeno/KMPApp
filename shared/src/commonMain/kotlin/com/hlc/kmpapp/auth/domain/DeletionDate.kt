package com.hlc.kmpapp.auth.domain

/**
 * 注销申请提交后，账号在哪一天被删除：提交当天（按设备时区）加 [GRACE_DAYS] 天，写成「06 Jan 2027」。
 */
internal object DeletionDate {
    const val GRACE_DAYS: Int = 15

    /**
     * @param submittedAtMillis 提交时刻。
     * @param utcOffsetMillis 设备时区在那一刻比 UTC 快多少毫秒。
     */
    fun format(submittedAtMillis: Long, utcOffsetMillis: Long): String {
        val localDay = floorDiv(submittedAtMillis + utcOffsetMillis, MILLIS_PER_DAY) + GRACE_DAYS
        val (year, month, day) = civilDate(localDay)
        return "${day.toString().padStart(2, '0')} ${MONTHS[month - 1]} $year"
    }

    /** 从 1970-01-01 起的天数换成年月日（公历）。 */
    @Suppress("MagicNumber")
    private fun civilDate(daysSinceEpoch: Long): Triple<Long, Int, Int> {
        val z = daysSinceEpoch + 719_468
        val era = floorDiv(z, 146_097)
        val dayOfEra = z - era * 146_097
        val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val shiftedMonth = (5 * dayOfYear + 2) / 153
        val day = (dayOfYear - (153 * shiftedMonth + 2) / 5 + 1).toInt()
        val month = (if (shiftedMonth < 10) shiftedMonth + 3 else shiftedMonth - 9).toInt()
        val year = yearOfEra + era * 400 + if (month <= 2) 1 else 0
        return Triple(year, month, day)
    }

    private fun floorDiv(a: Long, b: Long): Long = if (a >= 0) a / b else -((-a + b - 1) / b)

    private const val MILLIS_PER_DAY = 86_400_000L
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
}
