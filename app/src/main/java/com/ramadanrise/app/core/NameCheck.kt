package com.ramadanrise.app.core

/**
 * Checks a name before it is shown to other people: a display name on a board, or a group's name. A first line of
 * defence only; members can still hide and report anyone, and owners can remove them.
 */
object NameCheck {
    private val link = Regex("""https?:|www\.|\.(com|net|org|pk|in|io|me|ly)\b|@""", RegexOption.IGNORE_CASE)

    /** Word starts that are refused, in English and in Roman Urdu. */
    private val refused = listOf(
        "fuck", "fuk", "bitch", "cunt", "whore", "slut", "bastard", "asshole", "nigg", "faggot", "rape",
        "chutiya", "chutia", "chootiya", "bhenchod", "behenchod", "bhanchod", "madarchod", "maderchod", "gandu",
        "harami", "randi", "bhosd", "kanjar", "kamina",
    )

    /** Whole words that are refused; as word starts they would catch real names (Shital, Laudable...). */
    private val refusedWords = setOf("shit", "shitty", "ass", "dick", "pussy", "porn", "sex", "xxx", "lund", "lauda", "lavda", "kutta", "kutti", "suar")

    /** Why [name] can't be used, or null when it's fine. */
    fun problem(name: String, max: Int): Tx? {
        val n = name.trim()
        if (n.length < 2) return Tx("Use at least 2 letters.", "کم از کم 2 حروف لکھیں۔")
        if (n.length > max) return Tx("Keep it to $max letters.", "$max حروف سے زیادہ نہ ہوں۔")
        if (link.containsMatchIn(n)) return Tx("Links and emails aren't allowed.", "لنک یا ای میل نہیں لکھ سکتے۔")
        if (n.count { it.isDigit() } > 4) return Tx("Too many numbers. No phone numbers, please.", "بہت زیادہ نمبر۔ فون نمبر نہ لکھیں۔")
        if (!n.all { it.isLetterOrDigit() || it == ' ' || it in ".'-" || Character.getType(it) == Character.NON_SPACING_MARK.toInt() }) {
            return Tx("Use letters, numbers and spaces only.", "صرف حروف، نمبر اور خالی جگہ استعمال کریں۔")
        }
        val words = n.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        val joined = words.joinToString("")
        if (words.any { w -> w in refusedWords || refused.any { w.startsWith(it) } } || refused.any { it.length >= 7 && joined.contains(it) }) {
            return Tx("Please choose a respectful name.", "براہِ کرم کوئی مہذب نام رکھیں۔")
        }
        return null
    }
}
