package com.example.subsscription

import com.example.subsscription.domain.AuthValidation
import com.example.subsscription.domain.AuthValidation.Issue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {

    @Test fun validEmails() {
        listOf("a@b.co", "student.name@kkumail.com", "x+tag@mail.kku.ac.th", "  spaced@ex.com  ").forEach {
            assertTrue(it, AuthValidation.isValidEmail(it))
        }
    }

    @Test fun invalidEmails() {
        listOf("", "plain", "a@b", "a@.com", "a b@c.com", "a@b.c", "a@@b.com", "a..b@c.com", "ก@ข.com").forEach {
            assertFalse(it, AuthValidation.isValidEmail(it))
        }
    }

    @Test fun signUpChecksInFieldOrder() {
        assertEquals(Issue.INVALID_EMAIL, AuthValidation.checkSignUp("bad", "short", "x"))
        assertEquals(Issue.SHORT_PASSWORD, AuthValidation.checkSignUp("a@b.co", "1234567", "1234567"))
        assertEquals(Issue.MISMATCH, AuthValidation.checkSignUp("a@b.co", "12345678", "12345679"))
        assertNull(AuthValidation.checkSignUp("a@b.co", "12345678", "12345678"))
    }

    @Test fun signInOnlyChecksEmail() {
        assertNull(AuthValidation.checkSignIn("a@b.co"))
        assertEquals(Issue.INVALID_EMAIL, AuthValidation.checkSignIn("a@b"))
    }
}
