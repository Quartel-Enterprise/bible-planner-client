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
    private val sharedSourceSets = listOf("commonMain")
    private val packageDeclaration = Regex(
        pattern = """^package\s+(\S+)""",
        option = RegexOption.MULTILINE,
    )

    private val declaration =
        """(?:@[\w.:]+(?:\([^)\n]*\))?\s+)*(?:(?:public|internal|private|expect|actual|external|abstract|open|""" +
            """final|sealed|inner|companion|data|value|inline|enum|annotation|fun)\s+)*(?:class|interface|object)\s+(\w+)"""

    // Why: in what other platforms share, only top-level declarations, which start their line: nested states and events
    // repeat names all over it. What only the web compiles has none repeated, so its nested types count as well.
    private val topLevelDeclaration = Regex(
        pattern = "^$declaration",
        option = RegexOption.MULTILINE,
    )
    private val anyDeclaration = Regex(
        pattern = """^([ \t]*)$declaration""",
        option = RegexOption.MULTILINE,
    )

    @Test
    fun `GIVEN the sources the web compiles WHEN naming their types THEN no two share a simple name`() {
        // Given
        val sources = moduleFolders.flatMap(::findWebSources)

        // When
        val collisions = sources
            .flatMap(::findTypeNames)
            .findCollisions()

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
        .onEnter { it.name != "build" && !it.isTestingModule() }
        .filter { file -> file.extension == "kt" && webSourceSets.any { "/src/$it/" in file.invariantSeparatorsPath } }
        .toList()

    // Why: a :testing module's fakes reach no app. Its sources are the folder that holds src, unlike a package.
    private fun File.isTestingModule(): Boolean = name == "testing" && resolve("src").isDirectory

    // Why: a nested type is another one wherever it is declared, while an expect and its actual share a name. Two
    // top-level types of one name in one package don't compile, private ones neither.
    private fun findTypeNames(source: File): List<Pair<String, String>> {
        val text = source.readText()
        val packageName = packageDeclaration
            .find(text)
            ?.groupValues
            ?.get(1)
            .orEmpty()
        val isWebOnly = sharedSourceSets.none { "/src/$it/" in source.invariantSeparatorsPath }
        if (!isWebOnly) {
            return topLevelDeclaration
                .findAll(text)
                .map { match ->
                    val (name) = match.destructured
                    name to "$packageName.$name"
                }.toList()
        }
        return anyDeclaration
            .findAll(text)
            .map { match ->
                val (indent, name) = match.destructured
                val qualifiedName = "$packageName.$name"
                name to if (indent.isEmpty()) qualifiedName else "$qualifiedName in ${source.path}:${match.range.first}"
            }.toList()
    }
}
