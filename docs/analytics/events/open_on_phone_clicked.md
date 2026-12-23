# open_on_phone_clicked

**Tier:** P2 | **Domain:** Account

Captures the user asking the watch to continue on the phone, and where to.

## When it fires

The user taps Open on phone or Install on phone on the watch.

## Trigger source

- `core/watch/.../presentation/connect/WatchConnectPresenter.kt` — `WatchConnectUiEvent.OnLogInOnPhoneClick` (`destination=login`) and `OnInstallOnPhoneClick` (`destination=store`)
- `core/watch/.../presentation/today/WatchTodayPresenter.kt` — `WatchTodayUiEvent.OnOpenOnPhoneClick` (`destination=plans`)

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `destination` | string | `plans` | `login` \| `plans` \| `store` |

## Notes

- It fires on the tap, even when the phone turns out to be out of reach.
