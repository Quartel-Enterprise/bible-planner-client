# ai_content_report_login_clicked

**Tier:** P2 | **Domain:** AiContent

Captures the user going to log in again to send a report.

## When it fires

The session ended, and the user clicks Log in in the report.

## Trigger source

`feature/report_ai_content/src/commonMain/kotlin/com/quare/bibleplanner/feature/reportaicontent/presentation/viewmodel/ReportAiContentViewModel.kt`: `ReportAiContentUiEvent.OnLoginClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported and the comment are never sent to analytics.
