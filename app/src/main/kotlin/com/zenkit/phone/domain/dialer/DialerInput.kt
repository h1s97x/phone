package com.zenkit.phone.domain.dialer

import com.zenkit.phone.domain.format.PhoneNumber

/** 拨号键盘的一个按键：数字与下方小字（字母或 `+`）。 */
data class DialKey(
    val digit: Char,
    val letters: String,
)

/** 3×4 拨号键盘布局（与国内系统电话一致：2–9 带字母，0 长按输入 +）。 */
object DialKeypad {
    val ROWS: List<List<DialKey>> = listOf(
        listOf(DialKey('1', ""), DialKey('2', "ABC"), DialKey('3', "DEF")),
        listOf(DialKey('4', "GHI"), DialKey('5', "JKL"), DialKey('6', "MNO")),
        listOf(DialKey('7', "PQRS"), DialKey('8', "TUV"), DialKey('9', "WXYZ")),
        listOf(DialKey('*', ""), DialKey('0', "+"), DialKey('#', "")),
    )
}

/** 拨号输入字符串的纯规则操作。 */
object DialerInput {
    const val MAX_LENGTH = 20

    /** 追加一个按键字符；只接受数字、`*`、`#`，超过最大长度忽略。 */
    fun append(raw: String, digit: Char): String {
        if (!isDialKey(digit)) return raw
        if (raw.length >= MAX_LENGTH) return raw
        return raw + digit
    }

    /** 长按 0：输入为空时插入国际号码前缀 `+`，否则按普通 0 处理。 */
    fun longPressZero(raw: String): String = if (raw.isEmpty()) "+" else append(raw, '0')

    fun backspace(raw: String): String = raw.dropLast(1)

    fun clear(): String = ""

    fun isDialKey(ch: Char): Boolean = ch in '0'..'9' || ch == '*' || ch == '#'

    /** 输入的号码是否可以作为拨号目标（至少含一个数字或 USSD 星号开头）。 */
    fun canDial(raw: String): Boolean = PhoneNumber.canDial(raw)

    /** 仅允许可选前导 +、数字、空格、括号与横线，避免把夹杂文字的内容误当成号码。 */
    private val PASTED_NUMBER = Regex("""^\+?[0-9 ()\-]+$""")

    /**
     * 从剪贴板文本中提取可粘贴到拨号盘的号码：
     * 只接受仅含可选前导 +、数字及常见分隔符的常规号码（5–15 位，去除分隔符后不超过 [MAX_LENGTH]）。
     * 不合法或为空时返回 null，由调用方提示且不修改当前输入。
     */
    fun pastedNumber(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !PASTED_NUMBER.matches(trimmed)) return null
        val normalized = PhoneNumber.normalize(trimmed)
        if (normalized.isEmpty() || normalized.length > MAX_LENGTH) return null
        if (!PhoneNumber.isStandardLength(normalized)) return null
        return normalized.takeIf { canDial(it) }
    }
}
