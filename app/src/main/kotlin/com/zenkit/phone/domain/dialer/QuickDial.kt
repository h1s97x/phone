package com.zenkit.phone.domain.dialer

import com.zenkit.phone.domain.format.PhoneNumber

/**
 * 拨号盘快速拨号纯规则：键位 1–9，其中 1 作为语音信箱快捷位。
 * 保存的号码只接受可选 `+`、数字及空格 / 括号 / 横线（不超过输入上限），
 * 不接受 USSD、字母、空内容或未知号码 `-1`。
 */
object QuickDial {
    val SLOTS: List<Char> = ('1'..'9').toList()

    private val NUMBER = Regex("""^\+?[0-9 ()\-]+$""")

    fun isSlot(slot: Char): Boolean = slot in '1'..'9'

    fun title(slot: Char): String = if (slot == '1') "语音信箱" else "快速拨号 $slot"

    /** 归一化并校验可绑定的号码；不合法时返回 null。 */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || PhoneNumber.isUnknownNumber(trimmed)) return null
        if (!NUMBER.matches(trimmed)) return null
        val normalized = PhoneNumber.normalize(trimmed)
        if (normalized.isEmpty() || normalized.length > DialerInput.MAX_LENGTH) return null
        if (!PhoneNumber.canDial(normalized)) return null
        return normalized
    }
}
