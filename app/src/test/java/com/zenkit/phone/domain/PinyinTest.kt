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
    fun rareCharactersOutsideLevelOneFallBackToHash() {
        // 「鑫」在 GB2312 二级字库，无法按一级字库边界判定首字母。
        assertEquals('#', Pinyin.initialOf('鑫'))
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
    fun initialsSkipsUnmappableRareCharacters() {
        assertEquals("Z", Pinyin.initials("张鑫"))
    }
}
