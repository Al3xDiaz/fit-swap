package com.example.fitswap.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File
import java.lang.reflect.Proxy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Compara la migración 7→8 con los esquemas exportados por Room (`app/schemas/.../7.json` y
 * `8.json`): el SQL de [MIGRATION_7_8] debe producir exactamente la diferencia entre ambos. (No
 * ejecuta SQLite real: eso lo cubriría un `MigrationTestHelper` en androidTest.)
 */
class MigrationSchemaTest {

    private val dir = File("schemas/com.example.fitswap.data.local.FitSwapDatabase")

    private fun schema(version: Int): JsonObject =
        Json.parseToJsonElement(File(dir, "$version.json").readText(Charsets.UTF_8)).jsonObject.getValue("database").jsonObject

    private fun entities(version: Int): Map<String, JsonObject> =
        schema(version).getValue("entities").jsonArray.map { it.jsonObject }.associateBy { it.getValue("tableName").jsonPrimitive.content }

    private fun capturedSql(migration: androidx.room.migration.Migration): List<String> {
        val sql = mutableListOf<String>()
        val db = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL") sql += args!![0] as String
            null
        } as SupportSQLiteDatabase
        migration.migrate(db)
        return sql
    }

    @Test
    fun `la base esta en version 8 y las migraciones cubren 6 a 8`() {
        assertEquals(8, schema(8).getValue("version").jsonPrimitive.content.toInt())
        assertEquals(6 to 7, MIGRATION_6_7.startVersion to MIGRATION_6_7.endVersion)
        assertEquals(7 to 8, MIGRATION_7_8.startVersion to MIGRATION_7_8.endVersion)
    }

    @Test
    fun `el esquema 8 solo difiere del 7 en la columna mechanics de exercises`() {
        val v7 = entities(7)
        val v8 = entities(8)
        assertEquals(v7.keys, v8.keys)
        v7.keys.filter { it != "exercises" }.forEach { assertEquals("tabla $it cambió", v7.getValue(it), v8.getValue(it)) }

        val f7 = v7.getValue("exercises").getValue("fields").jsonArray
        val f8 = v8.getValue("exercises").getValue("fields").jsonArray
        assertEquals(f7.size + 1, f8.size)
        assertEquals(f7.toList(), f8.toList().dropLast(1))
        val mechanics = f8.last().jsonObject
        assertEquals("mechanics", mechanics.getValue("columnName").jsonPrimitive.content)
        assertEquals("TEXT", mechanics.getValue("affinity").jsonPrimitive.content)
        assertTrue("mechanics debe ser nullable", mechanics["notNull"]?.jsonPrimitive?.boolean != true)
        assertTrue("mechanics sin valor por defecto", mechanics["defaultValue"] == null)

        val create7 = v7.getValue("exercises").getValue("createSql").jsonPrimitive.content
        val create8 = v8.getValue("exercises").getValue("createSql").jsonPrimitive.content
        assertEquals(create7.replace(", PRIMARY KEY", ", `mechanics` TEXT, PRIMARY KEY"), create8)
    }

    @Test
    fun `MIGRATION_7_8 ejecuta exactamente el ALTER TABLE que describe el esquema 8`() {
        assertEquals(listOf("ALTER TABLE `exercises` ADD COLUMN `mechanics` TEXT"), capturedSql(MIGRATION_7_8))
    }
}
