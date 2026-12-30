package com.zenkit.phone.data

import android.content.Context
import com.zenkit.phone.domain.dialer.QuickDial

/** 快速拨号键位（1–9）绑定的本地存储抽象，便于 JVM 单测替换。 */
interface SpeedDialStore {
    fun load(): Map<Char, String>
    fun put(slot: Char, number: String?)
}

/** 内存实现：单测与默认兜底使用。 */
class InMemorySpeedDialStore(initial: Map<Char, String> = emptyMap()) : SpeedDialStore {
    private val slots = initial.toMutableMap()

    override fun load(): Map<Char, String> = slots.toMap()

    override fun put(slot: Char, number: String?) {
        if (number == null) slots.remove(slot) else slots[slot] = number
    }
}

/** SharedPreferences 持久化：每个键位一个字符串，空 / 非法值视为未绑定。 */
class SharedPreferencesSpeedDialStore(context: Context) : SpeedDialStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): Map<Char, String> = buildMap {
        for (slot in QuickDial.SLOTS) {
            val raw = prefs.getString(keyFor(slot), null) ?: continue
            val normalized = QuickDial.normalize(raw) ?: continue
            put(slot, normalized)
        }
    }

    override fun put(slot: Char, number: String?) {
        if (!QuickDial.isSlot(slot)) return
        val editor = prefs.edit()
        val normalized = number?.let { QuickDial.normalize(it) }
        if (normalized == null) {
            editor.remove(keyFor(slot))
        } else {
            editor.putString(keyFor(slot), normalized)
        }
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "phone_speed_dial"
        private fun keyFor(slot: Char): String = "slot_$slot"
    }
}
