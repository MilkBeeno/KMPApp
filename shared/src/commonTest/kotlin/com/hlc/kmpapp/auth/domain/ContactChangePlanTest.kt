package com.hlc.kmpapp.auth.domain

import com.hlc.kmpapp.testing.Verifies
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContactChangePlanTest {
    private val phone = Contact.Phone("65", "81234567")
    private val email = Contact.Email("a@b.com")

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC1")
    fun nothingBoundGoesStraightToTheNewContact() {
        for (target in ContactType.entries) {
            val plan = ContactChangePlan.create(target, phone = null, email = null)

            assertFalse(plan.needsIdentityCheck)
            assertFalse(plan.replacesExisting)
        }
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC2")
    fun oneBoundContactIsTheOnlyWayToVerify() {
        for (target in ContactType.entries) {
            val emailOnly = ContactChangePlan.create(target, phone = null, email = email)
            assertEquals(listOf<Contact>(email), emailOnly.identityOptions)
            assertEquals(target == ContactType.Email, emailOnly.replacesExisting)

            val phoneOnly = ContactChangePlan.create(target, phone = phone, email = null)
            assertEquals(listOf<Contact>(phone), phoneOnly.identityOptions)
            assertEquals(target == ContactType.Phone, phoneOnly.replacesExisting)
        }
    }

    @Test
    @Verifies("REQ-APP-ACCOUNT-VERIFY-IDENTITY/AC3")
    fun bothBoundDefaultsToTheKindBeingChangedAndOffersTheOther() {
        val changingPhone = ContactChangePlan.create(ContactType.Phone, phone, email)
        assertEquals(listOf(phone, email), changingPhone.identityOptions)

        val changingEmail = ContactChangePlan.create(ContactType.Email, phone, email)
        assertEquals(listOf(email, phone), changingEmail.identityOptions)

        assertTrue(changingPhone.replacesExisting && changingEmail.replacesExisting)
    }
}
