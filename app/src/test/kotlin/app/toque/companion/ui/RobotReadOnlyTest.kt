package app.toque.companion.ui

import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import app.toque.companion.CompanionLanguages
import app.toque.companion.R
import app.toque.core.i18n.I18n
import app.toque.core.i18n.tr
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Onglet Robot, liste « Depuis ce téléphone » : un téléphone que le robot a mis en lecture seule ne commande
 * rien, la liste ne lui dit donc « Oui » nulle part ; ses commandes rendues, elle le redit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RobotReadOnlyTest {
    @After fun reset() {
        I18n.install(emptyList())
        I18n.select("fr")
    }

    /** Les textes visibles de l'écran : une vue cachée, ou dans un parent caché, ne compte pas. */
    private fun shown(v: View, out: MutableList<String> = ArrayList()): List<String> {
        if (v.visibility != View.VISIBLE) return out
        if (v is TextView) out += v.text.toString()
        if (v is ViewGroup) for (i in 0 until v.childCount) shown(v.getChildAt(i), out)
        return out
    }

    @Test fun aReadOnlyPhoneIsNotToldYesToAnyCommand() {
        RuntimeEnvironment.setQualifiers("w390dp-h844dp-port-xhdpi")
        val c = ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Companion)
        Ui.init(c)
        CompanionLanguages.install(c, "fr")
        val shell = Shell(c)
        val screens = Screens(c, object : LiveActions {}, shell)
        shell.screens = screens
        val screen = screens.robot
        // La carte des règles : celle qui porte la ligne « Mettre en pause, arrêter » (texte, colonne, ligne, carte).
        fun find(v: View, text: String): View? = when {
            v is TextView && v.text.toString() == text -> v
            v is ViewGroup -> (0 until v.childCount).firstNotNullOfOrNull { find(v.getChildAt(it), text) }
            else -> null
        }
        val rules = find(screen.view, tr("Mettre en pause, arrêter"))!!.parent.parent.parent as View
        fun count(state: app.toque.companion.ui.screens.RobotState, word: String): Int {
            screen.render(state)
            return shown(rules).count { it == word }
        }
        // Les six règles fixes et le lancement d'une cuisson manuelle.
        assertEquals(7, count(Samples.robot(), tr("Oui")))
        assertEquals(0, count(Samples.robot(), tr("Non")))
        assertEquals(0, count(Samples.robot().copy(readOnly = true), tr("Oui")))
        assertEquals(7, count(Samples.robot().copy(readOnly = true), tr("Non")))
        // Lancement coupé sur le robot, sans lecture seule : seule cette ligne dit non.
        val off = Samples.robot().copy(manualStartOff = tr("Coupé sur le robot"))
        assertEquals(6, count(off, tr("Oui")))
        assertEquals(1, count(off, tr("Non")))
        // Les commandes rendues par le robot.
        assertEquals(7, count(Samples.robot(), tr("Oui")))
    }
}
