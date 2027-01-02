# session_lost_login_clicked

**Tier:** P1 | **Domain:** Auth

Captures the person signing in again from the notice that their session ended by itself. With [session_lost](session_lost.md) it tells how many of those sessions come back at once.

## When it fires

Log in on the notice shown at the bottom of the app right after a session ends without the person asking.

## Trigger source

`feature/connection_trouble/src/commonMain/kotlin/com/quare/bibleplanner/feature/connectiontrouble/presentation/viewmodel/ConnectionNoticeViewModel.kt` — `ConnectionNoticeUiEvent.OnLoginClick`

## Parameters

None.

## Notes

- Funnel: [session_lost](session_lost.md) → `session_lost_login_clicked` → [login_started](login_started.md).
