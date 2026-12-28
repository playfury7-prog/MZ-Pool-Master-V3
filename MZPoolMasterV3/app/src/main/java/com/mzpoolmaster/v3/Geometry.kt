package com.mzpoolmaster.v3

import kotlin.math.*

data class V2(val x: Float, val y: Float) {
    operator fun plus(o: V2) = V2(x + o.x, y + o.y)
    operator fun minus(o: V2) = V2(x - o.x, y - o.y)
    operator fun times(s: Float) = V2(x * s, y * s)
    fun length() = hypot(x, y)
    fun unit(): V2 { val l = length().coerceAtLeast(0.0001f); return this * (1f / l) }
    fun dot(o: V2) = x * o.x + y * o.y
}

data class Ball(var p: V2, var r: Float, var cue: Boolean = false, var color: Int = 0xFFFFC247.toInt())
data class TableBounds(var left: Float, var top: Float, var right: Float, var bottom: Float) {
    fun clamp(p: V2, margin: Float = 0f) = V2(p.x.coerceIn(left + margin, right - margin), p.y.coerceIn(top + margin, bottom - margin))
}

enum class ShotMode { DIRECT, THREE_LINE, BANK, KICK }

data class ShotResult(val cueEnd: V2, val objectEnd: V2, val contact: V2, val cuePath: List<V2>, val objectPath: List<V2>, val angle: Float, val bankPoints: List<V2> = emptyList())

object ShotMath {
    fun calculate(cue: Ball, target: Ball, pocket: V2, table: TableBounds, mode: ShotMode): ShotResult {
        val objectDir = (pocket - target.p).unit()
        val contact = target.p - objectDir * (cue.r + target.r)
        val cueDir = (contact - cue.p).unit()
        val cueEnd = cue.p + cueDir * 3000f
        val objectEnd = target.p + objectDir * 3000f
        val angle = Math.toDegrees(acos(cueDir.dot(objectDir).coerceIn(-1f, 1f).toDouble())).toFloat()
        val bank = if (mode == ShotMode.BANK || mode == ShotMode.KICK) reflectedRoute(cue.p, if (mode == ShotMode.BANK) pocket else contact, table, if (mode == ShotMode.BANK) 1 else 2) else emptyList()
        val cuePath = if (bank.isNotEmpty()) listOf(cue.p) + bank + listOf(if (mode == ShotMode.BANK) contact else target.p) else listOf(cue.p, contact)
        return ShotResult(cueEnd, objectEnd, contact, cuePath, listOf(target.p, objectEnd), angle, bank)
    }

    // Mirror-point construction gives a geometrically valid idealized cushion route.
    private fun reflectedRoute(start: V2, end: V2, b: TableBounds, cushions: Int): List<V2> {
        val mirrored = when (cushions) {
            1 -> listOf(V2(2*b.left-end.x,end.y), V2(2*b.right-end.x,end.y), V2(end.x,2*b.top-end.y), V2(end.x,2*b.bottom-end.y))
            else -> listOf(V2(2*b.left-end.x,2*b.top-end.y), V2(2*b.right-end.x,2*b.top-end.y), V2(2*b.left-end.x,2*b.bottom-end.y), V2(2*b.right-end.x,2*b.bottom-end.y))
        }
        val image = mirrored.minByOrNull { (it-start).length() } ?: end
        val d = image - start
        val points = mutableListOf<V2>()
        if (abs(d.x) > 0.001f) {
            val tLeft = (b.left-start.x)/d.x; val tRight = (b.right-start.x)/d.x
            val t = listOf(tLeft,tRight).filter { it > 0f && it < 1f }.minOrNull()
            if (t != null) points += V2(start.x+d.x*t, start.y+d.y*t)
        }
        if (abs(d.y) > 0.001f) {
            val tTop = (b.top-start.y)/d.y; val tBottom = (b.bottom-start.y)/d.y
            val t = listOf(tTop,tBottom).filter { it > 0f && it < 1f }.minOrNull()
            if (t != null) points += V2(start.x+d.x*t, start.y+d.y*t)
        }
        return points.sortedBy { (it-start).length() }.take(cushions)
    }
}
