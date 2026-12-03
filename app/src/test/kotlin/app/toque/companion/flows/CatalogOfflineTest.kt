package app.toque.companion.flows

import app.toque.companion.link.MemoryLinkStore
import app.toque.companion.link.PairedRobot
import app.toque.companion.link.RobotLink
import app.toque.companion.ui.screens.FicheState
import app.toque.companion.ui.screens.RecettesState
import app.toque.core.companion.CatalogChipWire
import app.toque.core.companion.IngredientGroupWire
import app.toque.core.companion.IngredientWire
import app.toque.core.companion.RecipeDetail
import app.toque.core.companion.RecipeSummary
import app.toque.core.companion.StepWire
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class CatalogOfflineTest {
    @Test fun cachedListAndSheetAreRenderedWhenTheRobotIsUnreachable() {
        val dir = Files.createTempDirectory("toque-catalog-offline").toFile()
        val cache = CatalogCache(dir)
        val robotId = "a1b2c3d4e5f6"
        cache.saveSummaries(robotId, listOf(
            RecipeSummary("soupe", "Soupe", "Soupes", 35, false, false, true, 2, 0.0),
            RecipeSummary("web-231137", "Fondue de poireau", "Garnitures", 30, false, false, true, 6, 4.4)
        ))
        cache.saveFilters(robotId, listOf(CatalogChipWire("all")))
        cache.saveDetail(robotId, RecipeDetail(id = "soupe", title = "Soupe", category = "Soupes",
            servings = 4, baseServings = 4, minServings = 2, maxServings = 8, totalMinutes = 35,
            difficulty = 1, hasImage = true, language = "fr",
            ingredients = listOf(IngredientGroupWire("", listOf(IngredientWire("250", "g", "potimarron")))),
            steps = listOf(StepWire(0, "Couper le potimarron."))))

        val paired = PairedRobot("127.0.0.1", 8088, "token", "phone", robotId, "Monsieur Cuisine", 0L, "qr")
        val store = MemoryLinkStore(paired)
        val offline = RobotLink(store, post = { it.run() }, ownIpv4 = { null })

        var list = RecettesState()
        var fiche: FicheState? = null
        val nav = FakeNav()
        val schedule: Scheduler = { _, r -> r.run(); {} }
        val flow = CatalogFlow(offline, nav, { list = it }, { fiche = it }, {}, schedule, cache = cache)

        offline.follow("test")
        flow.ensureLoaded()

        assertEquals(2, list.items.size)
        assertTrue(list.items.any { it.title == "Fondue de poireau" })
        assertFalse(list.stale)

        flow.search("poireau")
        assertEquals(1, list.items.size)
        assertEquals("Fondue de poireau", list.items[0].title)
        assertFalse(flow.list.loading)
        assertFalse(flow.list.stale)

        flow.openRecipe("soupe")
        assertEquals("Soupe", fiche?.title)
        assertFalse(fiche?.loading == true)
        assertEquals("potimarron", fiche?.ingredients?.single()?.name)
        assertEquals("Couper le potimarron.", fiche?.steps?.single()?.text)

        flow.openRecipe("web-231137")
        assertFalse(fiche?.loading == true)
        assertTrue(!fiche?.error.isNullOrBlank())

        offline.close()
        dir.deleteRecursively()
    }
}
