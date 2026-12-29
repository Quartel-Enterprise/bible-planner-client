# ai_content_report_email_opened

**Tier:** P1 | **Domain:** AiContent

Captures the user taking the report to their email app. On Android, iPhone and Mac only who reached the daily limit is offered it; on Windows it is how every report is sent.

## When it fires

On Android, iPhone and Mac, the user clicks the link to support in the message about the daily limit. On Windows, the button that opens the email, and an email app opens. The web has no report.

## Trigger source

- `feature/report_ai_content/src/commonMain/kotlin/com/quare/bibleplanner/feature/reportaicontent/presentation/viewmodel/ReportAiContentViewModel.kt`: `ReportAiContentUiEvent.OnWriteToSupportClick`
- Windows: `windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/navigation/HandleNavigationEvent.kt`: `NavigationEvent.ReportAiContent` with `AiReportStep.EmailOpened`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported is never sent to analytics: it only goes in the email the person sends.
- Opening the email app doesn't confirm that the email was sent.
- Related: [ai_content_report_clicked](ai_content_report_clicked.md).
