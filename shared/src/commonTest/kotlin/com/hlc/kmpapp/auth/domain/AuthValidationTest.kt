package com.hlc.kmpapp.auth.domain

import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC1")
    fun shortPasswordFailsLengthButPassesCharacters() {
        assertFalse(AuthValidation.isPasswordLengthValid("abc123"))
        assertTrue(AuthValidation.isPasswordCharactersValid("abc123"))
        assertFalse(AuthValidation.isPasswordValid("abc123"))
    }

    @Test
    @Verifies("REQ-APP-AUTH-SET-PASSWORD/AC2")
    fun passwordBoundaries() {
        assertTrue(AuthValidation.isPasswordValid("abcd1234"))

        val lengths = mapOf(7 to false, 8 to true, 32 to true, 33 to false)
        lengths.forEach { (length, valid) ->
            assertEquals(valid, AuthValidation.isPasswordLengthValid("a1".repeat(17).take(length)), "$length 位")
        }
        assertTrue(AuthValidation.isPasswordLengthValid("  abcd1234  "), "长度按去掉首尾空格后算")

        val validCharacters = listOf("abcd1234", "abcd!@#$", "1234!@#$", "aB1~")
        val invalidCharacters = listOf("abcdefgh", "Abcdefgh", "12345678", "!@#$%^&*", "abcd 1234", "abcd1234中", "abcd1234é", "")
        validCharacters.forEach { assertTrue(AuthValidation.isPasswordCharactersValid(it), it) }
        invalidCharacters.forEach { assertFalse(AuthValidation.isPasswordCharactersValid(it), "[$it]") }
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC3")
    fun usernameLengthBoundaries() {
        val lengths = mapOf(2 to UsernameError.Length, 3 to null, 30 to null, 31 to UsernameError.Length)
        lengths.forEach { (length, error) ->
            assertEquals(error, AuthValidation.usernameError("a".repeat(length)), "$length 位")
        }
    }

    @Test
    @Verifies("REQ-APP-AUTH-PROFILE-SETUP/AC4")
    fun usernameCharacters() {
        listOf("bad name!", "abc def", "abc!", "名字abc", "a.b.c").forEach {
            assertEquals(UsernameError.Characters, AuthValidation.usernameError(it), it)
        }
        listOf("a-b_c", "Trader_01", "---", "___").forEach { assertNull(AuthValidation.usernameError(it), it) }
        assertEquals(UsernameError.Length, AuthValidation.usernameError("a!"), "两样都不对时报长度")
    }
}
