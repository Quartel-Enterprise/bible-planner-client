# ai_content_report_sent

**Tier:** P1 | **Domain:** AiContent

Captures a report that reached the backend.

## When it fires

The backend took the report. A text the account already reported counts too: the person sees the same success.

## Trigger source

`feature/report_ai_content/src/commonMain/kotlin/com/quare/bibleplanner/feature/reportaicontent/presentation/viewmodel/ReportAiContentViewModel.kt`: `ReportAiContentUiEvent.OnSendClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |
| `reason` | string | `wrong` | What is wrong: `offensive` \| `wrong` \| `other` |

## Notes

- The text reported and the comment are never sent to analytics.
- Related: [ai_content_report_clicked](ai_content_report_clicked.md), [ai_content_report_failed](ai_content_report_failed.md).
