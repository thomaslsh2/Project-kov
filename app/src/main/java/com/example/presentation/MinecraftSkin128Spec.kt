package com.example.presentation

/**
 * HD 128x128 Minecraft Skin UV Atlas Specification (2x standard 64x64 layout).
 * Supports jointed two-segment limbs (Upper/Lower Arm & Thigh/Shin) via vertical UV splitting.
 */
data class FaceUv(val u: Int, val v: Int, val w: Int, val h: Int)

data class BoxUvMap(
  val top: FaceUv,
  val bottom: FaceUv,
  val right: FaceUv,
  val left: FaceUv,
  val front: FaceUv,
  val back: FaceUv,
) {
  fun allFaces(): List<FaceUv> = listOf(top, bottom, right, left, front, back)

  /**
   * Splits a limb's BoxUvMap vertically into Upper (Shoulder/Hip -> Joint) and Lower (Joint -> Hand/Boot)
   * with seamless 1px joint caps so bent elbows and knees never show hollow gaps.
   */
  fun splitVertical(): Pair<BoxUvMap, BoxUvMap> {
    val upperH = front.h / 2
    val lowerH = front.h - upperH
    val jointCap = FaceUv(front.u, front.v + upperH - 1, front.w, 1)

    val upper =
      BoxUvMap(
        top = top,
        bottom = jointCap,
        right = FaceUv(right.u, right.v, right.w, upperH),
        front = FaceUv(front.u, front.v, front.w, upperH),
        left = FaceUv(left.u, left.v, left.w, upperH),
        back = FaceUv(back.u, back.v, back.w, upperH),
      )
    val lower =
      BoxUvMap(
        top = jointCap,
        bottom = bottom,
        right = FaceUv(right.u, right.v + upperH, right.w, lowerH),
        front = FaceUv(front.u, front.v + upperH, front.w, lowerH),
        left = FaceUv(left.u, left.v + upperH, left.w, lowerH),
        back = FaceUv(back.u, back.v + upperH, back.w, lowerH),
      )
    return upper to lower
  }
}

object MinecraftSkin128UvRegions {
  const val TEX_SIZE = 128

  fun standardBoxUv(u: Int, v: Int, w: Int, h: Int, d: Int): BoxUvMap =
    BoxUvMap(
      top = FaceUv(u + d, v, w, d),
      bottom = FaceUv(u + d + w, v, w, d),
      right = FaceUv(u, v + d, d, h),
      front = FaceUv(u + d, v + d, w, h),
      left = FaceUv(u + d + w, v + d, d, h),
      back = FaceUv(u + d + w + d, v + d, w, h),
    )

  // Head (16 x 16 x 16)
  val HEAD_BASE = standardBoxUv(0, 0, 16, 16, 16)
  val HEAD_OVERLAY = standardBoxUv(64, 0, 16, 16, 16)

  // Torso (16 x 24 x 8)
  val TORSO_BASE = standardBoxUv(32, 32, 16, 24, 8)
  val TORSO_OVERLAY = standardBoxUv(32, 64, 16, 24, 8)

  // Slim Arms (6 x 24 x 8 — Alex 128x128 HD standard)
  val RIGHT_ARM_SLIM_BASE = standardBoxUv(80, 32, 6, 24, 8)
  val RIGHT_ARM_SLIM_OVERLAY = standardBoxUv(80, 64, 6, 24, 8)
  val LEFT_ARM_SLIM_BASE = standardBoxUv(64, 96, 6, 24, 8)
  val LEFT_ARM_SLIM_OVERLAY = standardBoxUv(96, 96, 6, 24, 8)

  // Legs (8 x 24 x 8)
  val RIGHT_LEG_BASE = standardBoxUv(0, 32, 8, 24, 8)
  val RIGHT_LEG_OVERLAY = standardBoxUv(0, 64, 8, 24, 8)
  val LEFT_LEG_BASE = standardBoxUv(32, 96, 8, 24, 8)
  val LEFT_LEG_OVERLAY = standardBoxUv(0, 96, 8, 24, 8)

  fun allBaseAndOverlayBoxes(): List<BoxUvMap> =
    listOf(
      HEAD_BASE,
      HEAD_OVERLAY,
      TORSO_BASE,
      TORSO_OVERLAY,
      RIGHT_ARM_SLIM_BASE,
      RIGHT_ARM_SLIM_OVERLAY,
      LEFT_ARM_SLIM_BASE,
      LEFT_ARM_SLIM_OVERLAY,
      RIGHT_LEG_BASE,
      RIGHT_LEG_OVERLAY,
      LEFT_LEG_BASE,
      LEFT_LEG_OVERLAY,
    )
}

/**
 * HD 128x128 Gear & UMP45 Weapon Texture Atlas UV Regions (exact 2x HD pixel density).
 */
object GearAndWeapon128UvRegions {
  val HELM_FAST = MinecraftSkin128UvRegions.standardBoxUv(0, 0, 18, 8, 18)
  val HELM_ALTYN = MinecraftSkin128UvRegions.standardBoxUv(0, 26, 18, 10, 18)
  val ALTYN_VISOR = MinecraftSkin128UvRegions.standardBoxUv(56, 92, 14, 6, 2)

  val ARMOR_SLICK = MinecraftSkin128UvRegions.standardBoxUv(0, 54, 18, 14, 10)
  val ARMOR_HEAVY = MinecraftSkin128UvRegions.standardBoxUv(0, 78, 18, 14, 10)
  val PAULDRON = MinecraftSkin128UvRegions.standardBoxUv(56, 54, 8, 8, 10)

  val CHEST_RIG = MinecraftSkin128UvRegions.standardBoxUv(56, 72, 16, 10, 10)

  val PACK_COURIER = MinecraftSkin128UvRegions.standardBoxUv(72, 0, 12, 16, 6)
  val PACK_RAID = MinecraftSkin128UvRegions.standardBoxUv(72, 22, 14, 20, 8)

  val UMP_RECEIVER = MinecraftSkin128UvRegions.standardBoxUv(0, 102, 20, 6, 4)
  val UMP_STOCK = MinecraftSkin128UvRegions.standardBoxUv(0, 112, 12, 6, 2)
  val UMP_GRIP = MinecraftSkin128UvRegions.standardBoxUv(28, 112, 4, 8, 4)
  val UMP_MAG_STD = MinecraftSkin128UvRegions.standardBoxUv(56, 100, 4, 12, 4)
  val UMP_MAG_AP = MinecraftSkin128UvRegions.standardBoxUv(72, 100, 4, 12, 4)
  val MOD_OPTIC_HOLO = MinecraftSkin128UvRegions.standardBoxUv(88, 92, 6, 4, 4)
  val MOD_OPTIC_ACOG = MinecraftSkin128UvRegions.standardBoxUv(88, 100, 12, 4, 4)
  val MOD_SUPPRESSOR = MinecraftSkin128UvRegions.standardBoxUv(88, 108, 12, 4, 4)
  val MOD_COMPENSATOR = MinecraftSkin128UvRegions.standardBoxUv(88, 116, 4, 4, 4)
  val MOD_FOREGRIP = MinecraftSkin128UvRegions.standardBoxUv(104, 116, 4, 6, 2)

  fun allBoxes(): List<BoxUvMap> =
    listOf(
      HELM_FAST,
      HELM_ALTYN,
      ALTYN_VISOR,
      ARMOR_SLICK,
      ARMOR_HEAVY,
      PAULDRON,
      CHEST_RIG,
      PACK_COURIER,
      PACK_RAID,
      UMP_RECEIVER,
      UMP_STOCK,
      UMP_GRIP,
      UMP_MAG_STD,
      UMP_MAG_AP,
      MOD_OPTIC_HOLO,
      MOD_OPTIC_ACOG,
      MOD_SUPPRESSOR,
      MOD_COMPENSATOR,
      MOD_FOREGRIP,
    )
}

/**
 * Pure Kotlin 128x128 ARGB pixel canvas with alpha-blended highlight & shading helpers.
 */
class PixelCanvas128 {
  val pixels = IntArray(128 * 128) { 0x00000000 }

  fun set(x: Int, y: Int, argb: Int) {
    if (x in 0..127 && y in 0..127) {
      pixels[y * 128 + x] = argb
    }
  }

  fun blendPixel(x: Int, y: Int, argb: Int) {
    if (x !in 0..127 || y !in 0..127) return
    val srcA = (argb ushr 24) and 0xFF
    if (srcA == 255) {
      set(x, y, argb)
      return
    }
    if (srcA == 0) return
    val dst = pixels[y * 128 + x]
    val dstA = (dst ushr 24) and 0xFF
    if (dstA == 0) {
      set(x, y, argb)
      return
    }
    val inv = 255 - srcA
    val r = (((argb ushr 16) and 0xFF) * srcA + ((dst ushr 16) and 0xFF) * inv) / 255
    val g = (((argb ushr 8) and 0xFF) * srcA + ((dst ushr 8) and 0xFF) * inv) / 255
    val b = ((argb and 0xFF) * srcA + (dst and 0xFF) * inv) / 255
    val a = (srcA + (dstA * inv) / 255).coerceIn(0, 255)
    pixels[y * 128 + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
  }

  fun fillRect(x: Int, y: Int, w: Int, h: Int, argb: Int) {
    for (py in y until (y + h)) {
      for (px in x until (x + w)) {
        set(px, py, argb)
      }
    }
  }

  fun fillBoxAllFaces(box: BoxUvMap, argb: Int) {
    for (face in box.allFaces()) {
      fillRect(face.u, face.v, face.w, face.h, argb)
    }
  }

  fun drawCheckerBorder(face: FaceUv, mainColor: Int, edgeColor: Int) {
    fillRect(face.u, face.v, face.w, face.h, mainColor)
    for (x in face.u until (face.u + face.w)) {
      set(x, face.v, edgeColor)
      set(x, face.v + face.h - 1, edgeColor)
    }
    for (y in face.v until (face.v + face.h)) {
      set(face.u, y, edgeColor)
      set(face.u + face.w - 1, y, edgeColor)
    }
  }

  fun drawVerticalLines(face: FaceUv, stride: Int, color: Int, startOffset: Int = 1) {
    var x = face.u + startOffset
    while (x < face.u + face.w) {
      for (y in face.v until (face.v + face.h)) {
        set(x, y, color)
      }
      x += stride
    }
  }
}
