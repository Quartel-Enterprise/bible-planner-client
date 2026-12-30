package com.quare.bibleplanner.core.provider.room.db

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/*
 * Why: KSP takes an option the processor doesn't know without a word, so a Room release that renames or drops
 * room.validationSplitSize would put every table back in one function, and the build would only fail months later, on
 * the table that takes it over the JVM's method size limit. This fails on the version bump instead.
 */
internal class SchemaValidationSplitTest {
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN the generated database WHEN listing the functions of its schema check THEN it is split in parts`() {
        // Given
        val openDelegate = database.javaClass
            .getDeclaredMethod(CREATE_OPEN_DELEGATE)
            .apply { isAccessible = true }
            .invoke(database)

        // When
        val parts = openDelegate.javaClass.declaredMethods
            .map { method -> method.name }
            .filter { name -> name.startsWith(VALIDATE_SCHEMA) }
            .toSet()

        // Then
        assertTrue(
            actual = parts.size > 1,
            message = "The schema check is one function again ($parts): room.validationSplitSize no longer applies",
        )
    }

    private companion object {
        const val CREATE_OPEN_DELEGATE = "createOpenDelegate"
        const val VALIDATE_SCHEMA = "onValidateSchema"
    }
}
