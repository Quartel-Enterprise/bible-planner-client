package com.quare.bibleplanner.baselineprofile

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/*
 * Why: a rule that names a class that no longer exists is skipped without a word when the profile is compiled, so a
 * class that moves to another package stops being compiled ahead of time until someone happens to notice. The app's
 * classes are on this test's classpath, so the profile is checked without a build of its own. When this fails, rewrite
 * the descriptor of a class that moved, delete the rules of one that is gone, or generate the profile again
 * (docs/performance.md).
 */
internal class BaselineProfileClassesTest {
    // Why: a rule names classes as descriptors (Lcom/quare/bibleplanner/Foo;), its own and those of a method's
    // signature. The second root is the classes the build generates for the bundled strings and files.
    private val appClassDescriptor = Regex("L((?:com/quare/)?bibleplanner/[^;]+);")

    // Why: what the compilers name by themselves, after the class it is written in: a lambda or an anonymous class,
    // numbered in order (Outer$load$1, or Outer$$ExternalSyntheticLambda0, which D8 writes and no class file holds),
    // an interface's default methods (Outer$-CC, D8's too) and the table of a `when` (Outer$WhenMappings).
    private val compilerNamedPart = Regex("""\$(\$|\d|-CC|WhenMappings|EntriesMappings)""")

    @Test
    fun `GIVEN the baseline profile WHEN looking for the app classes it names THEN all of them exist`() {
        // Given
        val appClasses = readAppClasses("baseline-prof.txt")

        // When
        val missing = appClasses.filterNot(::isOnClasspath)

        // Then
        assertTrue(appClasses.isNotEmpty())
        assertEquals(emptyList(), missing)
    }

    @Test
    fun `GIVEN the startup profile WHEN looking for the app classes it names THEN all of them exist`() {
        // Given
        val appClasses = readAppClasses("startup-prof.txt")

        // When
        val missing = appClasses.filterNot(::isOnClasspath)

        // Then
        assertTrue(appClasses.isNotEmpty())
        assertEquals(emptyList(), missing)
    }

    private fun readAppClasses(profileName: String): List<String> =
        File("$PROFILES_DIRECTORY/$profileName").useLines { rules ->
            rules
                .flatMap { rule -> appClassDescriptor.findAll(rule) }
                .map { descriptor -> descriptor.groupValues[1] }
                .toSortedSet()
                .toList()
        }

    /*
     * Why: an edit that only shifts a lambda's number would fail here for a rule the next generation fixes anyway. So
     * a class the compilers named counts as there when a class it is written in is, and any other one, a nested
     * class included, has to be there itself: what is left to fail is a class that moved, was renamed or is gone.
     */
    private fun isOnClasspath(className: String): Boolean = if (compilerNamedPart.containsMatchIn(className)) {
        generateSequence(className) { name ->
            name
                .substringBeforeLast(
                    delimiter = '$',
                    missingDelimiterValue = "",
                ).ifEmpty { null }
        }.any(::hasClassFile)
    } else {
        hasClassFile(className)
    }

    private fun hasClassFile(className: String): Boolean = javaClass.getResource("/$className.class") != null

    private companion object {
        // Why: Gradle runs a module's unit tests from the module's folder.
        const val PROFILES_DIRECTORY = "src/main/generated/baselineProfiles"
    }
}
