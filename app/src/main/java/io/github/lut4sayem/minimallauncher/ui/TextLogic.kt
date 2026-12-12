package io.github.lut4sayem.minimallauncher.ui

private val ONES = listOf(
    "ZERO", "ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN", "EIGHT", "NINE",
    "TEN", "ELEVEN", "TWELVE", "THIRTEEN", "FOURTEEN", "FIFTEEN", "SIXTEEN",
    "SEVENTEEN", "EIGHTEEN", "NINETEEN"
)
private val TENS = listOf("", "", "TWENTY", "THIRTY", "FORTY", "FIFTY")

/** 0..59 in words: 52 -> "FIFTY TWO". */
fun numberInWords(n: Int): String {
    require(n in 0..59)
    if (n < 20) return ONES[n]
    val tens = TENS[n / 10]
    return if (n % 10 == 0) tens else "$tens ${ONES[n % 10]}"
}

/** Spoken clock time: (14, 52, false) -> "TWO FIFTY TWO", (9, 5, true) -> "NINE OH FIVE", (12, 0, false) -> "TWELVE O'CLOCK". */
fun timeInWords(hour: Int, minute: Int, use24h: Boolean): String {
    val h = if (use24h) hour else (hour % 12).let { if (it == 0) 12 else it }
    val hourWords = if (h < 60) numberInWords(h) else h.toString()
    val minuteWords = when {
        minute == 0 -> "O'CLOCK"
        minute < 10 -> "OH ${ONES[minute]}"
        else -> numberInWords(minute)
    }
    return "$hourWords $minuteWords"
}

/** Filters by name; names starting with the query come first, then a word starting with it, then any match. */
fun <T> searchApps(items: List<T>, query: String, name: (T) -> String): List<T> {
    val q = query.trim()
    if (q.isEmpty()) return items
    return items
        .filter { name(it).contains(q, ignoreCase = true) }
        .sortedBy { item ->
            val n = name(item)
            when {
                n.startsWith(q, ignoreCase = true) -> 0
                n.split(' ').any { it.startsWith(q, ignoreCase = true) } -> 1
                else -> 2
            }
        }
}
