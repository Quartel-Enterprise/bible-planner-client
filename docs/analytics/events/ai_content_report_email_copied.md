# ai_content_report_email_copied

**Tier:** P2 | **Domain:** AiContent

Captures the user copying the support address from the report, as who has no email app does.

## When it fires

The user clicks the copy button beside the address in the report dialog, and it is copied. Windows only: the other apps have no report.

## Trigger source

`windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/navigation/HandleNavigationEvent.kt`: `NavigationEvent.ReportAiContent` with `AiReportStep.EmailCopied`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported is never sent, here or to the backend: it only goes in the email the person sends.
- Related: [ai_content_report_clicked](ai_content_report_clicked.md).
