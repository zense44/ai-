package com.aiworkbench.app.core

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 화면 표시용 숫자·시간 포맷 (순수 Kotlin, 테스트 가능). */
object Formatters {
    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("M월 d일 HH:mm", Locale.KOREA)

    fun formatLatency(ms: Long?): String {
        if (ms == null || ms < 0L) return "-"
        return if (ms < 1000L) "${ms}ms" else String.format(Locale.US, "%.1f초", ms / 1000.0)
    }

    fun formatChars(count: Int): String = String.format(Locale.US, "%,d자", count.coerceAtLeast(0))

    fun formatTokens(tokens: Int?): String =
        if (tokens == null || tokens <= 0) "" else String.format(Locale.US, "%,d 토큰", tokens)

    fun formatTimestamp(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        return runCatching {
            Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(dateTimeFormatter)
        }.getOrDefault("")
    }

    /** 여러 줄 입력을 목록 제목으로 쓸 짧은 한 줄로 줄인다. */
    fun shortTitle(text: String, maxChars: Int = 60): String {
        val oneLine = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: ""
        return if (oneLine.length <= maxChars) oneLine else oneLine.take(maxChars - 1).trimEnd() + "…"
    }
}
