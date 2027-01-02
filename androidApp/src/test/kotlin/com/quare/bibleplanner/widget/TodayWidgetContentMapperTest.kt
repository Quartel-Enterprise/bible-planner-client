package com.quare.bibleplanner.widget

import android.app.Application
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import com.quare.bibleplanner.core.utils.locale.Language
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/*
 * Why: the phone is in English, so a text in another language can only come from the one chosen in the app.
 */
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "en-rUS",
)
internal class TodayWidgetContentMapperTest {
    private val mapper = TodayWidgetContentMapper(RuntimeEnvironment.getApplication())
    private val readings = listOf(
        dueReading(PlanMode.New),
        dueReading(PlanMode.OnTrack),
        dueReading(PlanMode.Behind),
        upToDateReading(PlanMode.CaughtUp),
        upToDateReading(PlanMode.Ahead),
        TodayReadingModel.PlanDone(totalDays = 364),
    )

    @Test
    fun `GIVEN the first reading of the plan WHEN mapping it THEN says so in each language`() {
        // Given
        val reading = dueReading(PlanMode.New)

        // When
        val texts = getTextsByLanguage(reading)

        // Then
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to listOf(
                    "Your first reading",
                    "Genesis 49-50, Exodus 1",
                    "Day 10 of 364",
                ),
                Language.PORTUGUESE_BRAZIL to listOf(
                    "Sua primeira leitura",
                    "Gênesis 49-50, Êxodo 1",
                    "Dia 10 de 364",
                ),
                Language.SPANISH to listOf(
                    "Tu primera lectura",
                    "Génesis 49-50, Éxodo 1",
                    "Día 10 de 364",
                ),
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN the reading of today WHEN mapping it THEN says so in each language`() {
        // Given
        val reading = dueReading(PlanMode.OnTrack)

        // When
        val texts = getTextsByLanguage(reading)

        // Then
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to listOf(
                    "Today’s reading",
                    "Genesis 49-50, Exodus 1",
                    "Day 10 of 364",
                ),
                Language.PORTUGUESE_BRAZIL to listOf(
                    "Leitura de hoje",
                    "Gênesis 49-50, Êxodo 1",
                    "Dia 10 de 364",
                ),
                Language.SPANISH to listOf(
                    "Lectura de hoy",
                    "Génesis 49-50, Éxodo 1",
                    "Día 10 de 364",
                ),
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN an overdue reading WHEN mapping it THEN says so in each language`() {
        // Given
        val reading = dueReading(PlanMode.Behind)

        // When
        val texts = getTextsByLanguage(reading)

        // Then
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to listOf(
                    "Pick up where you left off",
                    "Genesis 49-50, Exodus 1",
                    "Day 10 of 364 · Overdue",
                ),
                Language.PORTUGUESE_BRAZIL to listOf(
                    "Continue de onde parou",
                    "Gênesis 49-50, Êxodo 1",
                    "Dia 10 de 364 · Atrasado",
                ),
                Language.SPANISH to listOf(
                    "Continúa donde lo dejaste",
                    "Génesis 49-50, Éxodo 1",
                    "Día 10 de 364 · Atrasado",
                ),
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN the reading of today done WHEN mapping it THEN shows the one of tomorrow in each language`() {
        // Given
        val reading = upToDateReading(PlanMode.CaughtUp)

        // When
        val texts = getTextsByLanguage(reading)

        // Then
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to listOf(
                    "You’re up to date",
                    "Genesis 49-50, Exodus 1",
                    "Tomorrow · Day 10",
                ),
                Language.PORTUGUESE_BRAZIL to listOf(
                    "Você está em dia",
                    "Gênesis 49-50, Êxodo 1",
                    "Amanhã · Dia 10",
                ),
                Language.SPANISH to listOf(
                    "Estás al día",
                    "Génesis 49-50, Éxodo 1",
                    "Mañana · Día 10",
                ),
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN days read ahead WHEN mapping them THEN shows the next reading in each language`() {
        // Given
        val reading = upToDateReading(PlanMode.Ahead)

        // When
        val texts = getTextsByLanguage(reading)

        // Then
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to listOf(
                    "You’re ahead",
                    "Genesis 49-50, Exodus 1",
                    "Next · Day 10",
                ),
                Language.PORTUGUESE_BRAZIL to listOf(
                    "Você está adiantado",
                    "Gênesis 49-50, Êxodo 1",
                    "Próxima · Dia 10",
                ),
                Language.SPANISH to listOf(
                    "Vas adelantado",
                    "Génesis 49-50, Éxodo 1",
                    "Próxima · Día 10",
                ),
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN a finished plan WHEN mapping it THEN shows the days read in each language`() {
        // Given
        val reading = TodayReadingModel.PlanDone(totalDays = 364)

        // When
        val texts = getTextsByLanguage(reading)

        // Then
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to listOf(
                    "Plan complete!",
                    "364 days read",
                    "",
                ),
                Language.PORTUGUESE_BRAZIL to listOf(
                    "Plano concluído!",
                    "364 dias lidos",
                    "",
                ),
                Language.SPANISH to listOf(
                    "¡Plan completado!",
                    "364 días leídos",
                    "",
                ),
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN a phone in Portuguese and the app in English WHEN mapping THEN the texts are in English`() {
        // Given
        RuntimeEnvironment.setQualifiers("pt-rBR")
        val reading = dueReading(PlanMode.OnTrack)

        // When
        val content = map(
            reading = reading,
            language = Language.ENGLISH,
        )

        // Then
        assertEquals(
            expected = listOf("Today’s reading", "Genesis 49-50, Exodus 1", "Day 10 of 364", "Mark as read"),
            actual = listOf(content.title, content.headline, content.detail, content.markAsReadText),
        )
    }

    @Test
    fun `GIVEN every language WHEN mapping THEN the button is in it`() {
        // Given
        val reading = dueReading(PlanMode.OnTrack)

        // When
        val buttonTexts = Language.entries.associateWith { language ->
            map(
                reading = reading,
                language = language,
            ).markAsReadText
        }

        // Then
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to "Mark as read",
                Language.PORTUGUESE_BRAZIL to "Marcar como lido",
                Language.SPANISH to "Marcar como leído",
            ),
            actual = buttonTexts,
        )
    }

    @Test
    fun `GIVEN every reading WHEN mapping THEN only a due one has a day to mark`() {
        // Given
        val language = Language.ENGLISH

        // When
        val daysToRead = readings.map { reading ->
            map(
                reading = reading,
                language = language,
            ).dayToRead
        }

        // Then
        assertEquals(
            expected = listOf(widgetDay, widgetDay, widgetDay, null, null, null),
            actual = daysToRead,
        )
    }

    @Test
    fun `GIVEN every reading WHEN mapping THEN keeps its state for the tap`() {
        // Given
        val language = Language.ENGLISH

        // When
        val states = readings.map { reading ->
            map(
                reading = reading,
                language = language,
            ).state
        }

        // Then
        assertEquals(
            expected = listOf(
                TodayReadingState.DUE,
                TodayReadingState.DUE,
                TodayReadingState.LATE,
                TodayReadingState.UP_TO_DATE,
                TodayReadingState.UP_TO_DATE,
                TodayReadingState.PLAN_DONE,
            ),
            actual = states,
        )
    }

    @Test
    fun `GIVEN a quarter of the plan read WHEN mapping THEN shows the progress as each language writes it`() {
        // Given
        val reading = dueReading(PlanMode.OnTrack)

        // When
        val contents = Language.entries.associateWith { language ->
            map(
                reading = reading,
                language = language,
            )
        }

        // Then
        assertEquals(
            expected = setOf(0.25f),
            actual = contents.values.map { content -> content.progress }.toSet(),
        )
        // Spanish puts a space that doesn't break before the sign.
        assertEquals(
            expected = mapOf(
                Language.ENGLISH to "25% of the plan",
                Language.PORTUGUESE_BRAZIL to "25% do plano",
                Language.SPANISH to "25\u00A0% del plan",
            ),
            actual = contents.mapValues { (_, content) -> content.progressText },
        )
    }

    @Test
    fun `GIVEN one day left of the plan WHEN mapping THEN shows less than all of it`() {
        // Given
        val lastDay = readingDay(
            reading = dueReading(PlanMode.OnTrack),
            planProgress = 363.0 / 364,
        )

        // When
        val content = mapper.map(
            day = lastDay,
            language = Language.ENGLISH,
        )

        // Then
        assertEquals(
            expected = "99% of the plan",
            actual = content.progressText,
        )
    }

    private fun getTextsByLanguage(reading: TodayReadingModel): Map<Language, List<String>> =
        Language.entries.associateWith { language ->
            val content = map(
                reading = reading,
                language = language,
            )
            listOf(content.title, content.headline, content.detail)
        }

    private fun map(
        reading: TodayReadingModel,
        language: Language,
    ): TodayWidgetContent = mapper.map(
        day = readingDay(
            reading = reading,
            planProgress = 0.25,
        ),
        language = language,
    )

    private fun upToDateReading(mode: PlanMode): TodayReadingModel = TodayReadingModel.UpToDate(
        mode = mode,
        nextDay = widgetDay,
        nextDayIndex = 10,
        totalDays = 364,
        nextPassages = widgetPassages,
        streakDays = 0,
    )
}
