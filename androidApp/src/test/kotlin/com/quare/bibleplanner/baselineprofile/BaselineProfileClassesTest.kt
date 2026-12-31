package com.quare.bibleplanner.baselineprofile

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/*
 * Why: a rule that names a class that no longer exists is skipped without a word when the profile is compiled, so a
 * class that moves to another package stops being compiled ahead of time until someone happens to notice. The app's
 * classes are on this test's classpath, so the profile is checked without a build of its own: the debug variant's,
 * the only one with unit tests, which holds the same app classes as the release build the profile describes as long
 * as no module has code of its own for one build type. When this fails, rewrite the descriptor of a class that moved,
 * delete the rules of one that is gone, or generate the profile again (docs/performance.md).
 *
 * It looks at classes, not at the methods a rule names: a method that changes its parameters between two generations
 * is what the next generation is for, and a failure for each one would ask for a hand edit of the profile in every
 * change to the code a journey runs.
 */
internal class BaselineProfileClassesTest {
    // Why: a rule names classes as descriptors (Lcom/quare/bibleplanner/Foo;), its own and those of a method's
    // signature. The second root is the classes the build generates for the bundled strings and files.
    private val appClassDescriptor = Regex("L((?:com/quare/)?bibleplanner/[^;]+);")

    // Why: what the compilers name by themselves, after the class it is written in: a lambda or an anonymous class,
    // numbered in order (Outer$load$1, or Outer$$ExternalSyntheticLambda0, which D8 writes and no class file holds),
    // an interface's default methods (Outer$-CC, D8's too) and the table of a `when` (Outer$WhenMappings).
    private val compilerNamedPart = Regex("""[$]([$]ExternalSynthetic|\d|-CC|WhenMappings|EntriesMappings)""")

    // Why: this test's own classes are on the classpath too, and none of them is in the app.
    private val testClassesLocation = javaClass.protectionDomain.codeSource.location
        .toString()

    @Test
    fun `GIVEN the baseline profile WHEN looking for the app classes it names THEN all of them exist`() {
        // Given
        val profileName = "baseline-prof.txt"

        // When
        val missing = findMissingAppClasses(profileName)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = missing,
            message = MISSING_CLASSES_MESSAGE,
        )
    }

    @Test
    fun `GIVEN the startup profile WHEN looking for the app classes it names THEN all of them exist`() {
        // Given
        val profileName = "startup-prof.txt"

        // When
        val missing = findMissingAppClasses(profileName)

        // Then
        assertEquals(
            expected = emptyList(),
            actual = missing,
            message = MISSING_CLASSES_MESSAGE,
        )
    }

    private fun findMissingAppClasses(profileName: String): List<String> {
        val appClasses = File("$PROFILES_DIRECTORY/$profileName").useLines { rules ->
            rules
                .flatMap { rule -> appClassDescriptor.findAll(rule) }
                .map { descriptor -> descriptor.groupValues[1] }
                .toSortedSet()
        }
        check(appClasses.isNotEmpty()) { "$profileName names no app class: the descriptor's pattern no longer fits" }
        return appClasses.filterNot(::isOnClasspath)
    }

    /*
     * Why: an edit that only shifts a lambda's number would fail here for a rule the next generation fixes anyway. So
     * a class the compilers named counts as there when a class it is written in is, and any other one, a nested
     * class or a serializer included, has to be there itself: what is left to fail is a class that moved, was renamed
     * or is gone. A name can't tell a nested class from the function a lambda is written in (Outer$Nested$1,
     * OuterKt$Load$1), so a lambda of a nested class that is gone still passes. The nested class's own rule, which
     * the profile holds whenever it holds one of its lambdas, is what fails.
     */
    private fun isOnClasspath(className: String): Boolean = if (compilerNamedPart.containsMatchIn(className)) {
        generateSequence(className) { name ->
            name
                .substringBeforeLast(
                    delimiter = '$',
                    missingDelimiterValue = "",
                ).ifEmpty { null }
        }.any(::hasAppClassFile)
    } else {
        hasAppClassFile(className)
    }

    private fun hasAppClassFile(className: String): Boolean {
        val classFile = javaClass.getResource("/$className.class")
        return classFile != null && !classFile.toString().startsWith(testClassesLocation)
    }

    private companion object {
        // Why: Gradle runs a module's unit tests from the module's folder.
        const val PROFILES_DIRECTORY = "src/main/generated/baselineProfiles"
        const val MISSING_CLASSES_MESSAGE =
            "The baseline profile names app classes that are not in the app. In both files, rewrite the descriptor " +
                "of each one that moved, or delete the rules of each one that is gone, and those of the lambdas " +
                "written in it (Outer\$Nested\$1): see docs/performance.md."
    }
}
