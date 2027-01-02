# RevenueCat Setup Guide

This project uses [RevenueCat](https://www.revenuecat.com/) for In-App Purchases and Subscriptions. To enable these features, you must configure a valid API Key.

## 1. Obtain an API Key
1.  Log in to your [RevenueCat Dashboard](https://app.revenuecat.com/).
2.  Select your project (or create one).
3.  Navigate to **Project Settings** > **API Keys**.
4.  Copy the **Public API Key** (usually starts with `goog_` or `appl_`, but we use a consolidated key if you are using the same project for both platforms or separate keys mapped to this single configuration).

## 2. Configure local.properties
The `local.properties` file is used to store sensitive configuration and is not checked into version control.

1.  Open `local.properties` in the root of the project.
2.  Add the following line:

```properties
REVENUECAT_TEST_API_KEY=your_test_key_here
REVENUECAT_PLAY_STORE_API_KEY=your_play_store_key_here
REVENUECAT_APP_STORE_API_KEY=your_app_store_key_here
REVENUECAT_WEB_BILLING_API_KEY=your_web_billing_key_here
REVENUECAT_WEB_PURCHASE_LINK=https://pay.rev.cat/your_web_purchase_link_token
REVENUECAT_WEB_BILLING_SANDBOX_API_KEY=your_web_billing_sandbox_key_here
REVENUECAT_WEB_PURCHASE_LINK_SANDBOX=https://pay.rev.cat/sandbox/your_sandbox_token
REVENUECAT_WINDOWS_PURCHASE_LINK=https://pay.rev.cat/your_windows_purchase_link_token
REVENUECAT_WINDOWS_PURCHASE_LINK_SANDBOX=https://pay.rev.cat/sandbox/your_windows_sandbox_token
```

3.  Save the file.

> CI writes `local.properties` from the `LOCAL_PROPERTIES` secret. The website's deploy (the `web-deploy`
> action) keeps only its browser keys (`scripts/build_web_site.sh --write-properties`) and adds the Web Billing
> pair from the repository secrets `REVENUECAT_WEB_BILLING_API_KEY` and `REVENUECAT_WEB_PURCHASE_LINK`, which win
> over `LOCAL_PROPERTIES`. It fails when either is missing from both, instead of publishing a site whose paywall
> can't load.

## 3. Sync Project
After updating `local.properties`, you must sync your Gradle project to regenerate the `BuildKonfig` class.

- **Android Studio / IntelliJ**: Click "Sync Project with Gradle Files" (Elephant icon).
- **Command Line**: Run `./gradlew clean build`.

## 4. Mac billing

The Mac app buys from the Mac App Store, as App Store Review Guideline 3.1.1 requires of digital content.
`purchases-kmp` has no macOS target, so the Mac uses RevenueCat's Apple SDK (`purchases-ios`, a Swift package
of the `macosApp` target only) in Swift: `RevenueCatMacStoreBilling` (`iosApp/macosApp`) implements the Kotlin
`MacStoreBilling` (`macosMain` of `:core:provider:billing`), which `initializeKoinForMacos` receives, and the
`macosMain` use cases sit on it. Kotlin keeps the decisions (which entitlement is Pro, the error mapping, the
subscription status); Swift only translates RevenueCat's types.

- The Mac is the macOS platform of the iOS app's App Store Connect record, with its bundle id
  (`com.quare.bibleplanner.BiblePlanner`): a universal purchase. It shares the iOS RevenueCat **App Store** app, its public key
  `REVENUECAT_APP_STORE_API_KEY` and its products, `com.quare.bibleplanner.premium.monthly` and `.annual`, so a
  subscription bought on the iPhone is the Mac's too: at once for a signed-in user, whose App User ID is the same,
  and after a restore of purchases for a signed-out one. A debug build uses
  `REVENUECAT_TEST_API_KEY`, as the other apps do (`configureMacStoreBilling`).
- The RevenueCat App User ID is the Supabase `user.id`, as on iOS and Android (`SyncBillingUserIdUseCase`), so
  a subscription bought on any store unlocks Pro on the Mac for the same account, and the other way round.

## 5. Web billing

`purchases-kmp` has no web target, so the web app (`nonMobileMain` of `:core:provider:billing`) talks
to RevenueCat over its public REST API and delegates the checkout to a Web Purchase Link opened in the browser
(the `jvm` target, which the Windows app, the tests and the agent CLI run, shares this path):

| Concern | How the web solves it |
|---|---|
| Entitlement / subscription status | `GET /v1/subscribers/{app_user_id}` with the **Web Billing public key** (`rcb_…`) |
| Paywall packages and prices | `GET /v1/subscribers/{app_user_id}/offerings` + `GET /rcbilling/v1/subscribers/{app_user_id}/products` |
| Purchase | Web Purchase Link (`https://pay.rev.cat/<token>/<app_user_id>?package_id=<package>`) opened in the browser, then the app polls the subscriber endpoint until the entitlement turns active (10 min) |
| Restore | Re-fetch the subscriber for the same `app_user_id` — no separate restore flow |
| Renewal and expiration | RevenueCat pushes nothing, so `KeepSubscriptionStatusCurrentUseCase` re-fetches the subscriber, only in the foreground: when the app or the tab comes back to it, once the subscription ends (10 minutes later for one that renews), and every 15 minutes while that end is unsettled (offline, a grace period, a late renewal) |

**A renewal that couldn't be charged.** Every source (the stores' SDKs, the Mac's bridge and this REST API) maps
RevenueCat's billing issue to `SubscriptionStatus.failedPayment` (`FailedPaymentMapper`), with the last day of Pro, extra
days to pay included. Once those end, the status is `EndedByFailedPayment` for 60 days, as long as the stores may still
charge it, and `Free` after. A subscriber who also canceled has no failed payment: the store stopped charging it. While a payment is failed, the apps ask RevenueCat again on every return to them and every
5 minutes (15 on the web once Pro ended), so the warning goes away by itself.

Where the values come from:

- `REVENUECAT_WEB_BILLING_API_KEY`: **Project Settings > API Keys**, the public key of the *Web Billing*
  app (`rcb_…` for production, `rcb_sb_…` for sandbox).
- `REVENUECAT_WEB_PURCHASE_LINK`: **Funnels > Purchase Links**, "Share URL" of the link created for the
  `default` offering — copy only the part before the app user id (e.g. `https://pay.rev.cat/abc123`).
- `REVENUECAT_WEB_BILLING_SANDBOX_API_KEY` / `REVENUECAT_WEB_PURCHASE_LINK_SANDBOX`: the sandbox
  counterparts, from the same two screens ("Show Sandbox URL" in the share dialog).
- `REVENUECAT_WINDOWS_PURCHASE_LINK` / `REVENUECAT_WINDOWS_PURCHASE_LINK_SANDBOX`: the same two URLs of the link
  created for the `windows` offering. The API keys are the website's.

**The Windows app has an offering of its own.** `windows` has the same products as `default` and a purchase link of its
own, so the dashboard shows its revenue and subscribers apart from the website's: a chart filters by offering, and the
link's page has its own totals. The app never falls back to `default`: without a `windows` offering its paywall shows
the error. The link also carries `metadata[platform]=windows`, which RevenueCat hands to its webhooks and to the Stripe
customer. Change a plan or a price in both offerings. `BrowserCheckoutApp` says which app is running.

**The app picks the pair for you:** a debug build uses the sandbox pair and a release build the production
one (`isDebugBuild()`), so a local run can never charge a real card and a shipped build never points at
sandbox. The Windows app is a debug build when it runs from a checkout (`-Dbibleplanner.debug`, which `BridgeProcess`
only passes there).

The app appends `?package_id=` with the package **lookup key** (`$rc_monthly` / `$rc_annual`) so the plan
picked on the paywall opens straight at checkout — the internal `pkge…` id does *not* work there.

When either value is blank the app treats the user as **Free** and purchases fail with
`BillingUnavailableException`, so a build shipped without the keys never hands out Pro for free.

Because the entitlement is store-agnostic, a subscription bought on Google Play or the App Store unlocks
Pro on the web for the same account (the RevenueCat `app_user_id` is the Supabase `user.id`).

## 6. Firebase (GA4) revenue integration

iOS purchase revenue reaches Google Analytics through RevenueCat, not through the app — see
[Purchase revenue](analytics/README.md#purchase-revenue) for why. The app half is already wired:
`SyncBillingUserIdUseCase` pushes the `$firebaseAppInstanceId` subscriber attribute on every billing
identity change. The dashboard half has to be done by hand, once:

1. In **Google Analytics > Admin > Data Streams > iOS**, copy the **Firebase App ID** and create a
   **Measurement Protocol API secret**.
2. In the RevenueCat dashboard, open **Integrations > Firebase > Google Analytics** and fill in
   **iOS API Secret** and **iOS Firebase App ID**.
3. Leave the **Android** pair blank. The form takes each platform independently, and filling Android in
   would double-count against the Google Play link, which already reports Android revenue on its own and
   needs no client cooperation.
4. Keep **Sales Reporting** on `Gross revenue`, so the number is comparable with what the Play link
   reports on the Android side. Leave **Enable sandbox events** off.

The form also takes a **Web Measurement ID / Web API Secret** pair. It is left empty: the web app sends no
analytics yet, so those purchases would land unattributed.

Verifying it: the events arrive through the Measurement Protocol, so they never show up in DebugView.
Check **Realtime** or the **In-app purchases** report a few hours after a real (non-sandbox) purchase.

If iOS revenue stops arriving, suspect `$firebaseAppInstanceId` first — a customer with a missing or
stale value is dropped silently. It is visible per customer in the RevenueCat dashboard under
**Attributes**.

## 7. Custom paywall impressions

The paywall is a custom Compose screen, not a RevenueCat paywall, so RevenueCat sees none of the three
paywall events it collects on its own (`IMPRESSION`, `CANCEL`, `CLOSE` — those need RevenueCatUI). The
only one reportable from a custom paywall is the impression, and `PaywallViewModel` reports it on init,
right next to the [paywall_viewed](analytics/events/paywall_viewed.md) GA4 event, through
`TrackCustomPaywallImpression` (`TrackCustomPaywallImpressionMobileUseCase` on mobile, a no-op on
the Mac and the web, where the SDK does not run).

This is not an analytics source — the GA4 funnel already covers the paywall with more dimensions. It
exists so that RevenueCat has exposure data: without it, an A/B test of offerings or prices run from
**Experiments** only counts customers who purchased as exposed to a variant, and the results skew.

It only fires in release builds: debug builds configure the SDK with `REVENUECAT_TEST_API_KEY`, whose
Test Store app lives in the same RevenueCat project, so impressions from development would land in the
project's data. `TrackCustomPaywallImpressionMobileUseCase` returns early when `IsDebugBuild` says the
build is debuggable (`FLAG_DEBUGGABLE` on Android, `Platform.isDebugBinary` on iOS — the same signals the
entry points use to pick the API key).

Nothing has to be configured in the dashboard for it. The impression carries `paywall_id=main_paywall`
and no offering, which makes the SDK attribute it to the current offering — the one
`GetOfferingsResultMobileUseCase` always reads.

## 8. Subscribers per campaign

To compare how many subscribers each channel code of the download page (`?c=<code>`) brought, on Android the app
sends the campaign of its install to RevenueCat: Google Play hands it the store link's referrer, `GetInstallCampaign`
keeps it on the device (Google Play forgets it after 90 days), and `SyncBillingUserIdUseCase` sets it on every billing
identity change, `utm_source` as `$mediaSource` and `utm_campaign` as `$campaign`. An organic install has no campaign
and sends nothing. RevenueCat keeps the first campaign a customer gets.

- **Android:** RevenueCat > **Charts > Conversion to Paying**, segment by **Attribution campaign** and set **Conversion
  Timeframe** to **Unbounded** (the default, 7 days, leaves out who subscribes later). The customers themselves are
  under **Audiences**, with the filter **Campaign**.
- **iPhone:** the App Store never tells the app the campaign, so RevenueCat can't know it. App Store Connect does:
  **Analytics > Metrics**, a sales or subscriptions metric, **Add Filter > Campaign**. Apple hides a metric under 5
  in the period.

The two have to be added up by hand. On Android, only people who open a version of the app that sends the campaign
are counted: a new install, or one of up to 90 days before that updates.

## Troubleshooting
- **Warning in Build Output**: If you see `⚠️ REVENUECAT_API_KEY not found...` or  `⚠️ REVENUECAT_PRO_KEY not found...`, ensure the key name matches exactly and the file is saved.
- **Paywall Fails to Load**: Verify your key is correct and that you have configured **Offerings** in the RevenueCat dashboard.
