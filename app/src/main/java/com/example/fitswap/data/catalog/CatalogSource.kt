package com.example.fitswap.data.catalog

import android.content.res.AssetManager

/** Origen del catálogo. Separado de [com.example.fitswap.data.local.CatalogSeeder] para poder
 * sembrar con datos de prueba sin tocar los assets reales. */
interface CatalogSource {
    /** Versión entera del catálogo (lectura barata: se consulta en cada arranque). */
    fun version(): Int

    /** Parsea y traduce el catálogo completo; solo se llama cuando la versión cambió. */
    fun load(): CatalogData
}

/** Lee los JSON de `assets/catalog/` (ver `rutina/tools/build_app_assets.py`). */
class AssetCatalogSource(private val assets: AssetManager) : CatalogSource {

    private fun read(name: String): String =
        assets.open("$DIR/$name").bufferedReader(Charsets.UTF_8).use { it.readText() }

    override fun version(): Int = CatalogParser.parseVersion(read("catalog-version.json"))

    override fun load(): CatalogData = CatalogParser.parse(
        version = version(),
        musclesJson = read("muscles.json"),
        exercisesJson = read("exercises.json"),
        routineJson = read("routine-ppl-x2.json"),
    )

    private companion object {
        const val DIR = "catalog"
    }
}
