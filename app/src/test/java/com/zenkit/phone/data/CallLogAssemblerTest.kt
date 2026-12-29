package com.zenkit.phone.data

import com.zenkit.phone.domain.model.CallType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CallLogAssemblerTest {

    @Test
    fun typeOfMapsSystemCallTypes() {
        assertEquals(CallType.INCOMING, CallLogAssembler.typeOf(1))
        assertEquals(CallType.OUTGOING, CallLogAssembler.typeOf(2))
        assertEquals(CallType.MISSED, CallLogAssembler.typeOf(3))
        assertEquals(CallType.VOICEMAIL, CallLogAssembler.typeOf(4))
        assertEquals(CallType.REJECTED, CallLogAssembler.typeOf(5))
        assertEquals(CallType.BLOCKED, CallLogAssembler.typeOf(6))
        assertEquals(CallType.ANSWERED_EXTERNALLY, CallLogAssembler.typeOf(7))
        assertEquals(CallType.UNKNOWN, CallLogAssembler.typeOf(0))
        assertEquals(CallType.UNKNOWN, CallLogAssembler.typeOf(8))
        assertEquals(CallType.UNKNOWN, CallLogAssembler.typeOf(-1))
    }

    @Test
    fun assembleTrimsFieldsClampsDurationAndSortsByDateDesc() {
        val rows = listOf(
            RawCallLogRow(1, " 13800138000 ", " 张三 ", 1, dateMillis = 1_000, durationSeconds = 30),
            RawCallLogRow(2, null, "   ", 3, dateMillis = 3_000, durationSeconds = -8),
            RawCallLogRow(3, "010-12345678", "李四", 2, dateMillis = 2_000, durationSeconds = 0),
        )
        val entries = CallLogAssembler.assemble(rows)
        assertEquals(listOf(2L, 3L, 1L), entries.map { it.id })

        val missed = entries[0]
        assertEquals("", missed.number)
        assertNull(missed.cachedName)
        assertEquals(CallType.MISSED, missed.type)
        assertEquals(0, missed.durationSeconds)

        val outgoing = entries[1]
        assertEquals("010-12345678", outgoing.number)
        assertEquals("李四", outgoing.cachedName)
        assertEquals(CallType.OUTGOING, outgoing.type)

        val incoming = entries[2]
        assertEquals("13800138000", incoming.number)
        assertEquals("张三", incoming.cachedName)
        assertEquals(30, incoming.durationSeconds)
    }

    @Test
    fun assembleEmptyReturnsEmpty() {
        assertTrue(CallLogAssembler.assemble(emptyList()).isEmpty())
    }

    @Test
    fun assembleKeepsInputOrderForEqualTimestamps() {
        val rows = listOf(
            RawCallLogRow(1, "10086", null, 1, 5_000, 0),
            RawCallLogRow(2, "10010", null, 2, 5_000, 0),
            RawCallLogRow(3, "10000", null, 3, 5_000, 0),
        )
        assertEquals(listOf(1L, 2L, 3L), CallLogAssembler.assemble(rows).map { it.id })
    }
}
