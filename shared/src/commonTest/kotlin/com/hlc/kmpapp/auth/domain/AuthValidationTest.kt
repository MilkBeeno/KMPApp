package com.hlc.kmpapp.auth.domain

import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthValidationTest {
    @Test
    @Verifies("REQ-APP-AUTH-LOGIN-EMAIL/AC1")
    fun emailBoundaries() {
        val valid = listOf("a@b.co", "A.b+c_d-1@sub.example.com", "1@1.io")
        val invalid = listOf(
            "", "a", "a@b", "a@b.c", "@b.com", "a@.", "a b@c.com", " a@b.com", "a@b.com ", "a@b.com\n", "a@b.c1", "a@@b.com",
            "名@b.com",
        )

        valid.forEach { assertTrue(AuthValidation.isEmail(it), it) }
        invalid.forEach { assertFalse(AuthValidation.isEmail(it), "[$it]") }
    }
}
