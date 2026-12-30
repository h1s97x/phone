package com.zenkit.phone.domain.index

/**
 * 零依赖拼音首字母工具：按 GB2312 一级汉字按拼音排序的特性，
 * 通过 GBK 编码与 23 个拼音边界字比较得到首字母。
 *
 * 常见姓氏多音字（如「曾」「单」「解」「仇」「区」「查」「乐」及复姓「尉迟」「长孙」等）
 * 仅在姓名开头按姓氏读音覆盖首字母与全拼；其余位置仍取 GB2312 默认读音。
 * 通过 [PinyinExtras] 将常见繁体字映射到简体字，并补充常见生僻姓名字的全拼。
 * 局限（已在 README 说明）：未收录的普通多音字取常用读音；未收录的 GB2312 二级字库
 * 生僻字与繁体字无法判定首字母，归入 `#`。
 */
object Pinyin {

    private const val BOUNDARIES = "啊芭擦搭蛾发噶哈击喀垃妈拿哦啪期然撒塌挖昔压匝"
    private const val LETTERS = "ABCDEFGHJKLMNOPQRSTWXYZ"
    private const val GB2312_LEVEL1_END = 0xD7F9

    private val boundaryCodes: IntArray by lazy { BOUNDARIES.map { gbkCode(it) }.toIntArray() }

    private data class SurnameReading(val start: Int, val readings: List<String>)

    /** 常见单姓多音字（仅在姓名首字生效）。 */
    private val SURNAME_SYLLABLES: Map<Char, String> = mapOf(
        '曾' to "zeng",
        '单' to "shan",
        '解' to "xie",
        '仇' to "qiu",
        '区' to "ou",
        '查' to "zha",
        '朴' to "piao",
        '乐' to "yue",
        '覃' to "qin",
        '盖' to "ge",
        '缪' to "miao",
        '召' to "shao",
        '折' to "she",
        '祭' to "zhai",
        '种' to "chong",
        '繁' to "po",
        '秘' to "bi",
        '句' to "gou",
        '员' to "yun",
    )

    /** 常见复姓多音字（仅匹配姓名开头）。 */
    private val COMPOUND_SURNAMES: Map<String, List<String>> = mapOf(
        "尉迟" to listOf("yu", "chi"),
        "长孙" to listOf("zhang", "sun"),
        "万俟" to listOf("mo", "qi"),
        "单于" to listOf("chan", "yu"),
        "澹台" to listOf("tan", "tai"),
        "令狐" to listOf("ling", "hu"),
        "慕容" to listOf("mu", "rong"),
        "皇甫" to listOf("huang", "fu"),
        "公孙" to listOf("gong", "sun"),
        "轩辕" to listOf("xuan", "yuan"),
        "宇文" to listOf("yu", "wen"),
        "钟离" to listOf("zhong", "li"),
        "鲜于" to listOf("xian", "yu"),
        "闾丘" to listOf("lv", "qiu"),
        "濮阳" to listOf("pu", "yang"),
        "淳于" to listOf("chun", "yu"),
        "太叔" to listOf("tai", "shu"),
        "申屠" to listOf("shen", "tu"),
        "仲孙" to listOf("zhong", "sun"),
        "公冶" to listOf("gong", "ye"),
        "宗政" to listOf("zong", "zheng"),
        "拓跋" to listOf("tuo", "ba"),
        "夹谷" to listOf("jia", "gu"),
        "段干" to listOf("duan", "gan"),
        "百里" to listOf("bai", "li"),
        "东郭" to listOf("dong", "guo"),
        "南门" to listOf("nan", "men"),
        "呼延" to listOf("hu", "yan"),
        "羊舌" to listOf("yang", "she"),
        "微生" to listOf("wei", "sheng"),
        "梁丘" to listOf("liang", "qiu"),
        "左丘" to listOf("zuo", "qiu"),
        "西门" to listOf("xi", "men"),
        "第五" to listOf("di", "wu"),
        "南荣" to listOf("nan", "rong"),
        "东里" to listOf("dong", "li"),
        "东宫" to listOf("dong", "gong"),
        "即墨" to listOf("ji", "mo"),
        "达奚" to listOf("da", "xi"),
        "褚师" to listOf("chu", "shi"),
        "壤驷" to listOf("rang", "si"),
        "漆雕" to listOf("qi", "diao"),
        "乐正" to listOf("yue", "zheng"),
        "宰父" to listOf("zai", "fu"),
        "谷梁" to listOf("gu", "liang"),
        "公良" to listOf("gong", "liang"),
        "公西" to listOf("gong", "xi"),
        "颛孙" to listOf("zhuan", "sun"),
        "巫马" to listOf("wu", "ma"),
        "司寇" to listOf("si", "kou"),
        "亓官" to listOf("qi", "guan"),
        "司徒" to listOf("si", "tu"),
        "司空" to listOf("si", "kong"),
        "公仪" to listOf("gong", "yi"),
        "公乘" to listOf("gong", "cheng"),
        "公皙" to listOf("gong", "xi"),
        "仲长" to listOf("zhong", "chang"),
    )

    private fun surnameReadingOf(text: String): SurnameReading? {
        val start = text.indexOfFirst { !it.isWhitespace() }
        if (start < 0) return null
        val first = simplify(text[start])
        if (start + 1 < text.length) {
            val pair = "$first${simplify(text[start + 1])}"
            COMPOUND_SURNAMES[pair]?.let { return SurnameReading(start, it) }
        }
        val single = SURNAME_SYLLABLES[first] ?: return null
        return SurnameReading(start, listOf(single))
    }

    private fun simplify(ch: Char): Char = PinyinExtras.TRADITIONAL_TO_SIMPLIFIED[ch] ?: ch

    /** 姓名首字符的拼音首字母（支持常见姓氏多音字）；非汉字 / 无法判定返回 `#`。 */
    fun surnameInitialOf(name: String): Char {
        val start = name.indexOfFirst { !it.isWhitespace() }
        if (start < 0) return '#'
        val first = name[start]
        if (!isCjk(first)) return '#'
        val reading = surnameReadingOf(name)?.readings?.firstOrNull()
        val initial = reading?.firstOrNull()?.uppercaseChar() ?: initialOf(first)
        return if (initial in 'A'..'Z') initial else '#'
    }

    fun isCjk(ch: Char): Boolean = ch in '\u4E00'..'\u9FFF'

    fun initialOf(ch: Char): Char {
        if (ch in 'A'..'Z') return ch
        if (ch in 'a'..'z') return ch.uppercaseChar()
        if (!isCjk(ch)) return '#'
        val simplified = simplify(ch)
        PinyinExtras.EXTRA_SYLLABLES[simplified]?.let { return it.first().uppercaseChar() }
        val code = gbkCode(simplified)
        if (code <= 0) return '#'
        if (code < boundaryCodes[0] || code > GB2312_LEVEL1_END) return '#'
        var index = 0
        for (i in boundaryCodes.indices) {
            if (code >= boundaryCodes[i]) index = i else break
        }
        return LETTERS[index]
    }

    /** 提取用于搜索比对的拼音首字母序列（忽略空白与标点数字，姓名开头应用姓氏读音）。 */
    fun initials(text: String): String = buildString {
        val surname = surnameReadingOf(text)
        for ((index, ch) in text.withIndex()) {
            if (ch.isWhitespace()) continue
            if (isCjk(ch)) {
                val override = if (
                    surname != null && index in surname.start until surname.start + surname.readings.size
                ) {
                    surname.readings[index - surname.start]
                } else {
                    null
                }
                val c = override?.firstOrNull()?.uppercaseChar() ?: initialOf(ch)
                if (c != '#') append(c)
            } else if (ch in 'A'..'Z' || ch in 'a'..'z') {
                append(ch.uppercaseChar())
            }
        }
    }

    /** 单字全拼（无声调）；支持扩展字表与繁体映射，仍无法判定时返回 null。 */
    fun syllableOf(ch: Char): String? {
        if (!isCjk(ch)) return null
        val simplified = simplify(ch)
        PinyinExtras.EXTRA_SYLLABLES[simplified]?.let { return it }
        val code = gbkCode(simplified)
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

    /** 全拼序列（小写，如「张三」→ `zhangsan`）；姓名开头应用姓氏读音，无法判定的汉字跳过。 */
    fun fullPinyin(text: String): String = buildString {
        val surname = surnameReadingOf(text)
        for ((index, ch) in text.withIndex()) {
            if (ch.isWhitespace()) continue
            if (isCjk(ch)) {
                val override = if (
                    surname != null && index in surname.start until surname.start + surname.readings.size
                ) {
                    surname.readings[index - surname.start]
                } else {
                    null
                }
                val syllable = override ?: syllableOf(ch)
                if (syllable != null) append(syllable)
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
