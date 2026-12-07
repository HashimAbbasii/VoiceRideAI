package com.voiceride.ai

import org.junit.Assert.assertEquals
import org.junit.Test

class RedactorTest {

    @Test
    fun masksPakistaniPhoneNumbers() {
        assertEquals("Call <number>", Redactor.clean("Call 0300 1234567"))
        assertEquals("<number>", Redactor.clean("+92 300-1234567"))
        assertEquals("<number>", Redactor.clean("03001234567"))
    }

    @Test
    fun keepsFareDistanceAndTime() {
        val text = "Rs 1,200 · 3.5 km · 12 min · House 25, Street 4"
        assertEquals(text, Redactor.clean(text))
    }

    @Test
    fun masksEmail() {
        assertEquals("<email>", Redactor.clean("someone@example.com"))
    }

    @Test
    fun hidesFieldsNamedAsPersonalDetails() {
        assertEquals("<hidden>", Redactor.clean("Ali", "passenger_name"))
        assertEquals("<hidden>", Redactor.clean("Ali", "clientName"))
        assertEquals("Blue Area", Redactor.clean("Blue Area", "street_name"))
    }

    @Test
    fun emptyInputGivesEmptyText() {
        assertEquals("", Redactor.clean(null))
        assertEquals("", Redactor.clean("  "))
    }
}
