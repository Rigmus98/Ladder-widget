package com.rig.ladder

import android.content.Context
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
}
