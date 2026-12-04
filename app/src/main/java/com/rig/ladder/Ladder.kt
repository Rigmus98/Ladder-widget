package com.rig.ladder

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.max
import kotlin.math.min

data class Step(val title: String, val p: Double, val have: Double, val need: Double, val left: String)
data class Result(val steps: List<Step>, val cur: Int, val overall: Double, val cleared: Int)

object Ladder {
    val FIELDS = listOf(
        "k5" to "5K Instant balance", "k10" to "10K Instant balance", "k25" to "25K Instant balance",
        "k50" to "50K Instant balance", "e100" to "100K eval balance (while in eval)", "f100" to "100K funded balance",
        "safe" to "Safety fund held (USDC)", "counted" to "Received toward \$30K")
    private val A = mapOf(
        "k5" to doubleArrayOf(5000.0, 5100.0, 4800.0), "k10" to doubleArrayOf(10000.0, 10200.0, 9600.0),
        "k25" to doubleArrayOf(25000.0, 25500.0, 24000.0), "k50" to doubleArrayOf(50000.0, 51000.0, 48000.0),
        "f100" to doubleArrayOf(100000.0, 100000.0, 94000.0))

    fun prefs(c: Context) = c.getSharedPreferences("ladder", Context.MODE_PRIVATE)
    fun money(v: Double) = (if (v < 0) "-$" else "$") + String.format("%,.0f", Math.abs(v))
    private fun cl(x: Double) = max(0.0, min(1.0, x))

    fun compute(c: Context): Result {
        val sp = prefs(c)
        fun n(k: String): Double? = sp.getString(k, null)?.replace(",", "")?.replace("$", "")?.trim()?.toDoubleOrNull()
        var pool = 0.0
        for ((k, a) in A) { val b = n(k) ?: continue; pool += max(0.0, b - a[1]) * .95 }
        var safe = n("safe") ?: 0.0
        val counted = n("counted") ?: 0.0
        val ev = n("e100")
        val s = mutableListOf<Step>()
        fun cush(k: String, name: String) {
            val b = n(k); val a = A[k]!!
            val p = if (b == null) 0.0 else cl((b - a[2]) / (a[1] - a[2]))
            s += Step("$name cushion to ${money(a[1])}", p, if (b == null) 0.0 else max(0.0, b - a[2]), a[1] - a[2],
                if (b == null) "Buy the $name first" else if (p >= 1) "Built" else "${money(a[1] - b)} to go on the $name")
        }
        fun fund(amt: Double) {
            val need = max(0.0, amt - safe); val p = if (need == 0.0) 1.0 else cl(pool / need)
            val use = min(pool, need); pool -= use; safe += use
            s += Step("Safety fund to ${money(amt)}", p, min(amt, safe), amt,
                if (p >= 1) "Covered" else "${money((need - use) / .95)} more above cushions")
        }
        fun buy(k: String, name: String, price: Double) {
            val own = n(k) != null || (k == "e100" && n("f100") != null)
            var p = 1.0; var have = price; var left = "Bought"
            if (!own) { p = cl(pool / price); have = min(pool, price); pool -= have
                left = if (p >= 1) "Ready: claim ${money(price / .95)} and buy" else "${money((price - have) / .95)} more above cushions" }
            s += Step("Buy the $name", p, have, price, left)
        }
        cush("k5", "5K"); fund(190.0); buy("k10", "10K", 380.0); cush("k10", "10K"); fund(380.0)
        buy("k25", "25K", 950.0); cush("k25", "25K"); fund(950.0); buy("k50", "50K", 1900.0); cush("k50", "50K")
        fund(1900.0); buy("e100", "100K eval", 2160.0)
        val f = n("f100")
        val ep = if (f != null) 1.0 else if (ev != null) cl((ev - 100000) / 10000) else 0.0
        s += Step("Pass the 100K eval", ep, if (f != null) 10000.0 else if (ev != null) max(0.0, ev - 100000) else 0.0, 10000.0,
            if (f != null) "Passed" else if (ev != null) "${money(110000 - ev)} to go" else "Buy the eval first")
        val have = counted + pool
        s += Step("\$30,000 net for the surprise", cl(have / 30000), min(have, 30000.0), 30000.0,
            "${money(have)} of \$30,000")
        var cur = s.indexOfFirst { it.p < 1 }; if (cur < 0) cur = s.size - 1
        val overall = (cur + (if (s[cur].p < 1) s[cur].p else 1.0)) / s.size
        return Result(s, cur, overall, s.count { it.p >= 1 })
    }

    /** Best-case finish date for $30K net at 3%/day on every trading day, following the ladder. */
    fun eta(c: Context): String {
        val sp = prefs(c)
        fun n(k: String): Double? = sp.getString(k, null)?.replace(",", "")?.replace("$", "")?.trim()?.toDoubleOrNull()
        val bal = mutableMapOf<String, Double>()
        for (k in A.keys) n(k)?.let { bal[k] = it }
        var ev = n("e100"); var safe = n("safe") ?: 0.0; var got = n("counted") ?: 0.0
        if (bal.isEmpty() && ev == null) return "—"
        val order = mutableListOf("k10" to 380.0, "k25" to 950.0, "k50" to 1900.0).filter { it.first !in bal }.toMutableList()
        val fundNeed = mapOf("k5" to 190.0, "k10" to 380.0, "k25" to 950.0, "k50" to 1900.0)
        var d = LocalDate.now(); var days = 0
        fun holiday(x: LocalDate) = (x.monthValue == 12 && x.dayOfMonth == 25) || (x.monthValue == 1 && x.dayOfMonth == 1)
        while (got < 30000 && days < 500) {
            d = d.plusDays(1)
            if (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY || holiday(d)) continue
            days++
            for (k in bal.keys.toList()) bal[k] = bal[k]!! + A[k]!![0] * .03
            if (ev != null) { ev = ev!! + 3000; if (ev!! >= 110000) { ev = null; bal["f100"] = 100000.0 } }
            fun avail() = bal.entries.sumOf { max(0.0, it.value - A[it.key]!![1]) }
            fun claim(amt: Double) { var a = amt; for (k in bal.keys.toList()) { val t = min(a, max(0.0, bal[k]!! - A[k]!![1])); bal[k] = bal[k]!! - t; a -= t } }
            while (true) {
                val big = listOf("k50", "k25", "k10", "k5").firstOrNull { it in bal } ?: "k5"
                val need = fundNeed[big]!! - safe
                if (need > .01) { if (avail() * .95 >= need) { claim(need / .95); safe += need; continue } else break }
                if (order.isNotEmpty()) { val (k, price) = order[0]
                    if (avail() * .95 >= price) { claim(price / .95); bal[k] = A[k]!![0]; order.removeAt(0); continue } else break }
                if (ev == null && "f100" !in bal && n("f100") == null) {
                    if (avail() * .95 >= 2160) { claim(2160 / .95); ev = 100000.0; continue } else break }
                val a = avail(); claim(a); got += a * .95; break
            }
        }
        return if (days >= 500) "—" else d.format(DateTimeFormatter.ofPattern("MMM d"))
    }
}