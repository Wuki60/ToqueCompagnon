package app.toque.companion.flows

import app.toque.core.companion.CatalogChipWire
import app.toque.core.companion.RecipeDetail
import app.toque.core.companion.RecipeSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class CatalogCacheTest {
    @Test fun summariesFiltersAndDetailsSurviveAReopen() {
        val dir = Files.createTempDirectory("toque-catalog-cache").toFile()
        val cache = CatalogCache(dir)
        val robot = "a1b2c3d4e5f6"
        val summaries = listOf(
            RecipeSummary("soupe", "Soupe", "Soupes", 35, false, false, true, 3, 0.0),
            RecipeSummary("gateau", "Gâteau", "Desserts", 50, true, true, false, 2, 4.5),
        )

        cache.saveSummaries(robot, summaries, total = 1723)
        cache.saveFilters(robot, listOf(CatalogChipWire("all"), CatalogChipWire("category", "Soupes")))
        val detail = RecipeDetail(id = "soupe", title = "Soupe", category = "Soupes", servings = 4,
            totalMinutes = 35, difficulty = 1, hasImage = true, language = "fr")
        cache.saveDetail(robot, detail)

        assertEquals(summaries, cache.loadSummaries(robot))
        assertEquals(1723, cache.loadTotal(robot))
        assertEquals(2, cache.loadFilters(robot)?.size)
        val cachedDetail = cache.loadDetail(robot, "soupe")
        assertNotNull(cachedDetail)
        assertEquals(detail, cachedDetail)
        assertTrue(cache.hasDetail(robot, "soupe"))
        assertEquals(1, cache.detailCount(robot))

        dir.deleteRecursively()
    }

    @Test fun corruptCacheNeverEscapes() {
        val dir = Files.createTempDirectory("toque-catalog-corrupt").toFile()
        val cache = CatalogCache(dir)
        dir.mkdirs()
        java.io.File(dir, "robot-summaries.json").writeText("not json")
        assertTrue(cache.loadSummaries("robot").isEmpty())
        dir.deleteRecursively()
    }
}
