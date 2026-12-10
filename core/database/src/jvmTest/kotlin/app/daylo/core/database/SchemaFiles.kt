package app.daylo.core.database

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Builds a database file the way an older app version left it, from that version's schema file
 * in schemas/ (tables, indices, search index triggers and Room's own table), with [fill] run on top.
 */
internal fun createDatabaseFromSchema(file: File, version: Int, fill: List<String> = emptyList()) {
    val schema = Json.parseToJsonElement(File("schemas/app.daylo.core.database.AppDatabase/$version.json").readText())
        .jsonObject.getValue("database").jsonObject
    BundledSQLiteDriver().open(file.absolutePath).apply {
        schema.getValue("entities").jsonArray.forEach { element ->
            val entity = element.jsonObject
            val table = entity.getValue("tableName").jsonPrimitive.content
            execSQL(entity.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            entity["indices"]?.jsonArray?.forEach { index ->
                execSQL(index.jsonObject.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", table))
            }
            entity["contentSyncTriggers"]?.jsonArray?.forEach { execSQL(it.jsonPrimitive.content) }
        }
        schema.getValue("setupQueries").jsonArray.forEach { execSQL(it.jsonPrimitive.content) }
        fill.forEach { execSQL(it) }
        execSQL("PRAGMA user_version = $version")
        close()
    }
}
