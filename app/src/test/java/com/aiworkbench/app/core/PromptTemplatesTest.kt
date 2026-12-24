package com.aiworkbench.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTemplatesTest {

    @Test
    fun builtInsContainTheFivePlannedTemplates() {
        val builtIns = PromptTemplates.builtIns(1000L)
        assertEquals(5, builtIns.size)
        assertEquals(
            listOf("핵심 요약", "자연스러운 번역", "업무 메일", "비교표 정리", "아이디어 확장"),
            builtIns.map { it.title },
        )
        assertTrue(builtIns.all { it.builtIn })
        assertTrue(builtIns.all { it.body.isNotBlank() })
        assertEquals(PromptTemplates.builtIns(1000L).map { it.id }, PromptTemplates.builtInOrder)
        assertEquals(0, PromptTemplates.builtInIndex("builtin-summary"))
        assertEquals(4, PromptTemplates.builtInIndex("builtin-ideas"))
        assertEquals(Int.MAX_VALUE, PromptTemplates.builtInIndex("custom-x"))
    }

    @Test
    fun validateRejectsBlankTitleOrBody() {
        assertNotNull(PromptTemplates.validate("", "본문"))
        assertNotNull(PromptTemplates.validate("제목", "   "))
        assertNull(PromptTemplates.validate("제목", "본문"))
    }

    @Test
    fun templateCodecRoundTripsBuiltInAndCustom() {
        val list = listOf(
            PromptTemplates.builtIns(1000L).first(),
            PromptTemplate("tpl_1", "내 템플릿", "질문: [내용]\n\"인용\" 포함", builtIn = false, createdAt = 2000L, updatedAt = 3000L),
        )
        val json = TemplateCodec.encode(list)
        val decoded = TemplateCodec.decode(json)
        assertEquals(2, decoded.size)
        assertEquals(list[0].id, decoded[0].id)
        assertTrue(decoded[0].builtIn)
        assertEquals("tpl_1", decoded[1].id)
        assertEquals("질문: [내용]\n\"인용\" 포함", decoded[1].body)
        assertEquals(3000L, decoded[1].updatedAt)
        assertTrue(!decoded[1].builtIn)
    }

    @Test
    fun templateCodecToleratesBrokenInput() {
        assertTrue(TemplateCodec.decode("").isEmpty())
        assertTrue(TemplateCodec.decode("garbage").isEmpty())
        val decoded = TemplateCodec.decode("""{"templates":[{"id":"a","title":"제목"},{"id":"","title":"x"},{"title":"no id"}]}""")
        assertEquals(1, decoded.size)
        assertEquals("제목", decoded[0].title)
        assertEquals("", decoded[0].body)
    }

    @Test
    fun secretsMaskKeepsOnlyEdges() {
        assertEquals("", Secrets.mask(""))
        assertEquals("••••", Secrets.mask("abcd"))
        assertEquals("••••••••", Secrets.mask("12345678"))
        assertEquals("AIza••••••1234", Secrets.mask("AIzaSyD-EXAMPLE-KEY-1234"))
        assertTrue(Secrets.isConfigured("  key "))
        assertTrue(!Secrets.isConfigured("   "))
    }

    @Test
    fun formattersProduceReadableValues() {
        assertEquals("-", Formatters.formatLatency(null))
        assertEquals("850ms", Formatters.formatLatency(850L))
        assertEquals("1.2초", Formatters.formatLatency(1234L))
        assertEquals("1,234자", Formatters.formatChars(1234))
        assertEquals("", Formatters.formatTokens(null))
        assertEquals("1,200 토큰", Formatters.formatTokens(1200))
        assertEquals("첫 줄", Formatters.shortTitle("  첫 줄  \n둘째 줄"))
        val long = "가".repeat(100)
        val short = Formatters.shortTitle(long, 60)
        assertEquals(60, short.length)
        assertTrue(short.endsWith("…"))
        assertEquals("", Formatters.formatTimestamp(0L))
    }
}
