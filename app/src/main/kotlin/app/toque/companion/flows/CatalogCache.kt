package app.toque.companion.flows

import app.toque.core.companion.CatalogChipWire
import app.toque.core.companion.RecipeDetail
import app.toque.core.companion.RecipeSummary
import app.toque.core.json.Json
import java.io.File

/** Cache durable du catalogue, isolé par robot appairé. */
class CatalogCache(private val dir: File) {
    private fun file(name: String) = File(dir, name)

    fun loadSummaries(robotId: String): List<RecipeSummary> = synchronized(this) {
        val f = file("${safe(robotId)}-summaries.json")
        if (!f.isFile) return@synchronized emptyList()
        try {
            val m = Json.parse(f.readText(Charsets.UTF_8)) as Map<*, *>
            @Suppress("UNCHECKED_CAST")
            val items = m["items"] as? List<Map<String, Any?>> ?: emptyList()
            items.map { RecipeSummary.fromMap(it) }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun saveSummaries(robotId: String, summaries: List<RecipeSummary>, total: Int? = null) = synchronized(this) {
        dir.mkdirs()
        val f = file("${safe(robotId)}-summaries.json")
        val tmp = File(f.path + ".tmp")
        tmp.writeText(Json.write(linkedMapOf<String, Any?>("items" to summaries.map { it.toMap() }).apply {
            if (total != null) put("total", total)
        }), Charsets.UTF_8)
        replace(tmp, f)
    }

    fun loadTotal(robotId: String): Int? = synchronized(this) {
        val f = file("${safe(robotId)}-summaries.json")
        if (!f.isFile) return@synchronized null
        try {
            val m = Json.parse(f.readText(Charsets.UTF_8)) as Map<*, *>
            (m["total"] as? Number)?.toInt()?.takeIf { it >= 0 }
        } catch (_: Throwable) {
            null
        }
    }

    fun loadFilters(robotId: String): List<CatalogChipWire>? = synchronized(this) {
        val f = file("${safe(robotId)}-filters.json")
        if (!f.isFile) return@synchronized null
        try {
            val list = Json.parse(f.readText(Charsets.UTF_8)) as List<*>
            @Suppress("UNCHECKED_CAST")
            list.mapNotNull { m -> (m as? Map<String, Any?>)?.let(CatalogChipWire::fromMap) }
        } catch (_: Throwable) {
            null
        }
    }

    fun saveFilters(robotId: String, filters: List<CatalogChipWire>) = synchronized(this) {
        dir.mkdirs()
        val f = file("${safe(robotId)}-filters.json")
        val tmp = File(f.path + ".tmp")
        tmp.writeText(Json.write(filters.map { it.toMap() }), Charsets.UTF_8)
        replace(tmp, f)
    }

    fun loadDetail(robotId: String, id: String): RecipeDetail? = synchronized(this) {
        val f = file("${safe(robotId)}-${safe(id)}-detail.json")
        if (!f.isFile) return@synchronized null
        try {
            @Suppress("UNCHECKED_CAST")
            RecipeDetail.fromMap(Json.parse(f.readText(Charsets.UTF_8)) as Map<String, Any?>)
        } catch (_: Throwable) {
            null
        }
    }

    fun hasDetail(robotId: String, id: String): Boolean = synchronized(this) {
        val f = file("${safe(robotId)}-${safe(id)}-detail.json")
        f.isFile && f.length() > 0
    }

    /** Nombre de recettes avec une fiche complète réellement disponible hors ligne. */
    fun detailCount(robotId: String): Int = synchronized(this) {
        val prefix = "${safe(robotId)}-"
        dir.listFiles()?.count { it.isFile && it.name.startsWith(prefix) && it.name.endsWith("-detail.json") } ?: 0
    }

    fun saveDetail(robotId: String, detail: RecipeDetail) = synchronized(this) {
        dir.mkdirs()
        val f = file("${safe(robotId)}-${safe(detail.id)}-detail.json")
        val tmp = File(f.path + ".tmp")
        tmp.writeText(Json.write(detail.toMap()), Charsets.UTF_8)
        replace(tmp, f)
    }

    private fun safe(value: String): String = value.map { c ->
        if (c.isLetterOrDigit() || c in ".-_") c else '_'
    }.joinToString("").take(120).ifBlank { "cache" }

    private fun replace(tmp: File, target: File) {
        if (!tmp.renameTo(target)) {
            target.delete()
            if (!tmp.renameTo(target)) throw java.io.IOException("remplacement impossible : $target")
        }
    }
}
