package com.hlc.kmpapp.ui

import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CaptchaControllerTest {
    @Test
    fun withoutAnAddressItCountsAsDismissed() = runTest {
        val controller = CaptchaController(url = "")

        assertNull(controller.requestTicket())
        assertNull(controller.active.value)
    }

    @Test
    fun pageIsShownUntilTheTicketArrives() = runTest {
        val controller = CaptchaController("https://captcha.test")
        val ticket = async { controller.requestTicket() }
        controller.active.first { it != null }

        controller.complete("ticket-9")

        assertEquals("ticket-9", ticket.await())
        assertNull(controller.active.value)
    }

    @Test
    fun dismissingGivesNoTicket() = runTest {
        val controller = CaptchaController("https://captcha.test")
        val ticket = async { controller.requestTicket() }
        controller.active.first { it != null }

        controller.dismiss()

        assertNull(ticket.await())
        assertNull(controller.active.value)
    }

    @Test
    fun pageClosesWhenTheRequestIsCancelled() = runTest {
        val controller = CaptchaController("https://captcha.test")
        val ticket = async { controller.requestTicket() }
        controller.active.first { it != null }

        ticket.cancelAndJoin()

        assertNull(controller.active.value)
        controller.complete("late")
    }
}
