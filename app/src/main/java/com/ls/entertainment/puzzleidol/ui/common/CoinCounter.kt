package com.ls.entertainment.puzzleidol.ui.common

/**
 * What the balance chip shows. While coins are flying it holds the old number, so the new one
 * arrives with them instead of jumping ahead.
 */
class CoinCounter(private val show: (Int) -> Unit) {
    private var total = 0
    private var frozen: Int? = null

    fun set(total: Int) {
        this.total = total
        if (frozen == null) show(total)
    }

    fun freeze() {
        if (frozen == null) frozen = total
    }

    /** Counts up the held number as coins land. */
    fun add(amount: Int) {
        val next = (frozen ?: return) + amount
        frozen = next
        show(next)
    }

    fun thaw() {
        frozen = null
        show(total)
    }
}

/** 02:15, or 1:00:05 past the hour. */
fun clock(seconds: Int): String {
    val minutes = seconds / 60 % 60
    val rest = seconds % 60
    val hours = seconds / 3600
    val short = "${minutes.toString().padStart(2, '0')}:${rest.toString().padStart(2, '0')}"
    return if (hours == 0) short else "$hours:$short"
}
