# ai_content_report_reason_selected

**Tier:** P2 | **Domain:** AiContent

Captures the user choosing what is wrong with the AI's text.

## When it fires

The user picks a reason in the report. Picking another one sends it again.

## Trigger source

`feature/report_ai_content/src/commonMain/kotlin/com/quare/bibleplanner/feature/reportaicontent/presentation/viewmodel/ReportAiContentViewModel.kt`: `ReportAiContentUiEvent.OnReasonClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |
| `reason` | string | `wrong` | What is wrong: `offensive` \| `wrong` \| `other` |

## Notes

- The text reported and the comment are never sent to analytics.
- Related: [ai_content_report_sent](ai_content_report_sent.md).
