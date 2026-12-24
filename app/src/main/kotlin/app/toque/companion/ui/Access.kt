package app.toque.companion.ui

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import app.toque.core.i18n.I18n
import app.toque.core.i18n.tr

/**
 * Lecteurs d'écran (TalkBack, #174) : ce qui se lit à la place de ce qui se voit. Rien ici ne change
 * l'affichage ; les textes lus se calculent quand le lecteur les demande (délégués), donc sans coût pour
 * qui n'en a pas. Android 8 (API 26-27) n'a ni titres ni noms d'écran : le reste y marche.
 */
object Access {
    /** Un lecteur d'écran est en marche (exploration au toucher). */
    fun on(c: Context): Boolean {
        val m = c.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        return m.isEnabled && m.isTouchExplorationEnabled
    }

    /** Dit [text] tout de suite, sans déplacer le doigt du lecteur d'écran. Rien sans lecteur d'écran. */
    @Suppress("DEPRECATION")
    fun say(v: View, text: CharSequence) {
        if (text.isNotEmpty() && on(v.context)) v.announceForAccessibility(text)
    }

    /** Des bouts de texte en une phrase à écouter, avec une pause entre chacun ; les vides sont sautés. */
    fun sentence(vararg parts: String): String =
        parts.map { it.trim().trimEnd('.') }.filter { it.isNotEmpty() }.joinToString(". ")

    /** Titre de section : on saute de l'un à l'autre. */
    fun <T : View> heading(v: T): T {
        if (Build.VERSION.SDK_INT >= 28) v.isAccessibilityHeading = true
        return v
    }

    /** [v] et ses textes se lisent d'un seul coup (« Température, 96 degrés, vers 100 °C »). Ses boutons restent à part. */
    fun <T : View> group(v: T): T {
        if (Build.VERSION.SDK_INT >= 28) v.isScreenReaderFocusable = true
        return v
    }

    /**
     * Nom de l'écran ou de la feuille [v] : dit quand elle paraît, puis à chaque fois qu'il change (étape suivante,
     * pause…). Avant Android 9, il se dit quand il change ([Screen.sayTitle] le dit quand l'écran paraît).
     */
    fun pane(v: View, title: String) {
        if (Build.VERSION.SDK_INT >= 28) {
            if (v.accessibilityPaneTitle?.toString() != title) v.accessibilityPaneTitle = title
        } else say(v, title)
    }

    /** Ce que le lecteur d'écran lit pour une vue : voir les fonctions qui suivent. */
    private class Reader(
        /** Classe annoncée (bouton, case à cocher…), ou null : celle de la vue. */
        private val role: Class<*>? = null,
        /** Nom du rôle quand Android n'en a pas (« onglet »). */
        private val roleName: (() -> String)? = null,
        /** Texte lu à la place de celui de la vue ; null : le sien. */
        private val label: ((View) -> CharSequence?)? = null,
        /** Cochée ou non, dite comme telle (choix exclusif, article pris). */
        private val checked: ((View) -> Boolean)? = null,
        /** La vue prend les touchers sans être un bouton (fond d'une feuille). */
        private val inert: Boolean = false,
    ) : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            if (role != null) info.className = role.name
            if (roleName != null) info.extras.putCharSequence(ROLE, roleName.invoke())
            label?.invoke(host)?.let { info.contentDescription = it }
            if (checked != null) {
                info.isCheckable = true
                info.isChecked = checked.invoke(host)
                // « coché » suffit : pas « sélectionné » en plus.
                info.isSelected = false
            }
            if (inert) {
                info.isClickable = false
                info.isFocusable = false
                info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
                info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_FOCUS)
            }
        }
    }

    private const val ROLE = "AccessibilityNodeInfo.roleDescription"

    /** Un bouton (dessiné avec une rangée ou un cadre). [label] : texte lu à la place de sa description. */
    fun <T : View> button(v: T, label: ((View) -> CharSequence?)? = null): T {
        v.accessibilityDelegate = Reader(role = android.widget.Button::class.java, label = label)
        return v
    }

    /** Un onglet ; l'onglet affiché est « sélectionné » ([View.isSelected]). */
    fun <T : View> tab(v: T): T {
        v.accessibilityDelegate = Reader(roleName = { tr("onglet") })
        return v
    }

    /** Un choix parmi d'autres (Lame ou Fouet, Clair ou Sombre) : coché quand la vue est sélectionnée. [label] : comme [button]. */
    fun <T : View> choice(v: T, label: ((View) -> CharSequence?)? = null): T {
        v.accessibilityDelegate = Reader(role = android.widget.RadioButton::class.java, label = label, checked = { it.isSelected })
        return v
    }

    /** Une case à cocher. */
    fun <T : View> check(v: T, checked: Boolean): T {
        v.accessibilityDelegate = Reader(role = android.widget.CheckBox::class.java, checked = { checked })
        return v
    }

    /** Le texte lu est [label] ; l'affiché ne change pas. */
    fun <T : View> label(v: T, label: (View) -> CharSequence?): T {
        v.accessibilityDelegate = Reader(label = label)
        return v
    }

    /** Fond d'une feuille : prend les touchers à côté de la carte, sans se présenter comme un bouton sans nom. */
    fun <T : View> inert(v: T): T {
        v.accessibilityDelegate = Reader(inert = true)
        return v
    }

    /** Texte d'une mesure (« 12:40 », « 96° », « — ») lu en toutes lettres : voir [Speak]. */
    fun <T : TextView> measure(t: T): T = label(t) { Speak.of((it as TextView).text) }

    /** Texte qui contient un compte à rebours (« Cuire · 12:40 »). Pas une heure de la journée. */
    fun <T : TextView> countdown(t: T): T = label(t) { Speak.countdowns((it as TextView).text) }

    /**
     * Champ de saisie nommé [e].contentDescription : le lecteur d'écran lit ce qui est tapé, puis ce nom. Avec la
     * description seule, il lirait le nom et jamais le texte.
     */
    fun <T : EditText> field(e: T): T {
        e.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                val name = host.contentDescription ?: return
                info.contentDescription = null
                // Un exemple (« Ex. : 500 g de farine ») se lit aussi ; un simple « 0 » passerait pour ce qui est tapé.
                val hint = (host as EditText).hint?.toString().orEmpty().let { h -> if (h.all { it.isDigit() }) "" else h }
                val full = if (hint.isEmpty() || hint == name.toString()) name.toString() else "$name, $hint"
                info.hintText = full
                if (host.text.isNullOrEmpty()) info.text = full
            }

            override fun onInitializeAccessibilityEvent(host: View, event: AccessibilityEvent) {
                super.onInitializeAccessibilityEvent(host, event)
                event.contentDescription = null
            }
        }
        return e
    }

    /** La vue sous le doigt du lecteur d'écran dans [root], ou null. */
    fun focused(root: View): View? {
        if (root.isAccessibilityFocused) return root
        if (root is ViewGroup) for (i in 0 until root.childCount) focused(root.getChildAt(i))?.let { return it }
        return null
    }

    /** Met [v] sous le doigt du lecteur d'écran, une fois l'écran mis en page. */
    fun focus(v: View) {
        if (!on(v.context)) return
        v.post { if (v.isAttachedToWindow && v.isShown) v.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null) }
    }

    /** « orange », « bleu »… : le nom courant d'une couleur, pour les pastilles. */
    fun colourName(color: Int): String {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(color, hsv)
        val h = hsv[0]
        return when {
            hsv[1] < 0.15f -> if (hsv[2] > 0.8f) tr("blanc") else tr("gris")
            h < 12f || h >= 345f -> tr("rouge")
            h < 42f -> tr("orange")
            h < 68f -> tr("jaune")
            h < 160f -> tr("vert")
            h < 195f -> tr("turquoise")
            h < 250f -> tr("bleu")
            h < 290f -> tr("violet")
            else -> tr("rose")
        }
    }
}

/** Les mesures affichées en court (« 12:40 », « 96° ») dites en toutes lettres, dans la langue de l'appli. */
object Speak {
    private val CLOCK = Regex("""(?<![\d:])(\d+):(\d\d)(?::(\d\d))?(?![\d:])""")
    private val DEGREES = Regex("""-?\d+°""")

    fun of(text: CharSequence): CharSequence? {
        val t = text.toString().trim()
        return when {
            t.isEmpty() -> null
            t == "—" -> tr("non mesuré")
            DEGREES.matches(t) -> degrees(t.dropLast(1).toInt())
            CLOCK.matches(t) -> countdowns(t)
            else -> null
        }
    }

    /** [text], ses comptes à rebours en toutes lettres (« 12:40 » : « 12 minutes et 40 secondes »). */
    fun countdowns(text: CharSequence): CharSequence? {
        if (!CLOCK.containsMatchIn(text)) return null
        return CLOCK.replace(text) { m ->
            val (a, b, c) = m.destructured
            if (c.isEmpty()) duration(a.toLong() * 60 + b.toLong()) else duration(a.toLong() * 3600 + b.toLong() * 60 + c.toLong())
        }
    }

    fun duration(seconds: Long): String {
        val h = seconds / 3600
        val m = seconds / 60 % 60
        val s = seconds % 60
        val parts = ArrayList<Measure>(3)
        if (h > 0) parts += Measure(h, MeasureUnit.HOUR)
        if (m > 0) parts += Measure(m, MeasureUnit.MINUTE)
        if (s > 0 || parts.isEmpty()) parts += Measure(s, MeasureUnit.SECOND)
        return words(parts) ?: Fmt.duration(seconds.toInt())
    }

    fun degrees(c: Int): String = words(listOf(Measure(c, MeasureUnit.CELSIUS))) ?: "$c °C"

    /** Un poids affiché sans son unité (« 372 ») : « 372 grammes ». */
    fun gramsOf(text: CharSequence): CharSequence? = text.toString().toIntOrNull()?.let { grams(it) }

    fun grams(g: Int): String = words(listOf(Measure(g, MeasureUnit.GRAM))) ?: Fmt.grams(g)

    private var format: MeasureFormat? = null
    private var formatCode = ""

    /** « 12 minutes et 40 secondes » ; null si Android ne sait pas le dire (données de langue absentes). */
    private fun words(m: List<Measure>): String? = try {
        val f = format?.takeIf { formatCode == I18n.code } ?: MeasureFormat.getInstance(I18n.locale, MeasureFormat.FormatWidth.WIDE).also {
            format = it
            formatCode = I18n.code
        }
        f.formatMeasures(*m.toTypedArray())
    } catch (_: RuntimeException) {
        null
    }
}

/**
 * Une mesure qui bouge sans cesse (le poids pendant une pesée) dite à voix haute sans noyer celui qui écoute : au
 * plus une fois toutes les [everyMs], et la dernière valeur toujours. Ne fait rien sans lecteur d'écran.
 */
class Teller(private val host: View, private val everyMs: Long = 2_500, private val speak: (String) -> CharSequence = { it }) {
    private var saidAt = 0L
    private var said = ""
    private var next = ""
    private var pending = false
    private val later = Runnable {
        pending = false
        if (next != said) now(next)
    }

    /** [text] (passé par [speak] au moment de le dire) à dire dès que possible. [atOnce] : sans attendre (quantité atteinte). */
    fun tell(text: String, atOnce: Boolean = false) {
        if (!Access.on(host.context)) {
            said = text
            return
        }
        next = text
        if (text == said) return
        val wait = saidAt + everyMs - SystemClock.uptimeMillis()
        if (atOnce || wait <= 0) now(text)
        else if (!pending) {
            pending = true
            host.postDelayed(later, wait)
        }
    }

    /** Rien à dire pour l'instant : [text] est déjà connu (nouvel ingrédient, écran ouvert). */
    fun known(text: String) {
        stop()
        said = text
        next = text
    }

    fun stop() {
        if (!pending) return
        host.removeCallbacks(later)
        pending = false
    }

    private fun now(text: String) {
        stop()
        said = text
        saidAt = SystemClock.uptimeMillis()
        if (host.isAttachedToWindow) Access.say(host, speak(text))
    }
}

/**
 * Feuille posée sur un écran (fond assombri, carte en bas) : tant qu'elle se voit, le lecteur d'écran ne sort pas
 * d'elle (ce qui est dessous lui est caché), elle dit son titre en s'ouvrant ; refermée, il revient où il était.
 */
open class SheetFrame(c: Context) : FrameLayout(c) {
    private val covered = ArrayList<Pair<View, Int>>()
    private var before: View? = null
    /** Titre de la feuille : mis sous le doigt du lecteur d'écran à l'ouverture. */
    private var titleView: View? = null

    init {
        Access.inert(this)
    }

    /** La feuille s'appelle comme [title] ; [card] prend les touchers sans être un bouton. */
    protected fun named(title: TextView, card: View) {
        titleView = Access.heading(title)
        Access.inert(card)
        Access.pane(this, title.text.toString())
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) cover() else uncover()
    }

    private fun cover() {
        if (covered.isNotEmpty()) return
        var child: View = this
        var p = parent
        while (p is ViewGroup) {
            for (i in 0 until p.childCount) {
                val v = p.getChildAt(i)
                // Un message qui se dit : laissé.
                if (v === child || v.accessibilityLiveRegion != ACCESSIBILITY_LIVE_REGION_NONE) continue
                covered += v to v.importantForAccessibility
            }
            if (p is Shell || p.id == android.R.id.content) break
            child = p
            p = p.parent
        }
        if (Access.on(context)) before = Access.focused(rootView)
        for ((v, _) in covered) v.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        titleView?.let { Access.focus(it) }
    }

    private fun uncover() {
        for ((v, old) in covered) v.importantForAccessibility = old
        covered.clear()
        before?.let { Access.focus(it) }
        before = null
    }
}
