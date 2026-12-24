package app.toque.companion

import android.app.Activity
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.EditText
import app.toque.companion.ui.ColourWheelView
import app.toque.companion.ui.ConfirmSheet
import app.toque.companion.ui.LiveActions
import app.toque.companion.ui.Route
import app.toque.companion.ui.Samples
import app.toque.companion.ui.Screens
import app.toque.companion.ui.Shell
import app.toque.companion.ui.Speak
import app.toque.companion.ui.Tab
import app.toque.companion.ui.Ui
import app.toque.companion.ui.screens.CoursesActions
import app.toque.companion.ui.screens.PauseCause
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/**
 * Lecteur d'écran (TalkBack, #174) : ce qu'il lirait sur chaque écran, dans l'ordre, d'après les nœuds
 * d'accessibilité qu'Android lui donne. Tout ce qui se touche a un nom et 48 dp, chaque écran dit le sien, une
 * feuille ouverte cache ce qui est dessous, une pesée se suit à l'oreille. La lecture entière est écrite dans
 * build/screenshots/talkback.txt.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-port-xhdpi")
class TalkBackTest {
    private lateinit var activity: Activity
    private lateinit var shell: Shell
    private lateinit var screens: Screens
    private val calls = ArrayList<String>()

    @Before fun setUp() {
        ColourWheelView.Ring.inline = true
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val c = ContextThemeWrapper(activity, R.style.Companion)
        Ui.init(c)
        CompanionLanguages.install(c, "fr")
        talkBack(true)
        shell = Shell(c)
        screens = Screens(c, object : LiveActions {}, shell, coursesActions = object : CoursesActions {
            override fun toggleItem(id: Long) { calls += "toggle $id" }
        })
        shell.screens = screens
        Samples.renderAll(screens)
        activity.setContentView(shell)
        idle()
    }

    private fun talkBack(on: Boolean) {
        val m = activity.getSystemService(AccessibilityManager::class.java)
        shadowOf(m).setEnabled(on)
        shadowOf(m).setTouchExplorationEnabled(on)
    }

    private fun idle(ms: Long = 50) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))

    private fun show(route: Route) {
        when {
            route == Route.APPAIRAGE -> shell.showPairing(true)
            route.tab == Tab.LIVE && route != Route.ETAPES -> { shell.select(Tab.LIVE); shell.showLive(route) }
            else -> shell.open(route)
        }
        shell.refresh()
        idle()
    }

    // ------------------------------------------------------------------ ce que TalkBack lirait

    private class Stop(val view: View, val text: String, val role: String, val actionable: Boolean)

    private fun important(v: View) = v.importantForAccessibility != View.IMPORTANT_FOR_ACCESSIBILITY_NO &&
        v.importantForAccessibility != View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS

    private fun node(v: View): AccessibilityNodeInfo = v.createAccessibilityNodeInfo()

    private fun own(n: AccessibilityNodeInfo): String = (n.contentDescription ?: n.text ?: "").toString().trim()

    /** Un arrêt à lui seul : il se touche, ou il est groupé. */
    private fun stops(n: AccessibilityNodeInfo) = n.isClickable || n.isLongClickable || n.isScreenReaderFocusable || (n.isFocusable && n.isEditable)

    /** Les textes de [v] et de ses enfants qui ne sont pas eux-mêmes des arrêts, comme TalkBack les enchaîne. */
    private fun gather(v: View): String {
        val mine = if (important(v)) own(node(v)) else ""
        if (mine.isNotEmpty() || v !is ViewGroup) return mine
        return (0 until v.childCount).map { v.getChildAt(it) }
            .filter { it.visibility == View.VISIBLE && it.importantForAccessibility != View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
            .filter { !(important(it) && node(it).isClickable) }
            .map { gather(it) }.filter { it.isNotEmpty() }.joinToString(", ")
    }

    private fun read(v: View, out: MutableList<Stop> = ArrayList(), inside: Boolean = false): List<Stop> {
        if (v.visibility != View.VISIBLE || v.importantForAccessibility == View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS) return out
        val n = node(v)
        val stop = important(v) && (stops(n) || (!inside && (v !is ViewGroup) && own(n).isNotEmpty()))
        if (stop) {
            val said = if (n.isEditable) listOfNotNull(n.text?.toString()?.takeIf { it.isNotEmpty() }, n.hintText?.toString()).distinct().joinToString(", ") else gather(v)
            val role = n.extras.getCharSequence("AccessibilityNodeInfo.roleDescription")?.toString()
                ?: when (n.className?.toString()?.substringAfterLast('.')) {
                    "Button" -> "bouton"; "RadioButton" -> "bouton radio"; "CheckBox" -> "case à cocher"; "Switch" -> "interrupteur"
                    "EditText" -> "champ"; "SeekBar" -> "curseur"; else -> if (n.isClickable) "à toucher" else ""
                }
            val state = listOfNotNull(if (n.isCheckable) (if (n.isChecked) "coché" else "non coché") else null, if (n.isSelected) "sélectionné" else null,
                if (!n.isEnabled) "désactivé" else null, if (n.isHeading) "titre" else null)
            if (said.isNotEmpty() || n.isClickable || n.isEditable)
                out += Stop(v, (listOf(said.plain()) + role + state).filter { it.isNotEmpty() }.joinToString(" | "), role, n.isClickable || n.isEditable)
        }
        if (v is ViewGroup) for (i in 0 until v.childCount) read(v.getChildAt(i), out, inside || stop)
        return out
    }

    private fun announced(): List<String> = shadowOf(activity.getSystemService(AccessibilityManager::class.java)).sentAccessibilityEvents
        .filter { it.eventType == AccessibilityEvent.TYPE_ANNOUNCEMENT }.map { it.text.joinToString(" ").plain() }

    /** Espaces insécables (Android en met entre un nombre et son unité) : comparés comme des espaces. */
    private fun CharSequence.plain() = toString().replace('\u00A0', ' ').replace('\u202F', ' ')

    private fun all(v: View, out: MutableList<View> = ArrayList()): List<View> {
        out += v
        if (v is ViewGroup) for (i in 0 until v.childCount) all(v.getChildAt(i), out)
        return out
    }

    // ------------------------------------------------------------------ essais

    /** Chaque écran : un nom, un nom pour tout ce qui se touche, 48 dp au moins, et jamais de champ sans nom. */
    @Test fun everyScreenCanBeReadAndTouched() {
        val out = StringBuilder()
        val problems = ArrayList<String>()
        for (route in Route.values()) {
            if (route != Route.APPAIRAGE) shell.showPairing(false)
            show(route)
            val screen = screens[route]
            if (screen.state == null) continue
            val title = screen.view.accessibilityPaneTitle?.toString()
            if (title.isNullOrBlank()) problems += "$route : l'écran ne dit pas son nom"
            out.append("\n=== $route — dit : « $title »\n")
            val stops = read(shell)
            for (s in stops) {
                out.append("  ").append(s.text).append('\n')
                if (!s.actionable) continue
                val said = s.text.substringBefore(" | ")
                if (said.isBlank() || s.text.startsWith(s.role)) problems += "$route : ${s.view.javaClass.simpleName} (${s.role}) sans nom"
                val min = Ui.dp(Ui.TOUCH) - 1
                // Coupée par le bord d'une zone qui défile : sa taille entière compte, c'est celle de la vue.
                if (s.view.height < min || s.view.width < min)
                    problems += "$route : « $said » fait ${(s.view.width / Ui.density).toInt()} × ${(s.view.height / Ui.density).toInt()} dp"
            }
            if (stops.none { it.text.contains("titre") }) problems += "$route : aucun titre"
        }
        File(System.getProperty("toque.screenshots") ?: "build/screenshots").apply { mkdirs() }.resolve("talkback.txt").writeText(out.toString())
        assertEquals(problems.joinToString("\n"), 0, problems.size)
    }

    /** Un changement d'étape, une pause : l'écran le dit ; une température ou un poids qui bouge, non. */
    @Test fun theScreenTitleFollowsTheStepNotTheMeasures() {
        show(Route.MAIN)
        val view = screens.main.view
        val first = view.accessibilityPaneTitle.toString()
        assertEquals("Recette · étape 5 sur 6. Cuire. Laissez cuire jusqu'à ce que le potimarron soit tendre", first)
        screens.main.render(Samples.main().copy(remainingMs = 60_000, tempC = 99))
        assertEquals(first, view.accessibilityPaneTitle.toString())
        screens.main.render(Samples.main().copy(stepIndex = 5, action = "Mixer", instruction = "Mixez finement."))
        assertEquals("Recette · étape 6 sur 6. Mixer. Mixez finement", view.accessibilityPaneTitle.toString())
        screens.pause.render(Samples.pause().copy(cause = PauseCause.BOWL))
        assertEquals("En pause. Bol retiré. Remettez le bol et fermez le couvercle", screens.pause.view.accessibilityPaneTitle.toString())
    }

    @Test fun measuresAreSpokenInFullWords() {
        assertEquals("12 minutes et 40 secondes", Speak.of("12:40")!!.plain())
        assertEquals("1 heure et 5 minutes", Speak.of("1:05:00")!!.plain())
        assertEquals("96 degrés Celsius", Speak.of("96°")!!.plain())
        assertEquals("372 grammes", Speak.gramsOf("372")!!.plain())
        assertEquals("non mesuré", Speak.of("—").toString())
        assertNull(Speak.of("Fermé"))
        assertEquals("Cuire · 2 minutes", Speak.countdowns("Cuire · 02:00")!!.plain())
        assertNull(Speak.countdowns("vitesse 1"))
        CompanionLanguages.install(activity, "de")
        assertEquals("2 Minuten", Speak.of("02:00")!!.plain())
        CompanionLanguages.install(activity, "fr")
    }

    /** La pesée se suit à l'oreille : le poids au plus toutes les deux secondes et demie, la quantité atteinte tout de suite. */
    @Test fun aWeighingIsFollowedByEar() {
        show(Route.PESEE)
        val before = announced().size
        fun weigh(g: Int) = screens.pesee.render(Samples.pesee().copy(weightG = g))
        idle(3_000)
        weigh(400)
        assertEquals(1, announced().size - before)
        assertTrue(announced().last(), announced().last().startsWith("400 grammes. encore 100"))
        // Ça verse : rien de plus avant le délai, puis la dernière valeur seulement.
        for (g in 405..460 step 5) weigh(g)
        assertEquals(1, announced().size - before)
        idle(2_600)
        assertEquals(2, announced().size - before)
        assertTrue(announced().last().startsWith("460 grammes"))
        // Un gramme qui frémit ne se dit pas ; la quantité atteinte, aussitôt.
        weigh(461)
        idle(3_000)
        assertEquals(2, announced().size - before)
        weigh(480)
        weigh(503)
        assertTrue(announced().last(), announced().last().startsWith("Quantité atteinte. 503 grammes. 3 g de trop"))
        // Sans lecteur d'écran : silence.
        talkBack(false)
        val n = announced().size
        weigh(540)
        idle(3_000)
        assertEquals(n, announced().size)
        talkBack(true)
    }

    /** Une feuille ouverte : elle seule se lit, son fond n'est pas un bouton ; refermée, l'écran revient. */
    @Test fun aSheetHidesWhatIsUnderIt() {
        screens.main.render(Samples.main().copy(stopRecipeOffered = true, canStopRecipe = true))
        show(Route.MAIN)
        val all = read(shell).map { it.text }
        assertTrue(all.any { it.startsWith("Les étapes") })
        val sheet = all(screens.main.view).filterIsInstance<ConfirmSheet>().first()
        sheet.show()
        idle()
        assertEquals("Arrêter la recette ?", sheet.accessibilityPaneTitle.toString())
        val texts = read(shell).map { it.text }
        assertEquals(texts.joinToString("\n"), listOf("Arrêter la recette ? | titre",
            "La cuisson en cours s'arrête, et la recette ne sera plus proposée sur l'accueil du robot.",
            "Continuer | bouton", "Arrêter la recette | bouton"), texts)
        sheet.hide()
        idle()
        assertEquals(all, read(shell).map { it.text })
    }

    /** Les messages brefs se disent. */
    @Test fun aNoticeIsAnnounced() {
        shell.notice("Le robot refuse : couvercle ouvert")
        assertEquals("Le robot refuse : couvercle ouvert", announced().last())
    }

    /** Un champ se lit avec ce qui y est tapé, puis son nom. */
    @Test fun aFieldReadsItsTextThenItsName() {
        show(Route.EDITEUR)
        val title = all(screens.editeur.view).filterIsInstance<EditText>().first { it.contentDescription == "Titre" }
        val n = node(title)
        assertNull(n.contentDescription)
        assertEquals(title.text.toString(), n.text.toString())
        assertTrue(n.hintText.toString().startsWith("Titre"))
        title.setText("")
        assertTrue(node(title).text.toString().startsWith("Titre"))
    }

    /** La roue des couleurs se règle avec les gestes du lecteur d'écran. */
    @Test fun theColourWheelTurnsWithTheScreenReader() {
        show(Route.ROBOT)
        val sheet = screens.robot.openWheel()
        idle()
        val wheel = sheet.wheel
        val hue = wheel.hue
        val n = node(wheel)
        assertTrue(n.actionList.any { it.id == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD })
        assertTrue(wheel.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
        assertEquals((hue + ColourWheelView.HUE_STEP) % 360, wheel.hue, 0.5)
        assertTrue(announced().last().isNotEmpty())
        assertFalse(sheet.showing && read(shell).any { it.text.startsWith("Oublier") })
        screens.robot.onBack()
    }

    /** Courses : une case à cocher par article ; cocher dit ce qui reste. */
    @Test fun shoppingRowsAreCheckBoxes() {
        show(Route.COURSES)
        val s = Samples.courses()
        val row = read(screens.courses.view).first { it.role == "case à cocher" }
        assertTrue(row.text, row.text.contains("non coché"))
        row.view.performClick()
        assertEquals(listOf("toggle ${s.toBuy.first().id}"), calls)
        val first = s.toBuy.first()
        screens.courses.render(s.copy(toBuy = s.toBuy.drop(1), inCart = listOf(first.copy(checked = true)) + s.inCart))
        assertTrue(announced().last(), announced().last().contains("à acheter"))
        assertNotNull(read(screens.courses.view).firstOrNull { it.text.startsWith("Pris : ${first.text}") && "| coché" in it.text })
    }
}
