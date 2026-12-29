package com.zenkit.phone.domain.format

/**
 * 电话号码的归一化、规范化与中文习惯格式化（纯字符串规则，不依赖系统 Locale 或 libphonenumber）。
 */
object PhoneNumber {

    /** 保留前导 `+` 和全部数字，去掉空格、横线、括号等分隔符。 */
    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }

    fun digits(raw: String): String = raw.filter { it.isDigit() }

    /** 系统通话记录用 `-1` 表示未知 / 私密号码，不能作为号码参与匹配、搜索或拨打。 */
    fun isUnknownNumber(raw: String): Boolean = raw.trim() == "-1"

    /** 用于去重、搜索、归属匹配的键：去掉中国区号 0086 / 86；带 `+` 的部分输入也去掉 86，便于边输入边匹配。 */
    fun canonicalKey(raw: String): String {
        val trimmed = raw.trim()
        if (isUnknownNumber(trimmed)) return ""
        var d = digits(trimmed)
        val plus = trimmed.startsWith("+")
        if (d.startsWith("0086") && d.length > 11) {
            d = d.drop(4)
        } else if (d.startsWith("86") && ((plus && d.length > 2) || d.length in 12..13)) {
            d = d.drop(2)
        }
        return d
    }

    /** 中国大陆 11 位手机号 3-4-4、带区号固话按区号分组；其余原样返回数字。 */
    fun format(raw: String): String {
        val norm = normalize(raw)
        if (norm.isEmpty()) return raw.trim()
        val intl = norm.startsWith("+")
        val d = if (intl) norm.substring(1) else norm
        val cnLocal = intl && d.startsWith("86") && d.length in 12..13
        val local = if (cnLocal) d.drop(2) else d
        return when {
            cnLocal -> "+86 ${formatLocal(local)}"
            intl -> "+$d"
            else -> formatLocal(local)
        }
    }

    private fun formatLocal(d: String): String {
        if (d.length == 11 && d.startsWith("1")) {
            return "${d.substring(0, 3)} ${d.substring(3, 7)} ${d.substring(7)}"
        }
        if (d.startsWith("0") && d.length in 10..12) {
            val areaLen = if (d.startsWith("010") || d.startsWith("02")) 3 else 4
            if (d.length > areaLen) {
                val area = d.substring(0, areaLen)
                val rest = d.substring(areaLen)
                val grouped = when (rest.length) {
                    8 -> "${rest.substring(0, 4)} ${rest.substring(4)}"
                    7 -> "${rest.substring(0, 3)} ${rest.substring(3)}"
                    else -> rest
                }
                return "$area $grouped"
            }
        }
        return d
    }

    /**
     * 拨号盘输入过程中的实时格式化：11 位手机号按 3-4-4 渐进分组，
     * `+86` 开头时保留区号前缀；含 `*` / `#` 的号码（如 USSD）原样展示。
     */
    fun formatDialInput(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.any { it == '*' || it == '#' }) return trimmed
        val plus = trimmed.startsWith("+")
        val d = trimmed.filter { it.isDigit() }
        if (plus && d.startsWith("86") && d.length > 2) {
            return "+86 ${groupProgressive(d.drop(2))}"
        }
        val grouped = groupProgressive(d)
        return if (plus) "+$grouped" else grouped
    }

    private fun groupProgressive(d: String): String {
        if (d.isEmpty()) return ""
        if (d.startsWith("1") && d.length <= 11) {
            val sb = StringBuilder()
            for ((i, ch) in d.withIndex()) {
                if (i == 3 || i == 7) sb.append(' ')
                sb.append(ch)
            }
            return sb.toString()
        }
        return d
    }

    /**
     * 生成用于拨号 Intent 的目标号码：普通号码去掉分隔符；
     * 含 `*` / `#` 的 USSD 号码只保留数字、`+`、`*`、`#`。
     */
    fun dialTarget(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || isUnknownNumber(trimmed)) return ""
        if (trimmed.any { it == '*' || it == '#' }) {
            return buildString {
                for (ch in trimmed) {
                    if (ch.isDigit() || ch == '+' || ch == '*' || ch == '#') append(ch)
                }
            }
        }
        return normalize(trimmed)
    }

    /** 至少含一个数字（或 USSD 星号开头）即可交给系统拨号。 */
    fun canDial(raw: String): Boolean {
        val target = dialTarget(raw)
        return target.any { it.isDigit() } || target.startsWith("*")
    }

    /** 规范化后 5–15 位数字视为常规可保存号码（仅用于展示层提示，不限制紧急号码拨打）。 */
    fun isStandardLength(raw: String): Boolean {
        val key = canonicalKey(raw)
        return key.length in 5..15
    }
}
