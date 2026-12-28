package com.zenkit.phone.domain.dialer

import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.index.Pinyin
import com.zenkit.phone.domain.model.PhoneContact

/**
 * 拨号盘输入联想：同时支持号码片段与拼音首字母 T9 映射。
 *
 * 例：输入 `138` 命中号码含 138 的联系人；输入 `97` 命中「张三」（ZS → 9/7）。
 */
object DialMatcher {

    private val T9: Map<Char, String> = mapOf(
        '2' to "ABC",
        '3' to "DEF",
        '4' to "GHI",
        '5' to "JKL",
        '6' to "MNO",
        '7' to "PQRS",
        '8' to "TUV",
        '9' to "WXYZ",
    )

    private val CHAR_TO_DIGIT: Map<Char, Char> = buildMap {
        for ((digit, letters) in T9) {
            for (letter in letters) put(letter, digit)
        }
    }

    fun match(contacts: List<PhoneContact>, input: String, limit: Int = 8): List<PhoneContact> {
        val trimmed = input.trim()
        if (trimmed.isEmpty() || limit <= 0) return emptyList()
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return emptyList()

        val pureDigits = trimmed.all { it in '0'..'9' }
        val t9Eligible = pureDigits && digits.all { it in T9.keys }

        val prefixMatches = ArrayList<PhoneContact>()
        val containsMatches = ArrayList<PhoneContact>()
        val t9Matches = ArrayList<PhoneContact>()
        val seen = HashSet<Long>()

        for (contact in contacts) {
            val numberKey = PhoneNumber.canonicalKey(contact.number)
            val rawDigits = PhoneNumber.digits(contact.number)
            val inputKey = PhoneNumber.canonicalKey(digits)
            if (inputKey.isEmpty()) continue
            if (numberKey.startsWith(inputKey) || rawDigits.startsWith(digits)) {
                if (seen.add(contact.id)) prefixMatches.add(contact)
            } else if (numberKey.contains(inputKey) || rawDigits.contains(digits)) {
                if (seen.add(contact.id)) containsMatches.add(contact)
            }
        }

        if (t9Eligible) {
            for (contact in contacts) {
                val key = t9Key(contact.name)
                if (key.isNotEmpty() && key.startsWith(digits)) {
                    if (seen.add(contact.id)) t9Matches.add(contact)
                }
            }
        }

        return (prefixMatches + containsMatches + t9Matches).take(limit)
    }

    /** 姓名拼音首字母对应的 T9 数字序列（如「张三」→ `97`）；无法映射的字符跳过。 */
    fun t9Key(name: String): String {
        val initials = Pinyin.initials(name)
        if (initials.isEmpty()) return ""
        return buildString {
            for (ch in initials) {
                CHAR_TO_DIGIT[ch]?.let { append(it) }
            }
        }
    }
}
