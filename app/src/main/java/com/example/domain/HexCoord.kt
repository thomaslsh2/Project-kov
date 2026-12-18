package com.example.domain

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Pure Kotlin immutable Axial Hex coordinate (Red Blob Games standard).
 * Zero Android/Unity dependencies.
 */
data class HexCoord(val q: Int, val r: Int) {
  val s: Int
    get() = -q - r

  operator fun plus(other: HexCoord): HexCoord = HexCoord(q + other.q, r + other.r)

  operator fun minus(other: HexCoord): HexCoord = HexCoord(q - other.q, r - other.r)

  fun neighbor(dirIndex: Int): HexCoord {
    val idx = ((dirIndex % 6) + 6) % 6
    return this + DIRECTIONS[idx]
  }

  fun neighbors(): List<HexCoord> = DIRECTIONS.map { this + it }

  fun distanceTo(other: HexCoord): Int =
    (abs(q - other.q) + abs(r - other.r) + abs(s - other.s)) / 2

  companion object {
    // Pointy-top 6 directions starting East-ish clockwise in XZ plane:
    // 0:(+1,0), 1:(+1,-1), 2:(0,-1), 3:(-1,0), 4:(-1,+1), 5:(0,+1)
    val DIRECTIONS =
      listOf(
        HexCoord(1, 0),
        HexCoord(1, -1),
        HexCoord(0, -1),
        HexCoord(-1, 0),
        HexCoord(-1, 1),
        HexCoord(0, 1),
      )

    private val SQRT3 = sqrt(3f)

    fun hexToWorldXZ(hex: HexCoord, outerRadius: Float = 1.0f): Pair<Float, Float> {
      val x = outerRadius * SQRT3 * (hex.q + hex.r / 2f)
      val z = outerRadius * 1.5f * hex.r
      return x to z
    }

    fun worldXZToHex(x: Float, z: Float, outerRadius: Float = 1.0f): HexCoord {
      val qf = ((SQRT3 / 3f) * x - (1f / 3f) * z) / outerRadius
      val rf = ((2f / 3f) * z) / outerRadius
      return axialRound(qf, rf)
    }

    fun axialRound(qf: Float, rf: Float): HexCoord {
      val sf = -qf - rf
      var rq = qf.roundToInt()
      var rr = rf.roundToInt()
      val rs = sf.roundToInt()

      val qDiff = abs(rq - qf)
      val rDiff = abs(rr - rf)
      val sDiff = abs(rs - sf)

      if (qDiff > rDiff && qDiff > sDiff) {
        rq = -rr - rs
      } else if (rDiff > sDiff) {
        rr = -rq - rs
      }
      return HexCoord(rq, rr)
    }

    /** Edge outward normal in XZ plane for direction index 0..5. */
    fun edgeNormalXZ(dirIndex: Int): Pair<Float, Float> {
      val neighbor = DIRECTIONS[((dirIndex % 6) + 6) % 6]
      val (nx, nz) = hexToWorldXZ(neighbor, 1.0f)
      val len = sqrt(nx * nx + nz * nz)
      return if (len > 0.0001f) (nx / len) to (nz / len) else 1f to 0f
    }
  }
}
