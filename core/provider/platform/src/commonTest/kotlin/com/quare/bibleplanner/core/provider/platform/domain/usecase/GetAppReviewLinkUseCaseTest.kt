package com.quare.bibleplanner.core.provider.platform.domain.usecase

import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetAppReviewLinkUseCaseTest {
    private val playStoreListings = mapOf(
        Language.ENGLISH to "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=en",
        Language.PORTUGUESE_BRAZIL to "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=pt-BR",
        Language.SPANISH to "https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=es",
    )
    private lateinit var useCase: GetAppReviewLinkUseCase
    private lateinit var getAppStoreLink: GetAppStoreLinkUseCase
    private lateinit var languageProvider: ReviewLinkLanguageProvider

    @Test
    fun `GIVEN an iPhone in each language WHEN getting the review link THEN opens the same App Store review form`() {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        val links = getLinkInEachLanguage { useCase() }

        // Then
        assertEquals(
            sameLinkInEachLanguage("https://apps.apple.com/app/id6756151777?action=write-review"),
            links,
        )
    }

    @Test
    fun `GIVEN a Mac in each language WHEN getting the review link THEN opens the review form in the App Store app`() {
        // Given
        prepareScenario(platform = Platform.Desktop.MacOs)

        // When
        val links = getLinkInEachLanguage { useCase() }

        // Then
        assertEquals(
            sameLinkInEachLanguage("macappstore://apps.apple.com/app/id6756151777?action=write-review"),
            links,
        )
    }

    @Test
    fun `GIVEN Windows in each language WHEN getting the review link THEN opens the Microsoft Store review`() {
        // Given
        prepareScenario(platform = Platform.Desktop.Windows)

        // When
        val links = getLinkInEachLanguage { useCase() }

        // Then
        assertEquals(
            sameLinkInEachLanguage("ms-windows-store://review/?ProductId=9PLK9PWG0G7W"),
            links,
        )
    }

    @Test
    fun `GIVEN an Android phone in each language WHEN getting the review link THEN opens the Google Play listing`() {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val links = getLinkInEachLanguage { useCase() }

        // Then
        assertEquals(playStoreListings, links)
    }

    @Test
    fun `GIVEN a Linux desktop WHEN getting the review link THEN points to the website`() {
        // Given
        prepareScenario(platform = Platform.Desktop.Linux)

        // When
        val link = useCase()

        // Then
        assertEquals("https://bibleplanner.app", link)
    }

    @Test
    fun `GIVEN the web without a chosen store WHEN getting the review link THEN points to the website`() {
        // Given
        prepareScenario(platform = Platform.Web)

        // When
        val link = useCase()

        // Then
        assertEquals("https://bibleplanner.app", link)
    }

    @Test
    fun `GIVEN the web in each language WHEN choosing the App Store THEN opens the review of the matching country`() {
        // Given
        prepareScenario(platform = Platform.Web)

        // When
        val links = getLinkInEachLanguage { useCase(RatingStore.APP_STORE) }

        // Then
        assertEquals(
            mapOf(
                Language.ENGLISH to
                    "https://apps.apple.com/us/app/bible-planner-reading-plans/id6756151777?action=write-review",
                Language.PORTUGUESE_BRAZIL to
                    "https://apps.apple.com/br/app/bible-planner-reading-plans/id6756151777?action=write-review",
                Language.SPANISH to
                    "https://apps.apple.com/es/app/bible-planner-reading-plans/id6756151777?action=write-review",
            ),
            links,
        )
    }

    @Test
    fun `GIVEN the web in each language WHEN choosing Google Play THEN opens the plain listing in it`() {
        // Given
        prepareScenario(platform = Platform.Web)

        // When
        val links = getLinkInEachLanguage { useCase(RatingStore.PLAY_STORE) }

        // Then
        assertEquals(playStoreListings, links)
    }

    @Test
    fun `GIVEN an iPhone WHEN choosing Google Play THEN the chosen store wins over the platform`() {
        // Given
        prepareScenario(platform = Platform.Ios)

        // When
        val link = useCase(RatingStore.PLAY_STORE)

        // Then
        assertEquals("https://play.google.com/store/apps/details?id=com.quare.bibleplanner&hl=en", link)
    }

    @Test
    fun `GIVEN an Android phone WHEN choosing the App Store THEN the chosen store wins over the platform`() {
        // Given
        prepareScenario(platform = Platform.Android)

        // When
        val link = useCase(RatingStore.APP_STORE)

        // Then
        assertEquals(
            "https://apps.apple.com/us/app/bible-planner-reading-plans/id6756151777?action=write-review",
            link,
        )
    }

    @Test
    fun `GIVEN the review links were asked for WHEN getting the store link THEN it stays the plain product page`() {
        // Given
        prepareScenario(platform = Platform.Ios)
        useCase()
        useCase(RatingStore.APP_STORE)

        // When
        val storeLink = getAppStoreLink()

        // Then
        assertEquals("https://apps.apple.com/us/app/bible-planner-reading-plans/id6756151777", storeLink)
    }

    private fun getLinkInEachLanguage(getLink: () -> String): Map<Language, String> =
        Language.entries.associateWith { language ->
            languageProvider.language = language
            getLink()
        }

    private fun sameLinkInEachLanguage(link: String): Map<Language, String> = Language.entries.associateWith { link }

    private fun prepareScenario(platform: Platform) {
        languageProvider = ReviewLinkLanguageProvider(language = Language.ENGLISH)
        getAppStoreLink = GetAppStoreLinkUseCase(
            platform = platform,
            languageProvider = languageProvider,
        )
        useCase = GetAppReviewLinkUseCase(
            platform = platform,
            getAppStoreLink = getAppStoreLink,
        )
    }
}

private class ReviewLinkLanguageProvider(
    var language: Language,
) : LanguageProvider {
    override fun getDeviceLanguage(): Language = error("unused")

    override fun getAppLanguage(): Language = language
}
