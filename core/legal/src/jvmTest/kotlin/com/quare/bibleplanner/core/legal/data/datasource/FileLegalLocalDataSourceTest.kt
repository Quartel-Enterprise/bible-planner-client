package com.quare.bibleplanner.core.legal.data.datasource

import com.quare.bibleplanner.core.legal.data.dto.SavedLegalTextDto
import com.quare.bibleplanner.core.legal.data.model.LegalTextDirectory
import com.quare.bibleplanner.core.legal.data.model.LegalTextKey
import com.quare.bibleplanner.core.model.legal.LegalPage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class FileLegalLocalDataSourceTest {
    private val englishPrivacy = LegalTextKey(
        page = LegalPage.PRIVACY_POLICY,
        languageCode = "en",
    )
    private val spanishPrivacy = englishPrivacy.copy(languageCode = "es")
    private val englishTerms = englishPrivacy.copy(page = LegalPage.TERMS_OF_SERVICE)
    private lateinit var root: File
    private lateinit var directory: File
    private lateinit var dataSource: FileLegalLocalDataSource

    @BeforeTest
    fun setUp() {
        root = Files.createTempDirectory("legal_texts").toFile()
        // Not created here: the first text saved on a device finds no folder yet.
        directory = File(root, "app/legal")
    }

    @AfterTest
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun `GIVEN a device that saved nothing WHEN reading a text THEN there is none`() = runTest {
        // Given
        prepareScenario()

        // When
        val saved = dataSource.getText(englishPrivacy)

        // Then
        assertNull(saved)
    }

    @Test
    fun `GIVEN a text saved before the app closed WHEN the next launch reads it THEN it is the same`() = runTest {
        // Given
        val text = savedText("Política de Privacidade 🚀")
        createDataSource().saveText(
            key = englishPrivacy,
            text = text,
        )
        prepareScenario()

        // When
        val saved = dataSource.getText(englishPrivacy)

        // Then
        assertEquals(text, saved)
    }

    @Test
    fun `GIVEN a text without an ETag WHEN the next launch reads it THEN it is the same`() = runTest {
        // Given
        val text = savedText("Privacy").copy(etag = null)
        createDataSource().saveText(
            key = englishPrivacy,
            text = text,
        )
        prepareScenario()

        // When
        val saved = dataSource.getText(englishPrivacy)

        // Then
        assertEquals(text, saved)
    }

    @Test
    fun `GIVEN a saved text WHEN a newer one is saved THEN the next launch reads the newer one`() = runTest {
        // Given
        prepareScenario()
        dataSource.saveText(
            key = englishPrivacy,
            text = savedText("Old"),
        )

        // When
        dataSource.saveText(
            key = englishPrivacy,
            text = savedText("New"),
        )

        // Then
        assertEquals("New", createDataSource().getText(englishPrivacy)?.markdown)
    }

    @Test
    fun `GIVEN texts of other pages and languages WHEN the next launch reads them THEN each keeps its own`() = runTest {
        // Given
        val texts = mapOf(
            englishPrivacy to savedText("Privacy"),
            spanishPrivacy to savedText("Privacidad"),
            englishTerms to savedText("Terms"),
        )
        val previousLaunch = createDataSource()
        texts.forEach { (key, text) ->
            previousLaunch.saveText(
                key = key,
                text = text,
            )
        }
        prepareScenario()

        // When
        val saved = texts.keys.associateWith { dataSource.getText(it) }

        // Then
        assertEquals<Map<LegalTextKey, SavedLegalTextDto?>>(texts, saved)
    }

    @Test
    fun `GIVEN a text on the device WHEN observing it THEN emits it at once`() = runTest {
        // Given
        createDataSource().saveText(
            key = englishPrivacy,
            text = savedText("Privacy"),
        )
        prepareScenario()

        // When
        val saved = dataSource.observeText(englishPrivacy).first()

        // Then
        assertEquals("Privacy", saved?.markdown)
    }

    @Test
    fun `GIVEN an observed text WHEN a newer one is saved THEN emits none then the newer one`() = runTest {
        // Given
        prepareScenario()
        val emitted = mutableListOf<String?>()
        backgroundScope.launch { dataSource.observeText(englishPrivacy).collect { emitted += it?.markdown } }
        runCurrent()

        // When
        dataSource.saveText(
            key = englishPrivacy,
            text = savedText("Privacy"),
        )
        runCurrent()

        // Then
        assertEquals(listOf(null, "Privacy"), emitted)
    }

    @Test
    fun `GIVEN an observed text WHEN another one is saved THEN emits nothing more`() = runTest {
        // Given
        prepareScenario()
        val emitted = mutableListOf<String?>()
        backgroundScope.launch { dataSource.observeText(englishPrivacy).collect { emitted += it?.markdown } }
        runCurrent()

        // When
        dataSource.saveText(
            key = englishTerms,
            text = savedText("Terms"),
        )
        runCurrent()

        // Then
        assertEquals(listOf<String?>(null), emitted)
    }

    @Test
    fun `GIVEN a file cut at every length WHEN reading it THEN it counts as nothing saved`() = runTest {
        // Given
        createDataSource().saveText(
            key = englishPrivacy,
            text = savedText("Privacy"),
        )
        val file = savedFile()
        val whole = file.readText()

        // When
        val read = whole.indices.map { length ->
            file.writeText(whole.take(length))
            createDataSource().getText(englishPrivacy)
        }

        // Then
        assertEquals(emptyList(), read.filterNotNull())
    }

    @Test
    fun `GIVEN a corrupted file WHEN observing it THEN emits null`() = runTest {
        // Given
        createDataSource().saveText(
            key = englishPrivacy,
            text = savedText("Privacy"),
        )
        savedFile().writeBytes(byteArrayOf(0, -1, 7, -128, 42))
        prepareScenario()

        // When
        val saved = dataSource.observeText(englishPrivacy).first()

        // Then
        assertNull(saved)
    }

    @Test
    fun `GIVEN a corrupted file WHEN a new text is saved THEN the next launch reads the new one`() = runTest {
        // Given
        createDataSource().saveText(
            key = englishPrivacy,
            text = savedText("Old"),
        )
        savedFile().writeText("{\"markdown\":")
        prepareScenario()

        // When
        dataSource.saveText(
            key = englishPrivacy,
            text = savedText("New"),
        )

        // Then
        assertEquals("New", createDataSource().getText(englishPrivacy)?.markdown)
    }

    @Test
    fun `GIVEN a folder that can not be written WHEN saving THEN the text is still readable in this launch`() =
        runTest {
            // Given
            File(root, "app").writeText("a file where the folder should go")
            prepareScenario()

            // When
            dataSource.saveText(
                key = englishPrivacy,
                text = savedText("Privacy"),
            )

            // Then
            assertEquals("Privacy", dataSource.getText(englishPrivacy)?.markdown)
        }

    @Test
    fun `GIVEN a platform without a directory WHEN saving THEN keeps the text in memory only`() = runTest {
        // Given
        prepareScenario(hasDirectory = false)

        // When
        dataSource.saveText(
            key = englishPrivacy,
            text = savedText("Privacy"),
        )

        // Then
        assertEquals("Privacy", dataSource.observeText(englishPrivacy).first()?.markdown)
        assertEquals(emptyList(), root.list().orEmpty().toList())
    }

    @Test
    fun `GIVEN a platform without a directory WHEN reading a text THEN there is none`() = runTest {
        // Given
        prepareScenario(hasDirectory = false)

        // When
        val saved = dataSource.getText(englishPrivacy)

        // Then
        assertNull(saved)
    }

    private fun savedFile(): File = directory.listFiles().orEmpty().single()

    private fun savedText(markdown: String): SavedLegalTextDto = SavedLegalTextDto(
        markdown = markdown,
        languageCode = "en",
        etag = "\"etag of $markdown\"",
        checkedAt = 1_766_000_000_000L,
    )

    // Each one starts with no text in memory, as a launch of the app does.
    private fun TestScope.createDataSource(hasDirectory: Boolean = true): FileLegalLocalDataSource =
        FileLegalLocalDataSource(
            directory = LegalTextDirectory(Path(directory.path).takeIf { hasDirectory }),
            dispatcher = StandardTestDispatcher(testScheduler),
        )

    private fun TestScope.prepareScenario(hasDirectory: Boolean = true) {
        dataSource = createDataSource(hasDirectory)
    }
}
