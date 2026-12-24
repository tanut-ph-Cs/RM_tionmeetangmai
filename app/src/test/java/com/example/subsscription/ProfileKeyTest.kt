package com.example.subsscription

import com.example.subsscription.domain.ProfileKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileKeyTest {
    @Test fun differentAccountsNeverShareStorage() {
        val a = ProfileKey.of("uidA", guest = false)!!
        val b = ProfileKey.of("uidB", guest = false)!!
        assertNotEquals(ProfileKey.databaseName(a), ProfileKey.databaseName(b))
        assertNotEquals(ProfileKey.settingName("onboarded", a), ProfileKey.settingName("onboarded", b))
        assertNotEquals(ProfileKey.databaseName(a), ProfileKey.databaseName(ProfileKey.GUEST))
    }

    @Test fun sameAccountGetsSameStorageAndAccountWinsOverGuest() {
        assertEquals(ProfileKey.of("uidA", false), ProfileKey.of("uidA", true))
    }

    @Test fun signedOutHasNoStorage() = assertNull(ProfileKey.of(null, false))

    @Test fun guestKeepsLegacyNames() {
        val g = ProfileKey.of(null, true)!!
        assertEquals("worth_score.db", ProfileKey.databaseName(g))
        assertEquals("onboarded", ProfileKey.settingName("onboarded", g))
    }

    @Test fun uidIsNotStoredInFileName() =
        assertFalse(ProfileKey.databaseName(ProfileKey.of("uidA", false)!!).contains("uidA"))
}
