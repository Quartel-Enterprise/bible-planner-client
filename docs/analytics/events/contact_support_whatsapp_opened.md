# contact_support_whatsapp_opened

**Tier:** P1 | **Domain:** Settings

Captures the user opening a pre-filled WhatsApp conversation from the contact support screen. Against [contact_support_email_opened](contact_support_email_opened.md), it shows which channel people prefer and how much contact WhatsApp adds.

## When it fires

User taps "WhatsApp" on the contact support screen; the ViewModel builds the `wa.me` link with diagnostic context and opens it. The button shows only in Portuguese, and only while the `support_whatsapp_number` remote config has a number.

## Trigger source

`feature/contact_support/src/commonMain/kotlin/com/quare/bibleplanner/feature/contactsupport/presentation/viewmodel/ContactSupportViewModel.kt` — `ContactSupportUiEvent.OnWhatsAppClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_logged_in` | string | `"true"` | Whether the user is authenticated, as in [contact_support_email_opened](contact_support_email_opened.md) |
| `is_pro` | string | `"false"` | Standard param, as in [contact_support_email_opened](contact_support_email_opened.md) |

## Notes

- While the account or the subscription is still loading, its value is omitted rather than defaulted.
- Opening the conversation is fire-and-forget: this does not confirm a message was actually sent.
- A tap that lands right after the number went away (remote config, a language change) opens the email instead, and logs [contact_support_email_opened](contact_support_email_opened.md).
