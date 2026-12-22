package com.quare.bibleplanner.core.provider.room.db

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.io.File
import kotlin.io.path.createTempDirectory

// A database file of an old version, with its rows, opened by the current app, which migrates it on the first query.
internal class MigrationTestDatabase(
    private val version: Int,
    insertRows: (SQLiteConnection) -> Unit,
) {
    private val directory = createTempDirectory("migration-from-$version").toFile()
    private val file = File(directory, "version$version.db").also { file ->
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        createStatements().forEach(connection::execSQL)
        insertRows(connection)
        connection.execSQL("PRAGMA user_version = $version")
        connection.close()
    }

    val database: AppDatabase = Room
        .databaseBuilder<AppDatabase>(name = file.absolutePath)
        .setDriver(BundledSQLiteDriver())
        .build()

    fun close() {
        database.close()
        directory.deleteRecursively()
    }

    /*
     * The tables and indices of the exported schema, then Room's own setup queries. Gradle runs the tests from the
     * module's folder. Read with a regex because no JSON library is on this test classpath.
     */
    private fun createStatements(): List<String> {
        val schema = File("$SCHEMAS_PATH/$version.json").readText()
        var tableName = ""
        val createStatements = Regex("\"(tableName|createSql)\": \"([^\"]*)\"").findAll(schema).mapNotNull { match ->
            val (key, value) = match.destructured
            if (key == "tableName") {
                tableName = value
                null
            } else {
                value.replace(
                    oldValue = "\${TABLE_NAME}",
                    newValue = tableName,
                )
            }
        }
        val setupQueries = Regex("\"([^\"]+)\"")
            .findAll(schema.substringAfter("\"setupQueries\":"))
            .map { it.groupValues[1] }
        return createStatements.toList() + setupQueries
    }

    private companion object {
        const val SCHEMAS_PATH = "schemas/com.quare.bibleplanner.core.provider.room.db.AppDatabase"
    }
}
