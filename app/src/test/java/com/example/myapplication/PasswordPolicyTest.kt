package com.example.myapplication

import com.example.myapplication.auth.PasswordPolicy
import com.example.myapplication.auth.PasswordStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordPolicyTest {

    @Test
    fun `rejects passwords under 8 chars or missing required character classes`() {
        val tooShort = PasswordPolicy.validate("Ab1!xyz")
        assertFalse(tooShort.isAccepted)
        assertFalse(tooShort.hasMinLength)
        assertEquals(PasswordStrength.WEAK, tooShort.strength)

        val noSpecial = PasswordPolicy.validate("Abcdef12")
        assertFalse(noSpecial.isAccepted)
        assertFalse(noSpecial.hasSpecialChar)
        assertEquals(PasswordStrength.MEDIUM, noSpecial.strength)

        val noDigit = PasswordPolicy.validate("Abcdef!@")
        assertFalse(noDigit.isAccepted)
        assertFalse(noDigit.hasDigit)
        assertEquals(PasswordStrength.MEDIUM, noDigit.strength)

        val noUpper = PasswordPolicy.validate("abcdef1!")
        assertFalse(noUpper.isAccepted)
        assertFalse(noUpper.hasUppercase)

        val noLower = PasswordPolicy.validate("ABCDEF1!")
        assertFalse(noLower.isAccepted)
        assertFalse(noLower.hasLowercase)
    }

    @Test
    fun `accepts strong password satisfying all policy criteria`() {
        val strong = PasswordPolicy.validate("Hifzi@2026!")
        assertTrue(strong.isAccepted)
        assertEquals(PasswordStrength.STRONG, strong.strength)
        assertEquals(5, strong.satisfiedCount)
        assertEquals("", strong.failureSummary)
    }
}

