package com.quare.bibleplanner.language

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.applanguage.presentation.utils.applyAppLanguageLocale
import com.quare.bibleplanner.withAppLanguage
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Why: the phone is in English unless a test says otherwise, and the activity reads the app's language as it opens, as MainActivity does.
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "en-rUS",
)
internal class ApplyAppLanguageLocaleTest {
    private val defaultLocale = Locale.getDefault()
    private lateinit var activity: RecreationCountingActivity

    @AfterTest
    fun tearDown() {
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `GIVEN no language chosen yet WHEN one unlike that of the phone is picked THEN the screens restart`() {
        // Given
        prepareScenario(storedLanguage = null)

        // When
        activity.applyAppLanguageLocale(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(
            expected = 1,
            actual = activity.recreations,
        )
        assertEquals(
            expected = "pt-BR",
            actual = getNextScreenLanguageTag(),
        )
    }

    @Test
    fun `GIVEN no language chosen yet WHEN the one of the phone is picked THEN the screens stay`() {
        // Given
        prepareScenario(storedLanguage = null)

        // When
        activity.applyAppLanguageLocale(Language.ENGLISH)

        // Then
        assertEquals(
            expected = 0,
            actual = activity.recreations,
        )
        assertEquals(
            expected = "en",
            actual = getNextScreenLanguageTag(),
        )
    }

    @Test
    @Config(qualifiers = "pt-rPT")
    fun `GIVEN a phone in Portuguese of Portugal WHEN English is the first one picked THEN the screens restart`() {
        // Given
        prepareScenario(storedLanguage = null)

        // When
        activity.applyAppLanguageLocale(Language.ENGLISH)

        // Then
        assertEquals(
            expected = 1,
            actual = activity.recreations,
        )
    }

    @Test
    @Config(qualifiers = "fr-rFR")
    fun `GIVEN a phone in French WHEN English is the first one picked THEN the screens restart`() {
        // Given
        prepareScenario(storedLanguage = null)

        // When
        activity.applyAppLanguageLocale(Language.ENGLISH)

        // Then
        assertEquals(
            expected = 1,
            actual = activity.recreations,
        )
        assertEquals(
            expected = "en",
            actual = getNextScreenLanguageTag(),
        )
    }

    @Test
    fun `GIVEN a language chosen before WHEN another one is picked THEN the screens are recreated`() {
        // Given
        prepareScenario(storedLanguage = Language.PORTUGUESE_BRAZIL)

        // When
        activity.applyAppLanguageLocale(Language.SPANISH)

        // Then
        assertEquals(
            expected = 1,
            actual = activity.recreations,
        )
        assertEquals(
            expected = "es",
            actual = getNextScreenLanguageTag(),
        )
    }

    @Test
    fun `GIVEN a language chosen before WHEN it is applied again THEN the screens stay`() {
        // Given
        prepareScenario(storedLanguage = Language.PORTUGUESE_BRAZIL)

        // When
        activity.applyAppLanguageLocale(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(
            expected = 0,
            actual = activity.recreations,
        )
    }

    @Test
    fun `GIVEN the first language just picked WHEN its echo applies it again THEN the screens are recreated once`() {
        // Given
        prepareScenario(storedLanguage = null)
        activity.applyAppLanguageLocale(Language.PORTUGUESE_BRAZIL)

        // When
        activity.applyAppLanguageLocale(Language.PORTUGUESE_BRAZIL)

        // Then
        assertEquals(
            expected = 1,
            actual = activity.recreations,
        )
    }

    private fun getNextScreenLanguageTag(): String = RuntimeEnvironment
        .getApplication()
        .withAppLanguage()
        .resources
        .configuration
        .locales[0]
        .toLanguageTag()

    private fun prepareScenario(storedLanguage: Language?) {
        storedLanguage?.let(RuntimeEnvironment.getApplication()::applyAppLanguageLocale)
        activity = Robolectric.buildActivity(RecreationCountingActivity::class.java).setup().get()
    }
}

internal class RecreationCountingActivity : ComponentActivity() {
    var recreations = 0
        private set

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withAppLanguage())
    }

    override fun recreate() {
        recreations++
    }
}
