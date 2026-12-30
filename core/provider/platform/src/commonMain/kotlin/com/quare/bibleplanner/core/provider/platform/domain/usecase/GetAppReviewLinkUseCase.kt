package com.quare.bibleplanner.core.provider.platform.domain.usecase

import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore

// Why: apart from GetAppStoreLinkUseCase, whose other callers (an update, a shared link) want the product page.
class GetAppReviewLinkUseCase(
    private val platform: Platform,
    private val getAppStoreLink: GetAppStoreLinkUseCase,
) {
    operator fun invoke(): String = when (platform) {
        // Why: no country, since an account only reviews in its own store, which the app's language doesn't tell.
        Platform.Ios -> "https://$APP_STORE_REVIEW_PAGE"

        // Why: macOS opens the https address in the browser, which has no review form.
        Platform.Desktop.MacOs -> "macappstore://$APP_STORE_REVIEW_PAGE"

        Platform.Desktop.Windows -> "ms-windows-store://review/?ProductId=$MICROSOFT_STORE_PRODUCT_ID"

        // Why: Google Play has no link to the review form, and forbids a button from asking for the in-app review.
        Platform.Android, Platform.Desktop.Linux, Platform.Web -> getAppStoreLink()
    }

    /*
     * Why: the parameter only counts where the system hands the link to the App Store app. Apple's site drops it and
     * shows the product page, in English when the address has no country, so this one keeps the language's.
     */
    operator fun invoke(store: RatingStore): String = when (store) {
        RatingStore.PLAY_STORE -> getAppStoreLink(store)
        RatingStore.APP_STORE -> "${getAppStoreLink(store)}?$WRITE_REVIEW_QUERY"
    }

    private companion object {
        const val WRITE_REVIEW_QUERY = "action=write-review"
        const val APP_STORE_REVIEW_PAGE =
            "apps.apple.com/app/${GetAppStoreLinkUseCase.APP_STORE_ID}?$WRITE_REVIEW_QUERY"
        const val MICROSOFT_STORE_PRODUCT_ID = "9PLK9PWG0G7W"
    }
}
