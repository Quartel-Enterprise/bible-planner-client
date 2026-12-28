# ai_content_report_email_opened

**Tier:** P1 | **Domain:** AiContent

Captures the user opening the report in their email app: the last step the app sees of a report.

## When it fires

The user clicks the button that opens the email in the report dialog, and an email app opens. Windows only: the other apps have no report.

## Trigger source

`windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/navigation/HandleNavigationEvent.kt`: `NavigationEvent.ReportAiContent` with `AiReportStep.EmailOpened`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported is never sent, here or to the backend: it only goes in the email the person sends.
- Opening the email app doesn't confirm that the email was sent.
- Related: [ai_content_report_clicked](ai_content_report_clicked.md).
