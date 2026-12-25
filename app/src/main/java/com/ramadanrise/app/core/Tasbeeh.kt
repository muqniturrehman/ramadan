package com.ramadanrise.app.core

// The tasbeeh counter: the dhikr it can lead, and the rules of the bead ring.
//
// The ring is a misbaha of 33 beads with a larger imam bead hanging at the bottom. When a target is one more than a
// whole number of rounds (34, 100, or the single tahlil that completes the 99 after prayer), its last count is the
// imam bead, as on a real tasbeeh. For other targets the imam bead lights when the target is done.
// Hadith numbers follow sunnah.com and were checked there.

/** One phrase of a tasbeeh and how many times to say it. A null [target] means the user's own goal. */
data class TasbeehStep(val arabic: String, val translit: String, val meaning: Tx, val target: Int?)

enum class TasbeehGroup(val title: Tx) {
    GUIDED(Tx("Guided sets", "مکمل تسبیحات")),
    HUNDRED(Tx("100 times a day", "دن میں 100 بار")),
    ANY(Tx("Any time · your own goal", "کسی بھی وقت · اپنا ہدف")),
}

/** A tasbeeh the counter can lead: one phrase, or a set of phrases said one after another. */
data class TasbeehPreset(
    val id: String,
    val group: TasbeehGroup,
    val title: Tx,
    val steps: List<TasbeehStep>,
    val virtue: Tx?,
    val source: Tx?,
) {
    /** A set of phrases that moves on by itself (after prayer, Tasbih Fatimah). */
    val guided: Boolean get() = steps.size > 1

    /** "33 · 33 · 34", "×100", or null when the user's own goal applies. */
    val pattern: String?
        get() = when {
            guided -> steps.map { it.target ?: 0 }.let { t -> if (t.last() == 1) t.dropLast(1).joinToString(" · ") + " + 1" else t.joinToString(" · ") }
            steps[0].target != null -> "×${steps[0].target}"
            else -> null
        }

    /** How many a whole guided set is (100 for both sets). */
    val total: Int get() = steps.sumOf { it.target ?: 0 }
}

/** Where the counter is: which tasbeeh, which phrase of it, and how many of that phrase are counted. */
data class TasbeehState(val presetId: String = Tasbeeh.DEFAULT, val step: Int = 0, val count: Int = 0) {
    fun encode(): String = "$presetId;$step;$count"

    /** Anything counted yet. */
    val started: Boolean get() = step > 0 || count > 0

    companion object {
        /** The other dhikr's places, kept so that switching away and back loses nothing. */
        fun encodeShelf(m: Map<String, TasbeehState>): String = m.values.joinToString(",") { it.encode() }

        fun decodeShelf(s: String?): Map<String, TasbeehState> =
            s?.split(',')?.mapNotNull { decode(it) }?.filter { it.started }?.associateBy { it.presetId }.orEmpty()

        fun decode(s: String?): TasbeehState? {
            val p = s?.split(';') ?: return null
            if (p.size != 3) return null
            val preset = Tasbeeh.find(p[0]) ?: return null
            val step = p[1].toIntOrNull()?.takeIf { it in preset.steps.indices } ?: return null
            val count = p[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            return TasbeehState(preset.id, step, count)
        }
    }
}

/** The counter's own settings. A [goal] of 0 means no limit. */
data class TasbeehPrefs(val goal: Int = 33, val vibrate: Boolean = true, val volumeKeys: Boolean = true) {
    fun encode(): String = "$goal;${if (vibrate) 1 else 0};${if (volumeKeys) 1 else 0}"

    companion object {
        fun decode(s: String?): TasbeehPrefs {
            val p = s?.split(';') ?: return TasbeehPrefs()
            return TasbeehPrefs(
                goal = p.getOrNull(0)?.toIntOrNull()?.takeIf { it in Tasbeeh.goals } ?: 33,
                vibrate = p.getOrNull(1) != "0",
                volumeKeys = p.getOrNull(2) != "0",
            )
        }
    }
}

/** What a count did, so the screen answers with the right light and buzz. */
enum class TasbeehEvent {
    /** Nothing: the guided set is already finished. */
    NONE,
    COUNT,
    /** The 33 beads went round once. */
    ROUND,
    /** A phrase of a guided set is done and the next one starts. */
    STEP,
    /** A single phrase reached its target (counting can go on). */
    TARGET,
    /** The whole guided set is done. */
    DONE,
}

enum class ImamBead { DIM, DUE, LIT }

/** How the ring looks: [lit] of the 33 beads glow, the imam bead's state, and which time round the ring it is. */
data class BeadView(val lit: Int, val imam: ImamBead, val round: Int)

object Tasbeeh {
    const val BEADS = 33
    const val DEFAULT = "tasbih_fatimah"
    const val FREE = "free"

    /** The goals offered for "any time" dhikr. 0 is no limit. */
    val goals = listOf(33, 99, 100, 1000, 0)

    private fun t(en: String, ur: String) = Tx(en, ur)

    private val subhan = TasbeehStep("سُبْحَانَ اللَّهِ", "SubhanAllah", t("Glory be to Allah", "اللہ پاک ہے"), 33)
    private val hamd = TasbeehStep("الْحَمْدُ لِلَّهِ", "Alhamdulillah", t("All praise is for Allah", "تمام تعریفیں اللہ کے لیے ہیں"), 33)
    private val takbir = TasbeehStep("اللَّهُ أَكْبَرُ", "Allahu Akbar", t("Allah is the Greatest", "اللہ سب سے بڑا ہے"), 33)
    private const val TAHLIL_AR = "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ"
    private const val TAHLIL_TR = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa 'ala kulli shay'in qadir"
    private val tahlilMeaning = t(
        "There is no god but Allah alone, without partner. His is the dominion and His the praise, and He has power over all things.",
        "اللہ کے سوا کوئی معبود نہیں، وہ اکیلا ہے، اس کا کوئی شریک نہیں، بادشاہی اور تعریف اسی کی ہے، اور وہ ہر چیز پر قادر ہے۔",
    )

    private fun one(id: String, group: TasbeehGroup, title: Tx, step: TasbeehStep, virtue: Tx?, source: Tx?) =
        TasbeehPreset(id, group, title, listOf(step), virtue, source)

    val presets: List<TasbeehPreset> = listOf(
        // ------------------------------------------------------------ guided sets
        TasbeehPreset(
            "tasbih_fatimah", TasbeehGroup.GUIDED, t("Tasbih Fatimah", "تسبیحِ فاطمہ"),
            listOf(subhan, hamd, takbir.copy(target = 34)),
            t(
                "After every prayer: “never disappointed.” At bedtime: “better for you than a servant.”",
                "ہر نماز کے بعد: ”کبھی نامراد نہیں ہوتا۔“ سوتے وقت: ”خادم سے بہتر ہے۔“",
            ),
            t("Sahih Muslim 596 · Sahih al-Bukhari 5362", "صحیح مسلم 596 · صحیح بخاری 5362"),
        ),
        TasbeehPreset(
            "after_prayer", TasbeehGroup.GUIDED, t("After prayer", "نماز کے بعد"),
            listOf(subhan, hamd, takbir, TasbeehStep(TAHLIL_AR, TAHLIL_TR, tahlilMeaning, 1)),
            t("Sins forgiven, even if they are like the foam of the sea.", "گناہ معاف ہو جاتے ہیں، چاہے سمندر کی جھاگ کے برابر ہوں۔"),
            t("Sahih Muslim 597", "صحیح مسلم 597"),
        ),

        // ------------------------------------------------------- 100 times a day
        one(
            "subhanallahi_wa_bihamdihi", TasbeehGroup.HUNDRED, t("SubhanAllahi wa bihamdihi", "سبحان اللہ وبحمدہ"),
            TasbeehStep("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllahi wa bihamdihi", t("Glory be to Allah, and praise be to Him", "اللہ پاک ہے اپنی تعریف کے ساتھ"), 100),
            t("100 times a day: sins wiped away, even if they are like the foam of the sea.", "دن میں 100 بار: گناہ مٹا دیے جاتے ہیں، چاہے سمندر کی جھاگ کے برابر ہوں۔"),
            t("Sahih al-Bukhari 6405 · Sahih Muslim 2691", "صحیح بخاری 6405 · صحیح مسلم 2691"),
        ),
        one(
            "tahlil_100", TasbeehGroup.HUNDRED, t("La ilaha illallahu wahdahu", "لا الٰہ الا اللہ وحدہ"),
            TasbeehStep(TAHLIL_AR, TAHLIL_TR, tahlilMeaning, 100),
            t(
                "100 times a day: like freeing ten slaves, 100 good deeds written, 100 sins erased.",
                "دن میں 100 بار: دس غلام آزاد کرنے کا ثواب، 100 نیکیاں لکھی جاتی ہیں، 100 گناہ مٹتے ہیں۔",
            ),
            t("Sahih al-Bukhari 6403", "صحیح بخاری 6403"),
        ),
        one(
            "istighfar_100", TasbeehGroup.HUNDRED, t("Astaghfirullah", "استغفراللہ"),
            TasbeehStep("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", t("I seek Allah's forgiveness", "میں اللہ سے معافی مانگتا ہوں"), 100),
            t("The Prophet ﷺ sought Allah's forgiveness a hundred times a day.", "نبی کریم ﷺ دن میں سو مرتبہ اللہ سے استغفار کرتے تھے۔"),
            t("Sahih Muslim 2702", "صحیح مسلم 2702"),
        ),

        // --------------------------------------------------- any time, own goal
        one(
            FREE, TasbeehGroup.ANY, t("Any dhikr", "کوئی بھی ذکر"),
            TasbeehStep("", "", t("Count whatever you are reciting.", "جو بھی پڑھ رہے ہیں، اسے گنیں۔"), null),
            null, null,
        ),
        one(
            "subhanallah", TasbeehGroup.ANY, t("SubhanAllah", "سبحان اللہ"), subhan.copy(target = null),
            t("Said 100 times: a thousand good deeds written, or a thousand sins wiped away.", "100 بار: ہزار نیکیاں لکھی جاتی ہیں یا ہزار گناہ مٹا دیے جاتے ہیں۔"),
            t("Sahih Muslim 2698", "صحیح مسلم 2698"),
        ),
        one(
            "alhamdulillah", TasbeehGroup.ANY, t("Alhamdulillah", "الحمدللہ"), hamd.copy(target = null),
            t("“Alhamdulillah fills the Scale.”", "”الحمدللہ ترازو کو بھر دیتا ہے۔“"),
            t("Sahih Muslim 223", "صحیح مسلم 223"),
        ),
        one(
            "allahu_akbar", TasbeehGroup.ANY, t("Allahu Akbar", "اللہ اکبر"), takbir.copy(target = null),
            t("One of the four words most beloved to Allah.", "اللہ کو سب سے زیادہ محبوب چار کلمات میں سے ایک۔"),
            t("Sahih Muslim 2137", "صحیح مسلم 2137"),
        ),
        one(
            "la_ilaha", TasbeehGroup.ANY, t("La ilaha illallah", "لا الٰہ الا اللہ"),
            TasbeehStep("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", t("There is no god but Allah", "اللہ کے سوا کوئی معبود نہیں"), null),
            t("“The best remembrance is La ilaha illallah.”", "”سب سے افضل ذکر لا الٰہ الا اللہ ہے۔“"),
            t("Jami at-Tirmidhi 3383 (hasan)", "جامع ترمذی 3383 (حسن)"),
        ),
        one(
            "durood", TasbeehGroup.ANY, t("Durood", "درود شریف"),
            TasbeehStep(
                "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ", "Allahumma salli 'ala Muhammadin wa 'ala ali Muhammad",
                t("O Allah, send blessings upon Muhammad and the family of Muhammad", "اے اللہ! محمد ﷺ اور آلِ محمد پر رحمت نازل فرما"), null,
            ),
            t("“Whoever sends one blessing upon me, Allah sends ten upon him.”", "”جو مجھ پر ایک بار درود بھیجے، اللہ اس پر دس رحمتیں نازل فرماتا ہے۔“"),
            t("Sahih Muslim 408", "صحیح مسلم 408"),
        ),
        one(
            "hawqala", TasbeehGroup.ANY, t("La hawla wa la quwwata illa billah", "لا حول ولا قوۃ الا باللہ"),
            TasbeehStep("لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "La hawla wa la quwwata illa billah", t("There is no power and no strength except with Allah", "اللہ کے سوا نہ کوئی طاقت ہے نہ قوت"), null),
            t("“A treasure from the treasures of Paradise.”", "”جنت کے خزانوں میں سے ایک خزانہ۔“"),
            t("Sahih al-Bukhari 6384", "صحیح بخاری 6384"),
        ),
        one(
            "two_words", TasbeehGroup.ANY, t("Two words heavy on the Scale", "ترازو میں بھاری دو کلمے"),
            TasbeehStep(
                "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "SubhanAllahi wa bihamdihi, SubhanAllahil-'azim",
                t("Glory be to Allah and praise be to Him; glory be to Allah, the Most Great", "اللہ پاک ہے اپنی تعریف کے ساتھ، اللہ پاک ہے جو عظمت والا ہے"), null,
            ),
            t("“Light on the tongue, heavy on the Scale, beloved to the Most Merciful.”", "”زبان پر ہلکے، ترازو میں بھاری، رحمٰن کو محبوب۔“"),
            t("Sahih al-Bukhari 6406", "صحیح بخاری 6406"),
        ),
        one(
            "yunus", TasbeehGroup.ANY, t("Dua of Yunus", "دعائے یونس"),
            TasbeehStep(
                "لَا إِلَٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", "La ilaha illa anta subhanaka inni kuntu minaz-zalimin",
                t("There is no god but You, glory be to You; I have been among the wrongdoers", "تیرے سوا کوئی معبود نہیں، تو پاک ہے، بے شک میں ہی ظالموں میں سے تھا"), null,
            ),
            t("“No Muslim calls upon his Lord with it for anything but that Allah answers him.”", "”جو مسلمان بھی اس کے ذریعے اپنے رب کو پکارے، اللہ اس کی دعا قبول فرماتا ہے۔“"),
            t("Jami at-Tirmidhi 3505 (sahih)", "جامع ترمذی 3505 (صحیح)"),
        ),
        one(
            "laylatul_qadr", TasbeehGroup.ANY, t("Laylatul Qadr dua", "شبِ قدر کی دعا"),
            TasbeehStep(
                "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي", "Allahumma innaka 'afuwwun tuhibbul-'afwa fa'fu 'anni",
                t("O Allah, You are Pardoning and love to pardon, so pardon me", "اے اللہ! تو بہت معاف کرنے والا ہے، معاف کرنے کو پسند کرتا ہے، پس مجھے معاف فرما دے"), null,
            ),
            t("Taught to Aishah for Laylatul Qadr, a night better than a thousand months.", "حضرت عائشہؓ کو شبِ قدر کے لیے سکھائی گئی، وہ رات جو ہزار مہینوں سے بہتر ہے۔"),
            t("Jami at-Tirmidhi 3513 · Quran 97:3", "جامع ترمذی 3513 · القرآن 97:3"),
        ),
    )

    fun find(id: String): TasbeehPreset? = presets.firstOrNull { it.id == id }

    fun byId(id: String): TasbeehPreset = find(id) ?: find(DEFAULT)!!

    /** How many times to say the phrase at [step]: its own count, or the user's [goal] (null when there is no limit). */
    fun target(p: TasbeehPreset, step: Int, goal: Int): Int? = p.steps[step].target ?: goal.takeIf { it > 0 }

    /** A guided set is finished once its last phrase reaches its count. Single phrases never finish. */
    fun finished(s: TasbeehState, goal: Int): Boolean {
        val p = byId(s.presetId)
        if (!p.guided || s.step != p.steps.lastIndex) return false
        val t = target(p, s.step, goal) ?: return false
        return s.count >= t
    }

    /** How far through a guided set: (said so far, whole set). */
    fun setProgress(s: TasbeehState): Pair<Int, Int> {
        val p = byId(s.presetId)
        return p.steps.take(s.step).sumOf { it.target ?: 0 } + s.count to p.total
    }

    /** One count. Returns the new state and what happened. */
    fun tap(s: TasbeehState, goal: Int): Pair<TasbeehState, TasbeehEvent> {
        val p = byId(s.presetId)
        if (finished(s, goal)) return s to TasbeehEvent.NONE
        val t = target(p, s.step, goal)
        val c = s.count + 1
        return when {
            t != null && c == t && p.guided && s.step < p.steps.lastIndex -> TasbeehState(p.id, s.step + 1, 0) to TasbeehEvent.STEP
            t != null && c == t && p.guided -> s.copy(count = c) to TasbeehEvent.DONE
            t != null && c == t -> s.copy(count = c) to TasbeehEvent.TARGET
            beads(c, t).lit == BEADS -> s.copy(count = c) to TasbeehEvent.ROUND
            else -> s.copy(count = c) to TasbeehEvent.COUNT
        }
    }

    /** How the ring shows [count] of a phrase with [target] (null = no limit). */
    fun beads(count: Int, target: Int?): BeadView {
        if (target != null && count >= target) {
            // Done. Counting past the target starts the ring again, with the imam bead still lit.
            val beyond = count - target
            if (beyond == 0) {
                val lit = if (target % BEADS == 1) BEADS else (target - 1) % BEADS + 1
                return BeadView(lit, ImamBead.LIT, (target - 1) / BEADS + 1)
            }
            return BeadView((beyond - 1) % BEADS + 1, ImamBead.LIT, (beyond - 1) / BEADS + 1)
        }
        // The last count of 34, 100 or the single tahlil is the imam bead: the ring is full and the imam bead waits.
        if (target != null && target % BEADS == 1 && count == target - 1) return BeadView(BEADS, ImamBead.DUE, maxOf(1, (count - 1) / BEADS + 1))
        if (count == 0) return BeadView(0, ImamBead.DIM, 1)
        return BeadView((count - 1) % BEADS + 1, ImamBead.DIM, (count - 1) / BEADS + 1)
    }
}
