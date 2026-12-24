package com.aiworkbench.app.core

/**
 * HTTP 코드·네트워크 예외를 한국어 안내 문장으로 바꾼다.
 * 화면에는 이 문장만 보여 주고, API 키는 어떤 경로로도 문장에 넣지 않는다.
 */
object ApiErrors {

    fun message(
        provider: AiProvider,
        httpCode: Int?,
        rawBody: String? = null,
        networkDetail: String? = null,
    ): String {
        if (httpCode == null) {
            val d = networkDetail.orEmpty()
            return when {
                d.contains("timeout", ignoreCase = true) || d.contains("timed out", ignoreCase = true) ->
                    "${provider.label} 응답이 제한 시간 안에 오지 않았어요. 네트워크 상태를 확인하고 다시 시도해 주세요."
                d.contains("Unable to resolve host", ignoreCase = true) ||
                    d.contains("UnknownHost", ignoreCase = true) ||
                    d.contains("Failed to connect", ignoreCase = true) ->
                    "인터넷에 연결하지 못했어요. 네트워크 연결을 확인해 주세요."
                else ->
                    "${provider.label}에 연결하지 못했어요. 네트워크 연결을 확인해 주세요."
            }
        }
        val detail = ApiResponseParser.extractErrorMessage(rawBody)?.take(180)
        val suffix = if (detail.isNullOrBlank()) "" else " · $detail"
        return when (httpCode) {
            400 -> "${provider.label} 요청이 거부됐어요 (HTTP 400). 모델 이름과 입력 내용을 확인해 주세요$suffix"
            401 -> "${provider.label} API 키가 올바르지 않아요 (HTTP 401). 설정에서 키를 다시 확인해 주세요$suffix"
            403 -> "${provider.label} 이 키로는 요청할 수 없어요 (HTTP 403). 키 권한·결제 상태를 확인해 주세요$suffix"
            404 -> "${provider.label} 모델을 찾을 수 없어요 (HTTP 404). 설정에서 모델 버전을 확인해 주세요$suffix"
            413 -> "${provider.label} 보낸 내용이 너무 커요 (HTTP 413). 대화가 길면 새 대화로 시작해 주세요."
            429 -> "${provider.label} 사용 한도에 걸렸어요 (HTTP 429). 잠시 뒤 다시 시도하거나 결제·크레딧을 확인해 주세요$suffix"
            529 -> "${provider.label} 서버가 혼잡해요 (HTTP 529). 잠시 뒤 다시 시도해 주세요."
            in 500..599 -> "${provider.label} 서버 오류가 났어요 (HTTP $httpCode). 잠시 뒤 다시 시도해 주세요$suffix"
            else -> "${provider.label} 요청에 실패했어요 (HTTP $httpCode)$suffix"
        }
    }
}
