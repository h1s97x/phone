package com.zenkit.phone.domain

import com.zenkit.phone.domain.contacts.ContactLinks
import kotlin.test.Test
import kotlin.test.assertEquals

class ContactLinksTest {

    @Test
    fun customUriUsesLookupKeyWithContactIdQuery() {
        assertEquals(
            "zenkitcontact://contact/0r123-abc?id=42",
            ContactLinks.customUri(42, "0r123-abc"),
        )
        assertEquals(
            "zenkitcontact://contact/0r123-abc?id=42",
            ContactLinks.customUri(42, "  0r123-abc  "),
        )
    }

    @Test
    fun customUriFallsBackToContactIdWithoutLookupKey() {
        assertEquals("zenkitcontact://contact/42", ContactLinks.customUri(42, null))
        assertEquals("zenkitcontact://contact/42", ContactLinks.customUri(42, ""))
        assertEquals("zenkitcontact://contact/42", ContactLinks.customUri(42, "   "))
    }

    @Test
    fun customUriEncodesLookupKeyPathSegment() {
        assertEquals(
            "zenkitcontact://contact/abc%20def%26x?id=7",
            ContactLinks.customUri(7, "abc def&x"),
        )
    }

    @Test
    fun customUriEncodesReservedCharactersAndUnicode() {
        assertEquals(
            "zenkitcontact://contact/a%2Fb%3Fc%3Dd%23e%25f?id=9",
            ContactLinks.customUri(9, "a/b?c=d#e%f"),
        )
        assertEquals(
            "zenkitcontact://contact/%E5%BC%A0%20%E4%B8%89?id=3",
            ContactLinks.customUri(3, "张 三"),
        )
    }
}
