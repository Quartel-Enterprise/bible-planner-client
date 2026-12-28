# ai_content_report_dismissed

**Tier:** P2 | **Domain:** AiContent

Captures the user closing the report without opening the email.

## When it fires

The user closes the report dialog with its close button or Escape. One that leaves with its page sends nothing. Windows only: the other apps have no report.

## Trigger source

`windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/navigation/HandleNavigationEvent.kt`: `NavigationEvent.ReportAiContent` with `AiReportStep.Dismissed`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported is never sent, here or to the backend: it only goes in the email the person sends.
- It also fires after the address was copied.
- Related: [ai_content_report_clicked](ai_content_report_clicked.md).
