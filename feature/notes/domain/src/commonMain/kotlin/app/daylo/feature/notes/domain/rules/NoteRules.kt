package app.daylo.feature.notes.domain.rules

object Links {
    private val urlPattern = Regex("""(?i)\bhttps?://[^\s<>"]+""")
    private const val TRAILING = ".,;:!?'\"”’»"
    private val brackets = mapOf(')' to '(', ']' to '[', '}' to '{')

    /**
     * The first web address in [text], without the dot or bracket that often follows it in a sentence.
     * A closing bracket stays when the address opened it, as in "wiki/Kotlin_(language)".
     */
    fun find(text: String): String? {
        var url = urlPattern.find(text)?.value ?: return null
        while (url.isNotEmpty()) {
            val last = url.last()
            val opening = brackets[last]
            url = when {
                last in TRAILING -> url.dropLast(1)
                opening != null && url.count { it == opening } < url.count { it == last } -> url.dropLast(1)
                else -> return url
            }
        }
        return null
    }

    /** Accepts "example.com/page" too, by adding "https://". Null when it can't be a web address. */
    fun normalize(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null
        val withScheme = if (Regex("(?i)^https?://").containsMatchIn(trimmed)) trimmed else "https://$trimmed"
        val host = host(withScheme)
        return if (host.isEmpty() || '.' !in host && host != "localhost") null else withScheme
    }

    /** "www.kotlinlang.org" → "kotlinlang.org". */
    fun host(url: String): String = url.substringAfter("://", "")
        .substringBefore('/').substringBefore('?').substringBefore('#')
        .substringAfterLast('@').substringBefore(':')
        .removePrefix("www.").lowercase()
}

object Tags {
    const val MAX_LENGTH = 24
    const val MAX_PER_NOTE = 8

    /** "KMP, home #food" → ["kmp", "home", "food"]. Commas, spaces and # all split tags. */
    fun parse(text: String): List<String> = text.split(',', '،', ' ', '#', '\n')
        .map { it.trim().lowercase().take(MAX_LENGTH) }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(MAX_PER_NOTE)

    fun text(tags: List<String>): String = tags.joinToString(", ")
}

/**
 * Search that works the way people type. Notes are stored with cleaned-up words ([indexText]) and what you
 * type is cleaned the same way ([query]), so "سيارة" finds "السيارة", "اسم" finds "أسم", and "٣" finds "3".
 */
object NoteSearch {
    private const val MAX_QUERY_WORDS = 8

    /** Arabic article and the letters often joined in front of it: "والسيارة" is also stored as "سياره". */
    private val articles = listOf("وال", "بال", "كال", "فال", "لل", "ال")

    /**
     * The full-text query: every typed word must start a word in the note. Null when nothing is typed.
     * Typed words lose "ال" too: notes keep that form of every word, so "الفرامل" finds "والفرامل".
     */
    fun query(text: String): String? {
        val words = words(text).take(MAX_QUERY_WORDS).map { withoutArticle(it) ?: it }
        return if (words.isEmpty()) null else words.joinToString(" ") { "$it*" }
    }

    /** What the note is searched by: its words, cleaned, with Arabic words also stored without "ال". */
    fun indexText(title: String, body: String, url: String, tags: List<String>): String {
        val all = words(listOf(title, body, url, tags.joinToString(" ")).joinToString(" "))
        return buildList {
            all.forEach { word ->
                add(word)
                withoutArticle(word)?.let { add(it) }
            }
        }.distinct().joinToString(" ")
    }

    private fun words(text: String): List<String> =
        clean(text).split(' ').filter { it.isNotEmpty() }

    private fun withoutArticle(word: String): String? =
        articles.firstOrNull { word.startsWith(it) && word.length - it.length >= 2 }?.let { word.removePrefix(it) }

    /** Lower case, one kind of each Arabic letter, no marks over letters, Western digits, spaces between words. */
    internal fun clean(text: String): String = buildString(text.length) {
        for (char in text.lowercase()) {
            when {
                char in "أإآٱ" -> append('ا')
                char == 'ى' -> append('ي')
                char == 'ة' -> append('ه')
                char == 'ؤ' -> append('و')
                char == 'ئ' -> append('ي')
                char in '\u064B'..'\u065F' || char == '\u0670' || char == 'ـ' -> Unit
                char.isDigit() -> append('0' + char.digitToInt())
                char.isLetter() -> append(char)
                else -> append(' ')
            }
        }
    }
}
