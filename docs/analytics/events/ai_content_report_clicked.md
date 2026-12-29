# ai_content_report_clicked

**Tier:** P1 | **Domain:** AiContent

Captures the user starting a report of what the AI wrote. A rise after a change of model or prompt says its answers got worse.

## When it fires

The user clicks Report under a chat answer or a study. Android, iPhone, Mac and Windows: the web has no report.

## Trigger source

- `ChatUiEvent.OnReportClick`, `DayStudyRouteUiEvent.OnReportClick` and `ChapterStudyUiEvent.OnReportClick`, tracked automatically
- Windows: `windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/navigation/HandleNavigationEvent.kt`: `NavigationEvent.ReportAiContent` with `AiReportStep.Clicked`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported is never sent to analytics: it goes only in the report, or in the email the person sends.
- Related: [ai_content_report_sent](ai_content_report_sent.md), [ai_content_report_failed](ai_content_report_failed.md), [ai_content_report_email_opened](ai_content_report_email_opened.md), [ai_content_report_email_copied](ai_content_report_email_copied.md), [ai_content_report_dismissed](ai_content_report_dismissed.md).
