package com.quare.bibleplanner.core.provider.koin

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/*
 * Why: Koin on the web keys a type by its simple name, and the graph test can't load what only the web binds. So no two
 * types of the sources the web compiles may share a name, bound or not: one line of a module would bind them.
 * build.gradle.kts names the folders, and declares their sources as inputs of the test.
 */
internal class WebTypeNamesTest {
    private val repositoryRoot = File(readProperty("webTypeNames.root"))
    private val moduleFolders = readProperty("webTypeNames.folders").split(",")
    private val webSourceSets = readProperty("webTypeNames.sourceSets").split(",")
    private val packageDeclaration = Regex(
        pattern = """^package\s+(\S+)""",
        option = RegexOption.MULTILINE,
    )

    // Why: only top-level declarations, which start their line; a nested one is named by its outer type too often.
    private val typeDeclaration = Regex(
        pattern = """^(?:@\S+\s+)*(?:(?:public|internal|private|expect|actual|external|abstract|open|sealed|""" +
            """data|value|enum|annotation|fun)\s+)*(?:class|interface|object)\s+(\w+)""",
        option = RegexOption.MULTILINE,
    )

    @Test
    fun `GIVEN the sources the web compiles WHEN naming their types THEN no two share a simple name`() {
        // Given
        val sources = moduleFolders.flatMap(::findWebSources)

        // When
        val collisions = sources
            .flatMap(::findTypeNames)
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second },
            ).mapValues { (_, qualifiedNames) -> qualifiedNames.toSet() }
            .filterValues { it.size > 1 }

        // Then
        assertTrue(
            actual = sources.isNotEmpty(),
            message = "No source found under ${repositoryRoot.canonicalPath}",
        )
        assertEquals(
            expected = emptyMap(),
            actual = collisions,
            message = "Koin can't tell two types of one name apart on the web: rename one of each pair",
        )
    }

    private fun readProperty(name: String): String = requireNotNull(System.getProperty(name)) {
        "$name is set by the jvmTest task: run the test with Gradle"
    }

    private fun findWebSources(folder: String): List<File> = repositoryRoot
        .resolve(folder)
        .walkTopDown()
        .onEnter { it.name != "build" }
        .filter { file -> file.extension == "kt" && webSourceSets.any { "/src/$it/" in file.invariantSeparatorsPath } }
        .toList()

    private fun findTypeNames(source: File): List<Pair<String, String>> {
        val text = source.readText()
        val packageName = packageDeclaration
            .find(text)
            ?.groupValues
            ?.get(1)
            .orEmpty()
        return typeDeclaration
            .findAll(text)
            .map { match -> match.groupValues[1] to "$packageName.${match.groupValues[1]}" }
            .toList()
    }
}
