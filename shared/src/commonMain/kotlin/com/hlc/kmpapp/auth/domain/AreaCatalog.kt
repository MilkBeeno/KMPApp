package com.hlc.kmpapp.auth.domain

/**
 * @property dialCode 电话区号，只有数字，如 65。
 * @property countryCode 两位国家代码，如 SG。
 */
internal data class Area(val name: String, val dialCode: String, val countryCode: String) {
    /** 分组用的首字母。 */
    val initial: Char get() = name.first().uppercaseChar()
}

/** 随应用打包的国家 / 地区列表。 */
internal object AreaCatalog {
    val all: List<Area> by lazy {
        AREA_DATA.trim().lines().map { line ->
            val (name, dialCode, countryCode) = line.split('|')
            Area(name, dialCode, countryCode)
        }
    }

    /** 名称、区号或两位代码包含 [query] 的条目，不区分大小写；[query] 为空时是全部。 */
    fun search(query: String): List<Area> {
        val keyword = query.trim()
        if (keyword.isEmpty()) return all
        return all.filter {
            it.name.contains(keyword, ignoreCase = true) ||
                it.dialCode.contains(keyword) ||
                it.countryCode.contains(keyword, ignoreCase = true)
        }
    }
}
