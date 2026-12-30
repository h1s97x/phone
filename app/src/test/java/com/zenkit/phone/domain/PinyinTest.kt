package com.zenkit.phone.domain

import com.zenkit.phone.domain.index.Pinyin
import kotlin.test.Test
import kotlin.test.assertEquals

class PinyinTest {

    @Test
    fun initialOfCommonChineseCharacters() {
        assertEquals('Z', Pinyin.initialOf('张'))
        assertEquals('S', Pinyin.initialOf('三'))
        assertEquals('L', Pinyin.initialOf('李'))
        assertEquals('S', Pinyin.initialOf('四'))
        assertEquals('W', Pinyin.initialOf('王'))
        assertEquals('W', Pinyin.initialOf('五'))
        assertEquals('A', Pinyin.initialOf('啊'))
        assertEquals('Z', Pinyin.initialOf('匝'))
    }

    @Test
    fun initialOfLettersAndSymbols() {
        assertEquals('A', Pinyin.initialOf('A'))
        assertEquals('Z', Pinyin.initialOf('z'))
        assertEquals('#', Pinyin.initialOf('1'))
        assertEquals('#', Pinyin.initialOf(' '))
        assertEquals('#', Pinyin.initialOf('-'))
        assertEquals('#', Pinyin.initialOf('Ω'))
    }

    @Test
    fun rareCharactersUseExtraTableAndUnknownStillFallBackToHash() {
        // 「鑫」「祎」不在 GB2312 一级字库或读音不适用，由扩展字表覆盖。
        assertEquals('X', Pinyin.initialOf('鑫'))
        assertEquals("xin", Pinyin.syllableOf('鑫'))
        assertEquals('Y', Pinyin.initialOf('祎'))
        assertEquals("yi", Pinyin.syllableOf('祎'))
        // 「丂」仍未收录，保持回落。
        assertEquals('#', Pinyin.initialOf('丂'))
        assertEquals(null, Pinyin.syllableOf('丂'))
    }

    @Test
    fun initialsExtractsChineseAndLatinLetters() {
        assertEquals("ZS", Pinyin.initials("张三"))
        assertEquals("LS", Pinyin.initials("李四"))
        assertEquals("WW", Pinyin.initials("王五"))
        assertEquals("ALICE", Pinyin.initials("Alice"))
        assertEquals("ZS", Pinyin.initials("张 三 138"))
        assertEquals("", Pinyin.initials(""))
        assertEquals("", Pinyin.initials("13800138000"))
        assertEquals("", Pinyin.initials("   "))
    }

    @Test
    fun initialsHandlesRareCharactersAndSkipsUnmappableOnes() {
        assertEquals("ZX", Pinyin.initials("张鑫"))
        assertEquals("Z", Pinyin.initials("张丂"))
    }

    @Test
    fun syllableOfLevelOneCharacters() {
        assertEquals("zhang", Pinyin.syllableOf('张'))
        assertEquals("san", Pinyin.syllableOf('三'))
        assertEquals("li", Pinyin.syllableOf('李'))
        assertEquals("si", Pinyin.syllableOf('四'))
        assertEquals("wang", Pinyin.syllableOf('王'))
        assertEquals("wu", Pinyin.syllableOf('五'))
        assertEquals("a", Pinyin.syllableOf('啊'))
        assertEquals("za", Pinyin.syllableOf('匝'))
        assertEquals("xin", Pinyin.syllableOf('鑫'))
        assertEquals(null, Pinyin.syllableOf('丂'))
        assertEquals(null, Pinyin.syllableOf('1'))
    }

    @Test
    fun fullPinyinExtractsLowercaseSyllablesAndLetters() {
        assertEquals("zhangsan", Pinyin.fullPinyin("张三"))
        assertEquals("lisi", Pinyin.fullPinyin("李四"))
        assertEquals("zhangsan", Pinyin.fullPinyin("张 三 138"))
        assertEquals("alice", Pinyin.fullPinyin("Alice"))
        assertEquals("zhangxin", Pinyin.fullPinyin("张鑫"))
        assertEquals("zhang", Pinyin.fullPinyin("张丂"))
        assertEquals("", Pinyin.fullPinyin("13800138000"))
        assertEquals("", Pinyin.fullPinyin("   "))
    }

    @Test
    fun initialsAndFullPinyinSkipPunctuationAndDigits() {
        assertEquals("ZS", Pinyin.initials("张-三 3"))
        assertEquals("ZSA", Pinyin.initials("张 三 A!"))
        assertEquals("zhangsana", Pinyin.fullPinyin("张-三 A1"))
    }

    @Test
    fun surnamePolyphonesUseSurnameReadingsAtNameStart() {
        assertEquals("ZM", Pinyin.initials("曾明"))
        assertEquals("zengming", Pinyin.fullPinyin("曾明"))
        assertEquals("SY", Pinyin.initials("单英"))
        assertEquals("shanying", Pinyin.fullPinyin("单英"))
        assertEquals("XJ", Pinyin.initials("解军"))
        assertEquals("xiejun", Pinyin.fullPinyin("解军"))
        assertEquals("QH", Pinyin.initials("仇华"))
        assertEquals("qiuhua", Pinyin.fullPinyin("仇华"))
        assertEquals("OM", Pinyin.initials("区明"))
        assertEquals("ouming", Pinyin.fullPinyin("区明"))
        assertEquals("ZM", Pinyin.initials("查明"))
        assertEquals("zhaming", Pinyin.fullPinyin("查明"))
        assertEquals("YY", Pinyin.initials("乐英"))
        assertEquals("yueying", Pinyin.fullPinyin("乐英"))
        assertEquals("PY", Pinyin.initials("朴英"))
        assertEquals("piaoying", Pinyin.fullPinyin("朴英"))
        assertEquals("QM", Pinyin.initials("覃明"))
        assertEquals("qinming", Pinyin.fullPinyin("覃明"))
        assertEquals("GJ", Pinyin.initials("盖军"))
        assertEquals("gejun", Pinyin.fullPinyin("盖军"))
        assertEquals("CM", Pinyin.initials("种明"))
        assertEquals("chongming", Pinyin.fullPinyin("种明"))
        assertEquals("GM", Pinyin.initials("句明"))
        assertEquals("gouming", Pinyin.fullPinyin("句明"))
    }

    @Test
    fun compoundSurnamesUseCompoundReadingsAtNameStart() {
        assertEquals("YCM", Pinyin.initials("尉迟明"))
        assertEquals("yuchiming", Pinyin.fullPinyin("尉迟明"))
        assertEquals("ZSM", Pinyin.initials("长孙明"))
        assertEquals("zhangsunming", Pinyin.fullPinyin("长孙明"))
        assertEquals("MQM", Pinyin.initials("万俟明"))
        assertEquals("moqiming", Pinyin.fullPinyin("万俟明"))
        assertEquals("CYM", Pinyin.initials("单于明"))
        assertEquals("chanyuming", Pinyin.fullPinyin("单于明"))
        assertEquals("LHM", Pinyin.initials("令狐明"))
        assertEquals("linghuming", Pinyin.fullPinyin("令狐明"))
    }

    @Test
    fun surnameOverridesOnlyApplyAtNameStart() {
        assertEquals("W" + Pinyin.initialOf('曾'), Pinyin.initials("王曾"))
        assertEquals("wang" + Pinyin.syllableOf('曾'), Pinyin.fullPinyin("王曾"))
        assertEquals('W', Pinyin.surnameInitialOf("王曾"))
    }

    @Test
    fun surnameInitialOfHandlesNamesAndInvalidInput() {
        assertEquals('Z', Pinyin.surnameInitialOf("张三"))
        assertEquals('Z', Pinyin.surnameInitialOf("曾明"))
        assertEquals('S', Pinyin.surnameInitialOf("单英"))
        assertEquals('Y', Pinyin.surnameInitialOf("尉迟明"))
        assertEquals('O', Pinyin.surnameInitialOf("区明"))
        assertEquals('#', Pinyin.surnameInitialOf("123"))
        assertEquals('#', Pinyin.surnameInitialOf("   "))
        assertEquals('#', Pinyin.surnameInitialOf(""))
    }

    @Test
    fun traditionalCharactersMapToSimplifiedPinyin() {
        assertEquals("ZS", Pinyin.initials("張三"))
        assertEquals("zhangsan", Pinyin.fullPinyin("張三"))
        assertEquals('L', Pinyin.initialOf('劉'))
        assertEquals("liu", Pinyin.syllableOf('劉'))
        assertEquals('X', Pinyin.initialOf('謝'))
        assertEquals('Y', Pinyin.initialOf('鈺'))
        assertEquals("yu", Pinyin.syllableOf('鈺'))
        assertEquals("YM", Pinyin.initials("鈺明"))
        assertEquals("yuming", Pinyin.fullPinyin("鈺明"))
        // 繁体姓氏 / 复姓先映射为简体，再套用姓氏多音字读音。
        assertEquals("QH", Pinyin.initials("仇華"))
        assertEquals("qiuhua", Pinyin.fullPinyin("仇華"))
        assertEquals("ZSM", Pinyin.initials("長孫明"))
        assertEquals("zhangsunming", Pinyin.fullPinyin("長孫明"))
        assertEquals("YCM", Pinyin.initials("尉遲明"))
        assertEquals("yuchiming", Pinyin.fullPinyin("尉遲明"))
        assertEquals('O', Pinyin.surnameInitialOf("區明"))
        assertEquals("ouming", Pinyin.fullPinyin("區明"))
    }

    @Test
    fun extraNameCharactersSupportInitialsAndFullPinyin() {
        assertEquals("XMY", Pinyin.initials("鑫淼焱"))
        assertEquals("xinmiaoyan", Pinyin.fullPinyin("鑫淼焱"))
        assertEquals("ZY", Pinyin.initials("喆玥"))
        assertEquals("zheyue", Pinyin.fullPinyin("喆玥"))
        assertEquals('Z', Pinyin.initialOf('喆'))
        assertEquals('Y', Pinyin.initialOf('玥'))
    }
}
