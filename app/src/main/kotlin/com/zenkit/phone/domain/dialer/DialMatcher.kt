package com.zenkit.phone.domain.dialer

import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.index.Pinyin
import com.zenkit.phone.domain.model.PhoneContact

/**
 * 拨号盘输入联想：同时支持号码片段与拼音首字母 T9 映射。
 *
 * 例：输入 `138` 命中号码含 138 的联系人；输入 `97` 命中「张三」（ZS → 9/7）。
 * 结果按相关度排序：号码前缀 → T9 前缀 → 号码包含 → T9 子串，同一联系人只出现一次。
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

        val inputKey = PhoneNumber.canonicalKey(trimmed)
        if (inputKey.isEmpty()) return emptyList()

        // 排序优先级：号码前缀 → T9 前缀 → 号码包含 → T9 子串。
        val numberPrefix = ArrayList<PhoneContact>()
        val t9Prefix = ArrayList<PhoneContact>()
        val numberContains = ArrayList<PhoneContact>()
        val t9Substring = ArrayList<PhoneContact>()

        for (contact in contacts) {
            var isPrefix = false
            var isContains = false
            for (number in contact.numbers.ifEmpty { listOf(contact.number) }) {
                val numberKey = PhoneNumber.canonicalKey(number)
                val rawDigits = PhoneNumber.digits(number)
                if (numberKey.startsWith(inputKey) || rawDigits.startsWith(digits)) {
                    isPrefix = true
                    break
                }
                if (numberKey.contains(inputKey) || rawDigits.contains(digits)) isContains = true
            }
            val t9 = if (t9Eligible) t9Key(contact.name) else ""
            val isT9Prefix = t9.isNotEmpty() && t9.startsWith(digits)
            val isT9Substring = !isT9Prefix && t9.isNotEmpty() && t9.contains(digits)
            when {
                isPrefix -> numberPrefix.add(contact)
                isT9Prefix -> t9Prefix.add(contact)
                isContains -> numberContains.add(contact)
                isT9Substring -> t9Substring.add(contact)
            }
        }

        return (numberPrefix + t9Prefix + numberContains + t9Substring).take(limit)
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
