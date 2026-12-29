# ai_content_report_failed

**Tier:** P1 | **Domain:** AiContent

Captures a report that couldn't be sent. A rise of `unavailable` says the backend has a problem.

## When it fires

The user sends the report and it fails. Each new try that fails sends it again.

## Trigger source

`feature/report_ai_content/src/commonMain/kotlin/com/quare/bibleplanner/feature/reportaicontent/presentation/viewmodel/ReportAiContentViewModel.kt`: `ReportAiContentUiEvent.OnSendClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |
| `reason` | string | `offline` | Why it failed: `offline` \| `limit_reached` \| `session_ended` \| `unavailable` |

## Notes

- The text reported and the comment are never sent to analytics.
- Related: [ai_content_report_sent](ai_content_report_sent.md), [ai_content_report_login_clicked](ai_content_report_login_clicked.md).
