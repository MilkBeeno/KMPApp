package com.hlc.kmpapp.auth.domain

import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AreaSearchTest {
    private val singapore = Area("Singapore", "65", "SG")

    @Test
    @Verifies("REQ-APP-AUTH-AREA-PICKER/AC2")
    fun nameDialCodeAndCountryCodeAllFindSingapore() {
        for (query in listOf("sing", "SING", "65", "SG", "sg", " sing ")) {
            assertTrue(singapore in AreaCatalog.search(query), query)
        }
        assertEquals(listOf(singapore), AreaCatalog.search("singap"))
        assertFalse(singapore in AreaCatalog.search("66"))
    }

    @Test
    fun everyResultContainsTheKeyword() {
        val results = AreaCatalog.search("an")
        assertTrue(results.isNotEmpty())
        results.forEach { area ->
            assertTrue(
                area.name.contains("an", ignoreCase = true) || area.countryCode.contains("an", ignoreCase = true), area.name,
            )
        }
    }

    @Test
    fun blankQueryListsEverythingAndNonsenseListsNothing() {
        assertEquals(AreaCatalog.all, AreaCatalog.search("  "))
        assertTrue(AreaCatalog.search("zzzz").isEmpty())
    }

    @Test
    fun catalogIsCompleteSortedByInitialAndWellFormed() {
        val all = AreaCatalog.all
        assertEquals(222, all.size)
        assertEquals(all.map { it.initial }.sorted(), all.map { it.initial }, "同一个首字母的条目要挨在一起")
        assertEquals(all.size, all.map { it.countryCode }.toSet().size, "两位代码用来区分每一行，不能重复")
        all.forEach { area ->
            assertTrue(area.dialCode.isNotEmpty() && area.dialCode.all(Char::isDigit), area.name)
            assertEquals(2, area.countryCode.length, area.name)
        }
        assertEquals(setOf("Canada", "United States"), all.filter { it.dialCode == "1" }.map { it.name }.toSet())
        // 抽查几条，其中三条是照搬 followme、与国际通用不同的区号（见 PRD 的 Q-AREA-CODES），改动它们要有意为之
        val codes = all.associate { it.countryCode to it.dialCode }
        assertEquals(
            listOf("86", "852", "44", "81", "335", "327", "441"),
            listOf("CN", "HK", "GB", "JP", "AL", "KZ", "BM").map(codes::getValue),
        )
        assertEquals(Area("Afghanistan", "93", "AF"), all.first())
        assertEquals(Area("Zimbabwe", "263", "ZW"), all.last())
    }
}
