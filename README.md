# AI 작업실 (AI Workbench)

진우님 전용 독립 Android 앱 · `com.aiworkbench.app` · `versionCode 2` · `versionName 1.0.1`

Gemini · ChatGPT · Claude의 **실제 공식 로고 아이콘**과 각 사의 실제 REST API를 사용해
세 AI를 한곳에서 비교 · 분업 · 대화시키는 작업실 앱입니다.

## 기능

| 구분 | 내용 |
| --- | --- |
| 작업실(홈) 탭 | Gemini · ChatGPT · Claude 실제 아이콘 칩으로 AI 다중 선택, 모드 선택(`동시 비교` / `1:1 대화` / `3AI 분업`), 프롬프트 입력·전송, 템플릿 빠른 불러오기, 최근 작업 3건 |
| 1:1 대화 | 선택한 첫 번째 AI와 연속 대화. 실제 API 호출(Gemini `generateContent` · OpenAI `chat/completions` · Anthropic `v1/messages`), 복사·공유·재시도·삭제, 응답 시간 표시, 대화 내용 영속 저장 |
| 동시 비교 | 선택한 AI들에게 Kotlin 코루틴으로 **병렬 질의**. AI별 실제 아이콘 · 응답 시간(ms) · 글자수 · 토큰(응답 제공 시) · 복사 · 공유. 미등록 키 AI는 안내 배지 + `설정에서 키 입력` 바로가기 |
| 3AI 분업 | 하나의 주제로 `1단계 조사(Gemini) → 2단계 검증·리스크(Claude) → 3단계 정리·최종안(ChatGPT)` 자동 연계 실행. 키 없는 단계는 선택한 AI로 대체하거나 건너뜀. 전체 리포트 저장·복사·공유 |
| 보관함 탭 | 대화 · 비교 · 분업 기록 영속 저장(`history.json`), 검색 · 종류/AI 필터 · 즐겨찾기 · 상세 보기 · 복사 · Android 공유 시트 · 삭제 |
| 템플릿 | 기본 5개(핵심 요약, 자연스러운 번역, 업무 메일, 비교표 정리, 아이디어 확장) + 사용자 추가/수정/삭제 + 기본값 복원 |
| 설정 탭 | AI별 API 키 입력(마스킹/보기 토글, Android Keystore AES-256-GCM 암호화 저장), AI별 연결 테스트(실제 HTTP 요청), 모델 버전 선택 칩 + 직접 입력, 테마 스위치(프리미엄 다크 ↔ 파스텔 핑크 다크), 스와이프 뒤로가기 토글, 기록 전체 삭제 |
| 스와이프 뒤로가기 | **아이폰식 왼쪽 끝 스와이프 뒤로가기**. 화면 왼쪽 끝 28dp 안에서 오른쪽으로 드래그하면 화면이 손가락을 따라 밀리다가 너비 30% 이상 또는 빠른 플릭(≥700dp/s, ≥16dp 이동)이면 뒤로 한 칸 이동. 상단 뒤로가기 버튼·시스템 뒤로가기(Predictive Back 포함)와 함께 동작 |

기본 모델: Gemini `gemini-3.8-flash` / `gemini-helium` / `gemini-4-hydrogen` / `gemini-3.5-flash-lite`,
OpenAI `gpt-4o-mini` / `gpt-4o` / `o3-mini`,
Claude `claude-sonnet-4-5` / `claude-3-7-sonnet-latest` / `claude-3-5-haiku-latest` (모두 직접 입력 가능).

## 실제 공식 아이콘 출처

손으로 그린 임의 아이콘이 아니라, Wikimedia Commons에 공개된 각 사의 공식 심볼 SVG를 그대로 내려받아
`resvg`로 512px 투명 PNG로 변환해 `app/src/main/res/drawable-nodpi/`에 넣었습니다.

| AI | 원본 SVG (Wikimedia Commons) | 앱 리소스 | 가공 |
| --- | --- | --- | --- |
| Gemini | [File:Google Gemini icon 2025.svg](https://commons.wikimedia.org/wiki/File:Google_Gemini_icon_2025.svg) · https://commons.wikimedia.org/wiki/Special:FilePath/Google_Gemini_icon_2025.svg | `res/drawable-nodpi/ic_ai_gemini.png` | 원본 그대로(4각 스파클 + Google 컬러 그라데이션), 512×512 |
| ChatGPT (OpenAI) | [File:OpenAI logo 2025 (symbol).svg](https://commons.wikimedia.org/wiki/File:OpenAI_logo_2025_(symbol).svg) · https://commons.wikimedia.org/wiki/Special:FilePath/OpenAI_logo_2025_(symbol).svg | `res/drawable-nodpi/ic_ai_chatgpt.png` | 다크 배경 대비용으로 `fill`만 `#FFFFFF`(화이트 블로썸), 512×512 |
| Claude (Anthropic) | [File:Claude AI symbol.svg](https://commons.wikimedia.org/wiki/File:Claude_AI_symbol.svg) · https://commons.wikimedia.org/wiki/Special:FilePath/Claude_AI_symbol.svg | `res/drawable-nodpi/ic_ai_claude.png` | 브랜드 코랄 `#D97757`(원본 hsl(14.8, 63.1%, 59.6%)와 동일 색), 512×512 |

원본 SVG·변환 PNG·다크/라이트 배경 검증 시트는 워크스페이스 `downloads/ai-icons/`에도 보관되어 있습니다.

## 빌드 · 테스트

```bash
# 단위 테스트 67개 + debug APK
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

- 도구 체인: AGP 8.13.2 · Kotlin 2.2.21 · Compose BOM 2025.12.01 · compileSdk/targetSdk 36 · minSdk 26 · JDK 17
- 단위 테스트(`app/src/test/java/com/aiworkbench/app/core/`): API 요청 본문 3종, 응답 파서 3종, 에러 메시지 매핑,
  3AI 분업 계획/프롬프트/리포트, 히스토리 직렬화/필터, 스와이프 뒤로가기 임계값, 템플릿 코덱, 마스킹/포맷터

GitHub Actions 워크플로(`Build Debug APK`: unit test + debug APK 빌드 + artifact 업로드)는
저장소의 `.github/workflows/build-apk.yml`로 추가하면 됩니다. 워크플로 파일은 Pickle GitHub App의
`workflows` 권한이 없어 앱 소스 push에서 제외했고, 사본은 `downloads/ai-workbench-build-apk.yml`에 있습니다.

## 프로젝트 구조

```
app/src/main/java/com/aiworkbench/app/
  MainActivity.kt · AiWorkbenchApp.kt
  core/      AI 프로바이더·모델, 요청/응답 빌더·파서, 에러 매핑, 분업 파이프라인,
             히스토리 모델/코덱/필터, 템플릿, 스와이프 뒤로가기 판정 로직 (순수 Kotlin, 단위 테스트 대상)
  data/      SecretCipher(Keystore AES-GCM), SettingsRepository, HistoryStore, TemplateStore
  api/       AiApiClient (OkHttp · Gemini/OpenAI/Anthropic)
  ui/        theme/Theme.kt (프리미엄 다크 · 파스텔 핑크 다크)
             components/ 위젯 · 아이콘 · EdgeSwipeBackContainer · AiBadge(실제 로고)
             MainScreen, WorkbenchTab, ChatScreen, CompareScreen, DivisionScreen,
             LibraryTab/LibraryDetailScreen, TemplatesTab/TemplateEditScreen, SettingsTab, RecordViews
  util/      클립보드·공유
app/src/test/java/com/aiworkbench/app/core/   JUnit 단위 테스트 8개 클래스 / 67개 테스트
```

## 개인정보 · 보안

- `android:allowBackup="false"` + `dataExtractionRules`로 기록·설정을 백업/기기 이전 대상에서 제외
- API 키는 Android Keystore의 AES-256-GCM 키로 암호화해 SharedPreferences에 저장, 화면에는 앞뒤 4자리만 표시(마스킹)
- 평문 HTTP 금지(`usesCleartextTraffic="false"`), 권한은 `INTERNET` 하나만 사용
- 키는 로그·오류 메시지에 남기지 않음
