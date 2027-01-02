# today_widget_clicked

**Tier:** P2 | **Domain:** Reading

Captures a tap on the home screen widget with the day's reading, apart from its "Mark as read" button. It says how often the widget brings people back to the app, and from which state.

## When it fires

The person taps the widget and the app opens: on the day's first unread chapter when there is a day to read, or on whatever the app was showing when the reading is up to date or the plan is done.

## Trigger source

- `core/today_reading/src/commonMain/kotlin/com/quare/bibleplanner/core/todayreading/domain/usecase/impl/OpenTodayWidgetUseCase.kt`, called on Android by `MainActivity.handleTodayWidget` and on iOS by `TodayWidgets.open` (`shared/src/iosMain/kotlin/com/quare/bibleplanner/widget/TodayWidgets.kt`), from the link of the widget on the Home Screen or the Lock Screen

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `reading_state` | string | `due` \| `late` \| `up_to_date` \| `plan_done` | What the widget showed when it was tapped |

## Notes

- The "Mark as read" button doesn't open the app and fires [day_read_toggled](day_read_toggled.md) with `source=home_widget` instead.
- The chapter it opens fires its own [screen_view](screen_view.md).
- Related: [notification_opened](notification_opened.md), the same for the reading reminder.
