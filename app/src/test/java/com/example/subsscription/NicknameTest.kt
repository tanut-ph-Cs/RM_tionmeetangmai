package com.example.subsscription

import com.example.subsscription.domain.Nickname
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NicknameTest {
    @Test fun clean_trimsAndLimits() {
        assertEquals("ต้น กล้า", Nickname.clean("  ต้น   กล้า "))
        assertEquals("", Nickname.clean("   "))
        assertEquals(Nickname.MAX, Nickname.clean("a".repeat(50)).length)
    }

    @Test fun initial_skipsLeadingThaiVowel_andKeepsEmojiWhole() {
        assertEquals("อ", Nickname.initial("เอ"))
        assertEquals("T", Nickname.initial("tanut"))
        assertEquals("😺", Nickname.initial("😺แมว"))
        assertNull(Nickname.initial(" "))
    }
}
