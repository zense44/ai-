package com.aiworkbench.app.core

/** API 키 마스킹. 화면·로그에는 항상 이 함수를 거친 값만 노출한다. */
object Secrets {
    fun mask(value: String): String {
        val v = value.trim()
        if (v.isEmpty()) return ""
        if (v.length <= 8) return "•".repeat(v.length)
        return v.take(4) + "•".repeat(6) + v.takeLast(4)
    }

    fun isConfigured(value: String): Boolean = value.trim().isNotEmpty()
}
