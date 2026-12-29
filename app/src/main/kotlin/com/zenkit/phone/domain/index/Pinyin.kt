package com.zenkit.phone.domain.index

/**
 * 零依赖拼音首字母工具：按 GB2312 一级汉字按拼音排序的特性，
 * 通过 GBK 编码与 23 个拼音边界字比较得到首字母。
 *
 * 局限（已在 README 说明）：多音字取 GB2312 排序时的读音；GB2312 二级字库（生僻字）
 * 无法判定首字母，归入 `#`。
 */
object Pinyin {

    private const val BOUNDARIES = "啊芭擦搭蛾发噶哈击喀垃妈拿哦啪期然撒塌挖昔压匝"
    private const val LETTERS = "ABCDEFGHJKLMNOPQRSTWXYZ"
    private const val GB2312_LEVEL1_END = 0xD7F9

    private val boundaryCodes: IntArray by lazy { BOUNDARIES.map { gbkCode(it) }.toIntArray() }

    fun isCjk(ch: Char): Boolean = ch in '\u4E00'..'\u9FFF'

    fun initialOf(ch: Char): Char {
        if (ch in 'A'..'Z') return ch
        if (ch in 'a'..'z') return ch.uppercaseChar()
        if (!isCjk(ch)) return '#'
        val code = gbkCode(ch)
        if (code <= 0) return '#'
        if (code < boundaryCodes[0] || code > GB2312_LEVEL1_END) return '#'
        var index = 0
        for (i in boundaryCodes.indices) {
            if (code >= boundaryCodes[i]) index = i else break
        }
        return LETTERS[index]
    }

    /** 提取用于搜索比对的拼音首字母序列（忽略空白与标点数字）。 */
    fun initials(text: String): String = buildString {
        for (ch in text) {
            if (ch.isWhitespace()) continue
            if (isCjk(ch)) {
                val c = initialOf(ch)
                if (c != '#') append(c)
            } else if (ch in 'A'..'Z' || ch in 'a'..'z') {
                append(ch.uppercaseChar())
            }
        }
    }

    /** 单字全拼（无声调）；非 GB2312 一级汉字或无法判定时返回 null。 */
    fun syllableOf(ch: Char): String? {
        if (!isCjk(ch)) return null
        val code = gbkCode(ch)
        val codes = PinyinSyllables.CODES
        if (code < codes[0] || code > GB2312_LEVEL1_END) return null
        var low = 0
        var high = codes.size - 1
        var found = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (codes[mid] <= code) {
                found = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return if (found < 0) null else PinyinSyllables.SYLLABLES[found]
    }

    /** 全拼序列（小写，如「张三」→ `zhangsan`）；无法判定的汉字跳过。 */
    fun fullPinyin(text: String): String = buildString {
        for (ch in text) {
            if (ch.isWhitespace()) continue
            if (isCjk(ch)) {
                syllableOf(ch)?.let { append(it) }
            } else if (ch in 'A'..'Z' || ch in 'a'..'z') {
                append(ch.lowercaseChar())
            }
        }
    }

    private fun gbkCode(ch: Char): Int = try {
        val bytes = ch.toString().toByteArray(charset("GBK"))
        if (bytes.size == 2) {
            ((bytes[0].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
        } else {
            -1
        }
    } catch (_: Exception) {
        -1
    }
}
