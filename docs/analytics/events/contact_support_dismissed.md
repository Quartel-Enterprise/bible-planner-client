# contact_support_dismissed

**Tier:** P2 | **Domain:** Settings

Captures the user closing contact support without writing by WhatsApp or email or copying the support address. Complements [contact_support_whatsapp_opened](contact_support_whatsapp_opened.md), [contact_support_email_opened](contact_support_email_opened.md) and [contact_support_email_copied](contact_support_email_copied.md) to show how often it is opened and dismissed without follow-up.

## When it fires

User closes contact support: the close button, a tap outside it or the system back of the sheet (Android, web), the
back arrow of the iPhone's page, or the X, a swipe down or Escape of the dialog on an iPad and the Mac. The iPhone's
back swipe and the Mac's Back command (Command-[) pop the route without the event, as on the Bible versions.

## Trigger source

`feature/contact_support/src/commonMain/kotlin/com/quare/bibleplanner/feature/contactsupport/presentation/viewmodel/ContactSupportViewModel.kt` — `ContactSupportUiEvent.OnDismiss`

## Parameters

None.

## Notes

- Destination impression is covered by [screen_view](screen_view.md) (`contact_support`, `responsive`).
- Related: [contact_support_whatsapp_opened](contact_support_whatsapp_opened.md), [contact_support_email_opened](contact_support_email_opened.md), [contact_support_email_copied](contact_support_email_copied.md).
