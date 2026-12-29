# ai_content_report_dismissed

**Tier:** P2 | **Domain:** AiContent

Captures the user closing the report without sending it.

## When it fires

The user closes the report before it is sent. On Windows, with its close button or Escape: one that leaves with its page sends nothing. Android, iPhone, Mac and Windows: the web has no report.

## Trigger source

- `feature/report_ai_content/src/commonMain/kotlin/com/quare/bibleplanner/feature/reportaicontent/presentation/viewmodel/ReportAiContentViewModel.kt`: `ReportAiContentUiEvent.OnDismiss`
- Windows: `windows/bridge/src/main/kotlin/com/quare/bibleplanner/windows/bridge/screen/navigation/HandleNavigationEvent.kt`: `NavigationEvent.ReportAiContent` with `AiReportStep.Dismissed`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `day_study` | Where the text is: `ai_chat` \| `day_study` \| `chapter_study` |

## Notes

- The text reported is never sent to analytics.
- It also fires after the address was copied.
- Related: [ai_content_report_clicked](ai_content_report_clicked.md).
