package ir.ramin.maks.core

/** Persian digits and human-friendly durations. */
object PersianFormat {
    private val FA = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun digits(input: String): String {
        val sb = StringBuilder(input.length)
        for (c in input) sb.append(if (c in '0'..'9') FA[c - '0'] else c)
        return sb.toString()
    }

    fun num(n: Long): String = digits(n.toString())
    fun num(n: Int): String = digits(n.toString())

    /** e.g. "۴۲ دقیقه" or "۱ ساعت و ۲۰ دقیقه". */
    fun duration(ms: Long): String {
        val totalMin = ms.coerceAtLeast(0L) / 60_000L
        if (totalMin < 1L) return "کمتر از ۱ دقیقه"
        val h = totalMin / 60L
        val m = totalMin % 60L
        return when {
            h == 0L -> num(m) + " دقیقه"
            m == 0L -> num(h) + " ساعت"
            else -> num(h) + " ساعت و " + num(m) + " دقیقه"
        }
    }

    /** Whole seconds shown on a countdown (rounded up). */
    fun secondsLeft(remainingMs: Long): Int = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
}
