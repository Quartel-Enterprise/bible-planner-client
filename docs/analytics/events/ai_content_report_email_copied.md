# ai_content_report_email_copied

**Tier:** P2 | **Domain:** AiContent

Captures the user copying the support address from the report, as who has no email app does.

## When it fires

On Android, iPhone and Mac, the user clicks Copy in the message that says no email app opened. On Windows, the copy button beside the address, and it is copied. The web has no report.

## Trigger source

- `feature/report_ai_content/src/commonMain/kotlin/com/quare/bibleplanner/feature/reportaicontent/presentation/viewmodel/ReportAiContentViewModel.kt`: `ReportAiContentUiEvent.OnCopyAddressClick`
- Windows: `windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/navigation/HandleNavigationEvent.kt`: `NavigationEvent.ReportAiContent` with `AiReportStep.EmailCopied`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported is never sent to analytics.
- Related: [ai_content_report_clicked](ai_content_report_clicked.md).
