package com.example.presentation

import android.graphics.Bitmap
import android.graphics.LightingColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.example.domain.GearSlot
import com.example.domain.TDollArchetype
import com.example.domain.UnitRuntimeState
import com.example.domain.WeaponModSlot
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
  operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)

  operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)

  operator fun times(s: Float) = Vec3(x * s, y * s, z * s)

  fun rotateX(rad: Float): Vec3 {
    val c = cos(rad)
    val s = sin(rad)
    return Vec3(x, y * c - z * s, y * s + z * c)
  }

  fun rotateY(rad: Float): Vec3 {
    val c = cos(rad)
    val s = sin(rad)
    // Angle 0 points along +X; positive rad turns toward +Z
    return Vec3(x * c - z * s, y, x * s + z * c)
  }

  fun rotateZ(rad: Float): Vec3 {
    val c = cos(rad)
    val s = sin(rad)
    return Vec3(x * c - y * s, x * s + y * c, z)
  }

  fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z

  fun normalized(): Vec3 {
    val len = sqrt(x * x + y * y + z * z)
    return if (len > 0.0001f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
  }
}

private data class TexturedQuad3D(
  val tl: Vec3,
  val tr: Vec3,
  val br: Vec3,
  val bl: Vec3,
  val outwardNormal: Vec3,
  val faceBitmap: Bitmap,
  val isEmissive: Boolean = false,
  val shellGroup: String? = null,
  val layerOrder: Int = 0,
  val drawOutline: Boolean = true,
)

private data class VisibleQuad(
  val quad: TexturedQuad3D,
  val pTL: Offset,
  val pTR: Offset,
  val pBR: Offset,
  val pBL: Offset,
  val sortDepth: Float,
)

private val TOON_LIGHT_DIR = Vec3(-0.42f, 0.84f, -0.34f).normalized()

/**
 * Caches HD 128x128 Android Bitmaps and pre-sliced UV face Bitmaps for crisp nearest-neighbor rendering.
 */
object PixelAtlasBitmapCache {
  private val fullSheetCache = mutableMapOf<String, Bitmap>()
  private val faceSliceCache = mutableMapOf<String, Bitmap?>()

  fun getSkinSheetBitmap(archetype: TDollArchetype, isEnemy: Boolean): Bitmap {
    val key = "skin128_${archetype.name}_$isEnemy"
    return fullSheetCache.getOrPut(key) {
      val pixels = MinecraftSkinCatalog.getSkinPixels(archetype, isEnemy)
      Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888)
    }
  }

  fun getGearAndWeaponSheetBitmap(): Bitmap =
    fullSheetCache.getOrPut("gear_weapon_atlas_128") {
      val pixels = MinecraftSkinCatalog.getGearAndWeaponAtlasPixels()
      Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888)
    }

  fun getFaceBitmap(sheetKey: String, sheet: Bitmap, uv: FaceUv): Bitmap? {
    val cacheKey = "${sheetKey}_${uv.u}_${uv.v}_${uv.w}_${uv.h}"
    if (faceSliceCache.containsKey(cacheKey)) {
      return faceSliceCache[cacheKey]
    }
    if (uv.u < 0 || uv.v < 0 || uv.u + uv.w > 128 || uv.v + uv.h > 128 || uv.w <= 0 || uv.h <= 0) {
      faceSliceCache[cacheKey] = null
      return null
    }
    val sub = Bitmap.createBitmap(sheet, uv.u, uv.v, uv.w, uv.h)
    var hasVisiblePixel = false
    val buf = IntArray(uv.w * uv.h)
    sub.getPixels(buf, 0, uv.w, 0, 0, uv.w, uv.h)
    for (px in buf) {
      if ((px ushr 24) > 0) {
        hasVisiblePixel = true
        break
      }
    }
    val result = if (hasVisiblePixel) sub else null
    faceSliceCache[cacheKey] = result
    return result
  }
}

/**
 * HD 128x128 Articulated Minecraft-Style 3D Renderer:
 * - Mo' Bends style 2-segment jointed arms (upper arm + elbow + forearm) & legs (thigh + knee + shin)
 * - Multi-layered hair (base shading + Layer 2 bangs + sculpted 3D side locks & back wave flow)
 * - Contoured chest/bust & flared pleated skirt over upper thighs
 * - 128x128 pixel-density matched Tactical Gear & UMP45 Firearm + 4 Attachment Sockets
 */
object SdCharacter3DRenderer {
  // 128x128 HD pixel scale: 64px tall character = 0.992f world units
  private const val PX = 0.0155f

  private val litPaint =
    Paint().apply {
      isFilterBitmap = false
      isAntiAlias = false
    }

  private val shadedPaint =
    Paint().apply {
      isFilterBitmap = false
      isAntiAlias = false
      colorFilter = LightingColorFilter(0xFFD2CCE2.toInt(), 0)
    }

  private val outlinePaint =
    Paint().apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.0f
      color = 0x2A2A2D43
      isAntiAlias = true
    }

  fun drawUnit3D(
    scope: DrawScope,
    unit: UnitRuntimeState,
    baseWorldX: Float,
    baseWorldY: Float,
    baseWorldZ: Float,
    animTimeSec: Float,
    project: (Vec3) -> Offset,
    depthOf: (Vec3) -> Float,
    scalePx: Float,
    showOverlayLayer: Boolean = true,
  ) {
    val quads = mutableListOf<TexturedQuad3D>()

    val skinKey = "skin128_${unit.archetype.name}_${unit.isEnemy}"
    val skinSheet = PixelAtlasBitmapCache.getSkinSheetBitmap(unit.archetype, unit.isEnemy)
    val gearKey = "gear_weapon_atlas_128"
    val gearSheet = PixelAtlasBitmapCache.getGearAndWeaponSheetBitmap()

    val isCrouched = unit.isCrouchedInCover
    val walkPhase = if (unit.isMoving) animTimeSec * 12.0f else animTimeSec * 2.2f
    val idleBob = if (unit.isMoving) abs(sin(walkPhase)) * 1.4f * PX else sin(walkPhase) * 0.6f * PX

    val bodyYaw = unit.facingAngleRad
    val aimYaw = unit.aimAngleRad
    val origin = Vec3(baseWorldX, baseWorldY, baseWorldZ)

    fun toWorldBody(local: Vec3): Vec3 = origin + local.rotateY(bodyYaw)
    fun toWorldAim(local: Vec3): Vec3 = origin + local.rotateY(aimYaw)

    val uv = MinecraftSkin128UvRegions
    val guv = GearAndWeapon128UvRegions

    // --- 1. ARTICULATED LEGS WITH KNEE JOINTS (Lowered cute chibi height: 9.5 + 9.5 px) ---
    val legUpperLen = 9.5f * PX
    val legLowerLen = 9.5f * PX
    val hipY: Float
    val rThighPitch: Float
    val rKneeBend: Float
    val lThighPitch: Float
    val lKneeBend: Float

    when {
      isCrouched -> {
        hipY = 13.8f * PX
        rThighPitch = 1.12f
        rKneeBend = -1.08f
        lThighPitch = 0.18f
        lKneeBend = -1.28f
      }
      unit.isMoving -> {
        hipY = 18.0f * PX + idleBob
        val swing = sin(walkPhase) * 0.62f
        rThighPitch = swing
        rKneeBend = -max(0.14f, -sin(walkPhase - 0.55f) * 0.92f)
        lThighPitch = -swing
        lKneeBend = -max(0.14f, sin(walkPhase - 0.55f) * 0.92f)
      }
      else -> {
        hipY = 18.6f * PX
        rThighPitch = 0.08f
        rKneeBend = -0.14f
        lThighPitch = -0.06f
        lKneeBend = -0.08f
      }
    }

    addJointedLimb(
      out = quads,
      rootPivot = Vec3(0f, hipY, 4.1f * PX),
      upperLen = legUpperLen,
      lowerLen = legLowerLen,
      sizeX = 8f * PX,
      sizeZ = 8f * PX,
      upperPitchZ = rThighPitch,
      upperYawY = 0f,
      lowerBendZ = rKneeBend,
      lowerYawY = 0f,
      boxUv = uv.RIGHT_LEG_BASE,
      sheetKey = skinKey,
      sheet = skinSheet,
      worldTransform = ::toWorldBody,
      shellPrefix = "R_LEG",
      isOverlay = false,
    )
    addJointedLimb(
      out = quads,
      rootPivot = Vec3(0f, hipY, -4.1f * PX),
      upperLen = legUpperLen,
      lowerLen = legLowerLen,
      sizeX = 8f * PX,
      sizeZ = 8f * PX,
      upperPitchZ = lThighPitch,
      upperYawY = 0f,
      lowerBendZ = lKneeBend,
      lowerYawY = 0f,
      boxUv = uv.LEFT_LEG_BASE,
      sheetKey = skinKey,
      sheet = skinSheet,
      worldTransform = ::toWorldBody,
      shellPrefix = "L_LEG",
      isOverlay = false,
    )

    if (showOverlayLayer) {
      addJointedLimb(
        out = quads,
        rootPivot = Vec3(0f, hipY, 4.1f * PX),
        upperLen = legUpperLen,
        lowerLen = legLowerLen,
        sizeX = 8.9f * PX,
        sizeZ = 8.9f * PX,
        upperPitchZ = rThighPitch,
        upperYawY = 0f,
        lowerBendZ = rKneeBend,
        lowerYawY = 0f,
        boxUv = uv.RIGHT_LEG_OVERLAY,
        sheetKey = skinKey,
        sheet = skinSheet,
        worldTransform = ::toWorldBody,
        shellPrefix = "R_LEG",
        isOverlay = true,
      )
      addJointedLimb(
        out = quads,
        rootPivot = Vec3(0f, hipY, -4.1f * PX),
        upperLen = legUpperLen,
        lowerLen = legLowerLen,
        sizeX = 8.9f * PX,
        sizeZ = 8.9f * PX,
        upperPitchZ = lThighPitch,
        upperYawY = 0f,
        lowerBendZ = lKneeBend,
        lowerYawY = 0f,
        boxUv = uv.LEFT_LEG_OVERLAY,
        sheetKey = skinKey,
        sheet = skinSheet,
        worldTransform = ::toWorldBody,
        shellPrefix = "L_LEG",
        isOverlay = true,
      )
    }

    // --- 2. LOWERED CONTOURED TORSO, BUST SCULPTING & FLARED PLEATED SKIRT (20 px height) ---
    val torsoCenterY = hipY + 10.0f * PX + (if (isCrouched) 0f else idleBob * 0.4f)
    addTexturedBox(
      out = quads,
      center = Vec3(0f, torsoCenterY, 0f),
      size = Vec3(7.6f * PX, 20.0f * PX, 15.2f * PX),
      boxUv = uv.TORSO_BASE,
      sheetKey = skinKey,
      sheet = skinSheet,
      transform = ::toWorldAim,
      shellGroup = "TORSO",
      layerOrder = 0,
      drawOutline = true,
    )

    // Dual-Curve Female Bust / Chest Contour (rounded left/right shirt contour framing the necktie)
    val bustRightUv =
      BoxUvMap(
        top = FaceUv(uv.TORSO_BASE.front.u + 2, uv.TORSO_BASE.front.v + 4, 5, 2),
        bottom = FaceUv(uv.TORSO_BASE.front.u + 2, uv.TORSO_BASE.front.v + 7, 5, 2),
        right = FaceUv(uv.TORSO_BASE.right.u + 1, uv.TORSO_BASE.right.v + 4, 3, 5),
        left = FaceUv(uv.TORSO_BASE.front.u + 6, uv.TORSO_BASE.front.v + 4, 2, 5),
        front = FaceUv(uv.TORSO_BASE.front.u + 2, uv.TORSO_BASE.front.v + 4, 5, 5),
        back = FaceUv(uv.TORSO_BASE.front.u + 2, uv.TORSO_BASE.front.v + 4, 5, 5),
      )
    val bustLeftUv =
      BoxUvMap(
        top = FaceUv(uv.TORSO_BASE.front.u + 9, uv.TORSO_BASE.front.v + 4, 5, 2),
        bottom = FaceUv(uv.TORSO_BASE.front.u + 9, uv.TORSO_BASE.front.v + 7, 5, 2),
        right = FaceUv(uv.TORSO_BASE.front.u + 8, uv.TORSO_BASE.front.v + 4, 2, 5),
        left = FaceUv(uv.TORSO_BASE.left.u + 4, uv.TORSO_BASE.left.v + 4, 3, 5),
        front = FaceUv(uv.TORSO_BASE.front.u + 9, uv.TORSO_BASE.front.v + 4, 5, 5),
        back = FaceUv(uv.TORSO_BASE.front.u + 9, uv.TORSO_BASE.front.v + 4, 5, 5),
      )
    addTexturedBox(
      out = quads,
      center = Vec3(0f, 0f, 0f),
      size = Vec3(2.6f * PX, 4.6f * PX, 5.4f * PX),
      boxUv = bustRightUv,
      sheetKey = skinKey,
      sheet = skinSheet,
      transform = { local ->
        toWorldAim(Vec3(4.2f * PX, torsoCenterY + 3.0f * PX, 3.2f * PX) + local.rotateZ(-0.22f).rotateY(0.12f))
      },
      drawOutline = false,
    )
    addTexturedBox(
      out = quads,
      center = Vec3(0f, 0f, 0f),
      size = Vec3(2.6f * PX, 4.6f * PX, 5.4f * PX),
      boxUv = bustLeftUv,
      sheetKey = skinKey,
      sheet = skinSheet,
      transform = { local ->
        toWorldAim(Vec3(4.2f * PX, torsoCenterY + 3.0f * PX, -3.2f * PX) + local.rotateZ(-0.22f).rotateY(-0.12f))
      },
      drawOutline = false,
    )

    if (showOverlayLayer) {
      addTexturedBox(
        out = quads,
        center = Vec3(0f, torsoCenterY, 0f),
        size = Vec3(8.6f * PX, 20.4f * PX, 16.4f * PX),
        boxUv = uv.TORSO_OVERLAY,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldAim,
        shellGroup = "TORSO",
        layerOrder = 1,
        drawOutline = false,
      )

      // 3D Open Tactical Jacket Front Panels framing white shirt & bust
      val lapelR = FaceUv(uv.TORSO_OVERLAY.front.u, uv.TORSO_OVERLAY.front.v + 1, 4, 14)
      val lapelL = FaceUv(uv.TORSO_OVERLAY.front.u + 12, uv.TORSO_OVERLAY.front.v + 1, 4, 14)
      val lapelBoxR = BoxUvMap(lapelR, lapelR, lapelR, lapelR, lapelR, lapelR)
      val lapelBoxL = BoxUvMap(lapelL, lapelL, lapelL, lapelL, lapelL, lapelL)
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.6f * PX, 11.4f * PX, 4.4f * PX),
        boxUv = lapelBoxR,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(4.6f * PX, torsoCenterY + 2.0f * PX, 5.8f * PX) + local.rotateY(-0.14f))
        },
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.6f * PX, 11.4f * PX, 4.4f * PX),
        boxUv = lapelBoxL,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(4.6f * PX, torsoCenterY + 2.0f * PX, -5.8f * PX) + local.rotateY(0.14f))
        },
        drawOutline = false,
      )

      // 3D Raised Jacket Collar around shoulders & back of neck + Waist Belt Hip Pouch
      val collarUv = FaceUv(uv.TORSO_OVERLAY.back.u + 2, uv.TORSO_OVERLAY.back.v, 12, 3)
      val collarBox = BoxUvMap(collarUv, collarUv, collarUv, collarUv, collarUv, collarUv)
      addTexturedBox(
        out = quads,
        center = Vec3(-2.4f * PX, torsoCenterY + 10.1f * PX, 0f),
        size = Vec3(5.6f * PX, 2.8f * PX, 16.8f * PX),
        boxUv = collarBox,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldAim,
        drawOutline = false,
      )
      val pouchUv = FaceUv(uv.TORSO_BASE.front.u + 5, uv.TORSO_BASE.front.v + 15, 6, 3)
      val pouchBox = BoxUvMap(pouchUv, pouchUv, pouchUv, pouchUv, pouchUv, pouchUv)
      addTexturedBox(
        out = quads,
        center = Vec3(0.4f * PX, torsoCenterY - 3.6f * PX, -8.8f * PX),
        size = Vec3(4.2f * PX, 3.4f * PX, 2.2f * PX),
        boxUv = pouchBox,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldBody,
        drawOutline = false,
      )
      // Flared 3D Tactical Pleated Skirt Panels angled outward over upper thighs
      val skirtFrontUv = FaceUv(uv.TORSO_BASE.front.u, uv.TORSO_BASE.front.v + 17, 16, 7)
      val skirtBackUv = FaceUv(uv.TORSO_BASE.back.u, uv.TORSO_BASE.back.v + 17, 16, 7)
      val skirtSideUv = FaceUv(uv.TORSO_BASE.right.u, uv.TORSO_BASE.right.v + 17, 8, 7)
      val skirtBoxFront = BoxUvMap(skirtFrontUv, skirtFrontUv, skirtSideUv, skirtSideUv, skirtFrontUv, skirtBackUv)
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.6f * PX, 6.4f * PX, 16.8f * PX),
        boxUv = skirtBoxFront,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldBody(Vec3(4.4f * PX, torsoCenterY - 8.6f * PX, 0f) + local.rotateZ(0.26f))
        },
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.6f * PX, 6.4f * PX, 16.8f * PX),
        boxUv = skirtBoxFront,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldBody(Vec3(-4.4f * PX, torsoCenterY - 8.6f * PX, 0f) + local.rotateZ(-0.26f))
        },
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(9.4f * PX, 6.4f * PX, 1.6f * PX),
        boxUv = skirtBoxFront,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldBody(Vec3(0f, torsoCenterY - 8.6f * PX, 8.4f * PX) + local.rotateX(-0.22f))
        },
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(9.4f * PX, 6.4f * PX, 1.6f * PX),
        boxUv = skirtBoxFront,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldBody(Vec3(0f, torsoCenterY - 8.6f * PX, -8.4f * PX) + local.rotateX(0.22f))
        },
        drawOutline = false,
      )
    }

    // --- 3. 128x128 TACTICAL GEAR (Armor, Chest Rig, Backpack) ---
    val equippedArmor = unit.loadout.gear[GearSlot.ARMOR]
    if (equippedArmor != null) {
      val heavy = equippedArmor.id.contains("hex4")
      val armorUv = if (heavy) guv.ARMOR_HEAVY else guv.ARMOR_SLICK
      addTexturedBox(
        out = quads,
        center = Vec3(0.4f * PX, torsoCenterY + 1.8f * PX, 0f),
        size = Vec3(if (heavy) 11.2f * PX else 10.2f * PX, 12.2f * PX, if (heavy) 18.6f * PX else 17.8f * PX),
        boxUv = armorUv,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
      if (heavy) {
        addTexturedBox(
          out = quads,
          center = Vec3(0f, torsoCenterY + 6.6f * PX, 12.2f * PX),
          size = Vec3(9.2f * PX, 6.8f * PX, 7.2f * PX),
          boxUv = guv.PAULDRON,
          sheetKey = gearKey,
          sheet = gearSheet,
          transform = ::toWorldAim,
        )
        addTexturedBox(
          out = quads,
          center = Vec3(0f, torsoCenterY + 6.6f * PX, -12.2f * PX),
          size = Vec3(9.2f * PX, 6.8f * PX, 7.2f * PX),
          boxUv = guv.PAULDRON,
          sheetKey = gearKey,
          sheet = gearSheet,
          transform = ::toWorldAim,
        )
      }
    }

    if (unit.loadout.gear.containsKey(GearSlot.RIG)) {
      addTexturedBox(
        out = quads,
        center = Vec3(1.5f * PX, torsoCenterY - 0.8f * PX, 0f),
        size = Vec3(9.8f * PX, 8.2f * PX, 17.2f * PX),
        boxUv = guv.CHEST_RIG,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
    }

    val equippedPack = unit.loadout.gear[GearSlot.BACKPACK]
    if (equippedPack != null) {
      val bigPack = equippedPack.extraBagCols > 0
      addTexturedBox(
        out = quads,
        center = Vec3(if (bigPack) -8.4f * PX else -7.4f * PX, torsoCenterY + 0.8f * PX, 0f),
        size = Vec3(if (bigPack) 8.0f * PX else 6.0f * PX, if (bigPack) 17.2f * PX else 14.0f * PX, if (bigPack) 14.4f * PX else 12.0f * PX),
        boxUv = if (bigPack) guv.PACK_RAID else guv.PACK_COURIER,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
    }

    // --- 4. ARTICULATED SLIM ARMS WITH ELBOW JOINTS (6 x 20.4 x 8 px split 10.2+10.2) ---
    val shoulderY = torsoCenterY + 7.6f * PX
    val armUpperLen = 10.2f * PX
    val armLowerLen = 10.2f * PX
    val rArmUpperPitch = 0.50f
    val rArmElbowBend = 0.96f
    val lArmUpperPitch = 0.56f + (if (unit.isMoving) sin(walkPhase) * 0.08f else 0f)
    val lArmElbowBend = 0.88f

    addJointedLimb(
      out = quads,
      rootPivot = Vec3(0f, shoulderY, 10.6f * PX),
      upperLen = armUpperLen,
      lowerLen = armLowerLen,
      sizeX = 7.6f * PX,
      sizeZ = 6f * PX,
      upperPitchZ = rArmUpperPitch,
      upperYawY = -0.08f,
      lowerBendZ = rArmElbowBend,
      lowerYawY = -0.04f,
      boxUv = uv.RIGHT_ARM_SLIM_BASE,
      sheetKey = skinKey,
      sheet = skinSheet,
      worldTransform = ::toWorldAim,
      shellPrefix = "R_ARM",
      isOverlay = false,
    )
    addJointedLimb(
      out = quads,
      rootPivot = Vec3(0f, shoulderY, -10.6f * PX),
      upperLen = armUpperLen,
      lowerLen = armLowerLen,
      sizeX = 7.6f * PX,
      sizeZ = 6f * PX,
      upperPitchZ = lArmUpperPitch,
      upperYawY = 0.28f,
      lowerBendZ = lArmElbowBend,
      lowerYawY = 0.34f,
      boxUv = uv.LEFT_ARM_SLIM_BASE,
      sheetKey = skinKey,
      sheet = skinSheet,
      worldTransform = ::toWorldAim,
      shellPrefix = "L_ARM",
      isOverlay = false,
    )

    if (showOverlayLayer) {
      addJointedLimb(
        out = quads,
        rootPivot = Vec3(0f, shoulderY, 10.6f * PX),
        upperLen = armUpperLen,
        lowerLen = armLowerLen,
        sizeX = 8.6f * PX,
        sizeZ = 7f * PX,
        upperPitchZ = rArmUpperPitch,
        upperYawY = -0.08f,
        lowerBendZ = rArmElbowBend,
        lowerYawY = -0.04f,
        boxUv = uv.RIGHT_ARM_SLIM_OVERLAY,
        sheetKey = skinKey,
        sheet = skinSheet,
        worldTransform = ::toWorldAim,
        shellPrefix = "R_ARM",
        isOverlay = true,
      )
      addJointedLimb(
        out = quads,
        rootPivot = Vec3(0f, shoulderY, -10.6f * PX),
        upperLen = armUpperLen,
        lowerLen = armLowerLen,
        sizeX = 8.6f * PX,
        sizeZ = 7f * PX,
        upperPitchZ = lArmUpperPitch,
        upperYawY = 0.28f,
        lowerBendZ = lArmElbowBend,
        lowerYawY = 0.34f,
        boxUv = uv.LEFT_ARM_SLIM_OVERLAY,
        sheetKey = skinKey,
        sheet = skinSheet,
        worldTransform = ::toWorldAim,
        shellPrefix = "L_ARM",
        isOverlay = true,
      )
    }

    // --- 5. ROUNDED MULTI-LAYER SD HEAD + CROWN DOME + AHOGE + SCULPTED HAIR LOCKS ---
    val headScale = 1.20f
    val headSize = 16f * PX * headScale
    val headY = torsoCenterY + 9.8f * PX + headSize * 0.5f

    addTexturedBox(
      out = quads,
      center = Vec3(0f, headY, 0f),
      size = Vec3(headSize, headSize, headSize),
      boxUv = uv.HEAD_BASE,
      sheetKey = skinKey,
      sheet = skinSheet,
      transform = ::toWorldAim,
      shellGroup = "HEAD",
      layerOrder = 0,
      drawOutline = true,
    )

    if (showOverlayLayer) {
      val ovSize = 17.6f * PX * headScale
      addTexturedBox(
        out = quads,
        center = Vec3(0f, headY, 0f),
        size = Vec3(ovSize, ovSize, ovSize),
        boxUv = uv.HEAD_OVERLAY,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldAim,
        shellGroup = "HEAD",
        layerOrder = 1,
        drawOutline = false,
      )

      // Stepped 2-tier Rounded Crown Dome Cap (breaks flat cube top into soft rounded anime silhouette)
      val crownFace = FaceUv(uv.HEAD_OVERLAY.top.u + 2, uv.HEAD_OVERLAY.top.v + 2, 12, 12)
      val crownRimFace = FaceUv(uv.HEAD_OVERLAY.front.u + 2, uv.HEAD_OVERLAY.front.v + 1, 12, 3)
      val crownBox = BoxUvMap(crownFace, crownFace, crownRimFace, crownRimFace, crownRimFace, crownRimFace)
      addTexturedBox(
        out = quads,
        center = Vec3(0f, headY + ovSize * 0.5f + 0.8f * PX, 0f),
        size = Vec3(14.8f * PX * headScale, 2.0f * PX, 14.8f * PX * headScale),
        boxUv = crownBox,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldAim,
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(-0.3f * PX, headY + ovSize * 0.5f + 2.0f * PX, 0f),
        size = Vec3(10.6f * PX * headScale, 1.4f * PX, 10.6f * PX * headScale),
        boxUv = crownBox,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldAim,
        drawOutline = false,
      )

      // Soft Rounded Side Temple Hair Volume Cushions (adds lateral fullness beyond rectangular box)
      val sideVolR = FaceUv(uv.HEAD_OVERLAY.right.u + 2, uv.HEAD_OVERLAY.right.v + 2, 11, 10)
      val sideVolL = FaceUv(uv.HEAD_OVERLAY.left.u + 3, uv.HEAD_OVERLAY.left.v + 2, 11, 10)
      val sideVolBoxR = BoxUvMap(sideVolR, sideVolR, sideVolR, sideVolR, sideVolR, sideVolR)
      val sideVolBoxL = BoxUvMap(sideVolL, sideVolL, sideVolL, sideVolL, sideVolL, sideVolL)
      addTexturedBox(
        out = quads,
        center = Vec3(-0.8f * PX, headY + 0.6f * PX, ovSize * 0.5f + 0.4f * PX),
        size = Vec3(12.2f * PX * headScale, 11.4f * PX * headScale, 1.8f * PX),
        boxUv = sideVolBoxR,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldAim,
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(-0.8f * PX, headY + 0.6f * PX, -ovSize * 0.5f - 0.4f * PX),
        size = Vec3(12.2f * PX * headScale, 11.4f * PX * headScale, 1.8f * PX),
        boxUv = sideVolBoxL,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = ::toWorldAim,
        drawOutline = false,
      )

      // Cute 2-Segment Ahoge / Stray Hair Sprout on Crown Top (잔머리/바보털)
      val ahogeUv = FaceUv(uv.HEAD_OVERLAY.top.u + 4, uv.HEAD_OVERLAY.top.v + 4, 4, 4)
      val ahogeBox = BoxUvMap(ahogeUv, ahogeUv, ahogeUv, ahogeUv, ahogeUv, ahogeUv)
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.5f * PX, 4.2f * PX, 1.5f * PX),
        boxUv = ahogeBox,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(-0.5f * PX, headY + ovSize * 0.5f + 4.0f * PX, 0.4f * PX) + local.rotateZ(0.45f).rotateX(0.18f))
        },
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.2f * PX, 3.2f * PX, 1.2f * PX),
        boxUv = ahogeBox,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(-2.6f * PX, headY + ovSize * 0.5f + 5.6f * PX, 0.8f * PX) + local.rotateZ(1.05f).rotateX(0.22f))
        },
        drawOutline = false,
      )

      // Subtle 3D Layered Front Bang Wisps hovering slightly off forehead for anime silhouette depth
      val bangWispL = FaceUv(uv.HEAD_OVERLAY.front.u + 3, uv.HEAD_OVERLAY.front.v + 4, 2, 5)
      val bangWispR = FaceUv(uv.HEAD_OVERLAY.front.u + 10, uv.HEAD_OVERLAY.front.v + 4, 2, 5)
      val bangWispBoxL = BoxUvMap(bangWispL, bangWispL, bangWispL, bangWispL, bangWispL, bangWispL)
      val bangWispBoxR = BoxUvMap(bangWispR, bangWispR, bangWispR, bangWispR, bangWispR, bangWispR)
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.2f * PX, 5.2f * PX, 2.4f * PX),
        boxUv = bangWispBoxL,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(ovSize * 0.5f + 0.5f * PX, headY + 2.2f * PX, 4.2f * PX) + local.rotateZ(0.12f))
        },
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(1.2f * PX, 5.0f * PX, 2.4f * PX),
        boxUv = bangWispBoxR,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(ovSize * 0.5f + 0.5f * PX, headY + 2.3f * PX, -3.6f * PX) + local.rotateZ(0.12f))
        },
        drawOutline = false,
      )

      // 3D Sculpted Tapered Side Hair Locks framing shoulders (from HEAD_OVERLAY front side-strips)
      val lockFrontR = FaceUv(uv.HEAD_OVERLAY.front.u, uv.HEAD_OVERLAY.front.v + 3, 2, 11)
      val lockFrontL = FaceUv(uv.HEAD_OVERLAY.front.u + 14, uv.HEAD_OVERLAY.front.v + 3, 2, 11)
      val lockBoxR = BoxUvMap(lockFrontR, lockFrontR, lockFrontR, lockFrontR, lockFrontR, lockFrontR)
      val lockBoxL = BoxUvMap(lockFrontL, lockFrontL, lockFrontL, lockFrontL, lockFrontL, lockFrontL)

      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(3.0f * PX, 11.4f * PX, 2.8f * PX),
        boxUv = lockBoxR,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(4.6f * PX, headY - 8.2f * PX, 9.4f * PX) + local.rotateZ(-0.08f).rotateX(0.08f))
        },
        drawOutline = false,
      )
      addTexturedBox(
        out = quads,
        center = Vec3(0f, 0f, 0f),
        size = Vec3(3.0f * PX, 11.4f * PX, 2.8f * PX),
        boxUv = lockBoxL,
        sheetKey = skinKey,
        sheet = skinSheet,
        transform = { local ->
          toWorldAim(Vec3(4.6f * PX, headY - 8.2f * PX, -9.4f * PX) + local.rotateZ(-0.08f).rotateX(-0.08f))
        },
        drawOutline = false,
      )

      if (unit.archetype == TDollArchetype.SMG && !unit.isEnemy) {
        // UMP45 "Leva" Exclusive Outer Hair Layer: Swept-Right Nape + Articulated 3D Side Ponytail + Ribbon Tails
        val sweptBackFace = FaceUv(uv.HEAD_OVERLAY.back.u + 2, uv.HEAD_OVERLAY.back.v + 2, 13, 10)
        val sweptBackBox = BoxUvMap(sweptBackFace, sweptBackFace, sweptBackFace, sweptBackFace, sweptBackFace, sweptBackFace)
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(2.4f * PX, 9.2f * PX, 14.8f * PX * headScale),
          boxUv = sweptBackBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local ->
            toWorldAim(Vec3(-ovSize * 0.5f - 0.6f * PX, headY - 2.6f * PX, 1.0f * PX) + local.rotateZ(-0.12f).rotateY(0.10f))
          },
          drawOutline = false,
        )

        // 3D Sculpted Hair Ribbon Bow + Trailing Ribbon Tails on Right Side (+Z)
        val ribbonFace = FaceUv(uv.HEAD_OVERLAY.right.u + 3, uv.HEAD_OVERLAY.right.v + 2, 6, 3)
        val ribbonBox = BoxUvMap(ribbonFace, ribbonFace, ribbonFace, ribbonFace, ribbonFace, ribbonFace)
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(5.8f * PX, 3.2f * PX, 2.0f * PX),
          boxUv = ribbonBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local ->
            toWorldAim(Vec3(-2.4f * PX, headY + 2.8f * PX, ovSize * 0.5f + 1.4f * PX) + local.rotateZ(-0.22f).rotateY(0.18f))
          },
          drawOutline = false,
        )
        val ribbonTailFace = FaceUv(uv.HEAD_OVERLAY.right.u + 3, uv.HEAD_OVERLAY.right.v + 5, 2, 2)
        val ribbonTailBox = BoxUvMap(ribbonTailFace, ribbonTailFace, ribbonTailFace, ribbonTailFace, ribbonTailFace, ribbonTailFace)
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(1.6f * PX, 4.2f * PX, 1.2f * PX),
          boxUv = ribbonTailBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local ->
            toWorldAim(Vec3(-0.6f * PX, headY + 0.6f * PX, ovSize * 0.5f + 2.2f * PX) + local.rotateZ(0.24f).rotateX(0.26f))
          },
          drawOutline = false,
        )
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(1.6f * PX, 4.2f * PX, 1.2f * PX),
          boxUv = ribbonTailBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local ->
            toWorldAim(Vec3(-4.2f * PX, headY + 0.4f * PX, ovSize * 0.5f + 2.2f * PX) + local.rotateZ(-0.28f).rotateX(0.24f))
          },
          drawOutline = false,
        )

        // 3-Segment Gently Swaying Side Ponytail springing out from right temple ribbon knot
        val ponySway = sin(animTimeSec * (if (unit.isMoving) 9.5f else 2.2f)) * (if (unit.isMoving) 0.14f else 0.04f)
        val ponyRootUv = FaceUv(uv.HEAD_OVERLAY.right.u + 2, uv.HEAD_OVERLAY.right.v + 6, 7, 5)
        val ponyMidUv = FaceUv(uv.HEAD_OVERLAY.right.u + 2, uv.HEAD_OVERLAY.right.v + 7, 7, 7)
        val ponyTipUv = FaceUv(uv.HEAD_OVERLAY.right.u + 2, uv.HEAD_OVERLAY.right.v + 10, 7, 6)
        val ponyRootBox = BoxUvMap(ponyRootUv, ponyRootUv, ponyRootUv, ponyRootUv, ponyRootUv, ponyRootUv)
        val ponyMidBox = BoxUvMap(ponyMidUv, ponyMidUv, ponyMidUv, ponyMidUv, ponyMidUv, ponyMidUv)
        val ponyTipBox = BoxUvMap(ponyTipUv, ponyTipUv, ponyTipUv, ponyTipUv, ponyTipUv, ponyTipUv)

        // Segment 1: Gathered Ponytail Root emerging past right ear/ribbon
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(3.2f * PX, 6.2f * PX, 3.6f * PX),
          boxUv = ponyRootBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local ->
            toWorldAim(
              Vec3(-2.6f * PX, headY + 0.4f * PX, ovSize * 0.5f + 2.6f * PX) +
                local.rotateX(0.38f + ponySway * 0.5f).rotateZ(-0.18f),
            )
          },
          drawOutline = false,
        )
        // Segment 2: Voluminous Curved Mid Side-Ponytail
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(3.8f * PX, 8.6f * PX, 4.2f * PX),
          boxUv = ponyMidBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local ->
            toWorldAim(
              Vec3(-3.4f * PX, headY - 5.4f * PX, ovSize * 0.5f + 4.4f * PX) +
                local.rotateX(0.22f + ponySway).rotateZ(-0.12f),
            )
          },
          drawOutline = false,
        )
        // Segment 3: Tapered Wavy Ponytail Tip fanning lightly by right shoulder
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(2.4f * PX, 6.8f * PX, 2.8f * PX),
          boxUv = ponyTipBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local ->
            toWorldAim(
              Vec3(-3.8f * PX, headY - 11.4f * PX, ovSize * 0.5f + 5.6f * PX) +
                local.rotateX(0.14f + ponySway * 1.4f).rotateZ(-0.04f),
            )
          },
          drawOutline = false,
        )
      } else {
        // 2-Tier Rounded Back Hair Volume + Flared Wavy Tips behind nape (all other T-Dolls)
        val backWaveFace = FaceUv(uv.HEAD_OVERLAY.back.u, uv.HEAD_OVERLAY.back.v + 4, 16, 12)
        val backWaveBox = BoxUvMap(backWaveFace, backWaveFace, backWaveFace, backWaveFace, backWaveFace, backWaveFace)
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(2.8f * PX, 11.6f * PX, 16.2f * PX * headScale),
          boxUv = backWaveBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local -> toWorldAim(Vec3(-ovSize * 0.5f - 0.9f * PX, headY - 4.2f * PX, 0f) + local.rotateZ(-0.14f)) },
          drawOutline = false,
        )
        addTexturedBox(
          out = quads,
          center = Vec3(0f, 0f, 0f),
          size = Vec3(2.4f * PX, 7.6f * PX, 14.0f * PX * headScale),
          boxUv = backWaveBox,
          sheetKey = skinKey,
          sheet = skinSheet,
          transform = { local -> toWorldAim(Vec3(-ovSize * 0.5f - 2.6f * PX, headY - 11.2f * PX, 0f) + local.rotateZ(-0.34f)) },
          drawOutline = false,
        )
      }
    }

    val helmet = unit.loadout.gear[GearSlot.HELMET]
    if (helmet != null) {
      val isAltyn = helmet.id.contains("visor")
      addTexturedBox(
        out = quads,
        center = Vec3(0f, headY + 4.8f * PX, 0f),
        size = Vec3(19.2f * PX * headScale, (if (isAltyn) 9.8f else 7.8f) * PX * headScale, 19.2f * PX * headScale),
        boxUv = if (isAltyn) guv.HELM_ALTYN else guv.HELM_FAST,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
      if (isAltyn) {
        addTexturedBox(
          out = quads,
          center = Vec3(10.0f * PX * headScale, headY + 0.2f * PX, 0f),
          size = Vec3(2.2f * PX, 5.8f * PX * headScale, 15.0f * PX * headScale),
          boxUv = guv.ALTYN_VISOR,
          sheetKey = gearKey,
          sheet = gearSheet,
          transform = ::toWorldAim,
          isEmissive = true,
        )
      }
    }

    // --- 6. HD 128x128 UMP45 / ARCHETYPE FIREARM + 4 ATTACHMENT SOCKETS ---
    val gunPx = PX * 1.15f
    val gunY = shoulderY - 3.6f * PX
    val gunZ = 9.0f * PX
    val barrelScale =
      when (unit.archetype) {
        TDollArchetype.RF -> 1.55f
        TDollArchetype.MG -> 1.35f
        TDollArchetype.AR -> 1.18f
        TDollArchetype.SG -> 1.08f
        TDollArchetype.SMG -> 1.00f
        TDollArchetype.HG -> 0.56f
      }
    val receiverLen = 20f * gunPx * barrelScale
    val receiverCenterX = 14.2f * PX + receiverLen * 0.35f

    addTexturedBox(
      out = quads,
      center = Vec3(receiverCenterX, gunY, gunZ),
      size = Vec3(receiverLen, 6.0f * gunPx, 4.2f * gunPx),
      boxUv = guv.UMP_RECEIVER,
      sheetKey = gearKey,
      sheet = gearSheet,
      transform = ::toWorldAim,
    )
    if (unit.archetype != TDollArchetype.HG) {
      addTexturedBox(
        out = quads,
        center = Vec3(receiverCenterX - receiverLen * 0.5f - 5.2f * gunPx, gunY - 0.6f * gunPx, gunZ),
        size = Vec3(11.2f * gunPx, 5.2f * gunPx, 2.4f * gunPx),
        boxUv = guv.UMP_STOCK,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
    }
    addTexturedBox(
      out = quads,
      center = Vec3(receiverCenterX - receiverLen * 0.25f, gunY - 5.6f * gunPx, gunZ),
      size = Vec3(4.0f * gunPx, 6.4f * gunPx, 3.2f * gunPx),
      boxUv = guv.UMP_GRIP,
      sheetKey = gearKey,
      sheet = gearSheet,
      transform = ::toWorldAim,
    )

    val magMod = unit.loadout.mods[WeaponModSlot.MAGAZINE]
    val magUv = if (magMod?.id?.contains("ap") == true) guv.UMP_MAG_AP else guv.UMP_MAG_STD
    if (unit.archetype != TDollArchetype.HG || magMod != null) {
      addTexturedBox(
        out = quads,
        center = Vec3(receiverCenterX + receiverLen * 0.05f, gunY - 7.2f * gunPx, gunZ),
        size = Vec3(4.0f * gunPx, 10.4f * gunPx, 3.4f * gunPx),
        boxUv = magUv,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
    }

    val optic = unit.loadout.mods[WeaponModSlot.OPTIC]
    if (optic != null) {
      val longScope = optic.id.contains("acog")
      addTexturedBox(
        out = quads,
        center = Vec3(receiverCenterX - receiverLen * 0.08f, gunY + 4.6f * gunPx, gunZ),
        size = Vec3((if (longScope) 11.0f else 6.0f) * gunPx, 4.0f * gunPx, 3.6f * gunPx),
        boxUv = if (longScope) guv.MOD_OPTIC_ACOG else guv.MOD_OPTIC_HOLO,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
    }

    val muzzle = unit.loadout.mods[WeaponModSlot.MUZZLE]
    if (muzzle != null) {
      val isSupp = muzzle.id.contains("supp")
      val mLen = if (isSupp) 11.0f * gunPx else 4.4f * gunPx
      addTexturedBox(
        out = quads,
        center = Vec3(receiverCenterX + receiverLen * 0.5f + mLen * 0.45f, gunY + 0.4f * gunPx, gunZ),
        size = Vec3(mLen, 3.8f * gunPx, 3.8f * gunPx),
        boxUv = if (isSupp) guv.MOD_SUPPRESSOR else guv.MOD_COMPENSATOR,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
    }

    if (unit.loadout.mods.containsKey(WeaponModSlot.UNDERBARREL)) {
      addTexturedBox(
        out = quads,
        center = Vec3(receiverCenterX + receiverLen * 0.28f, gunY - 4.6f * gunPx, gunZ),
        size = Vec3(3.6f * gunPx, 5.6f * gunPx, 2.8f * gunPx),
        boxUv = guv.MOD_FOREGRIP,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
      )
    }

    if (unit.archetype == TDollArchetype.HG && !unit.isEnemy) {
      val droneHover = Vec3(-6f * PX, headY + 10f * PX + sin(animTimeSec * 3.5f) * 2.8f * PX, -15f * PX)
      addTexturedBox(
        out = quads,
        center = droneHover,
        size = Vec3(7f * PX, 4f * PX, 7f * PX),
        boxUv = guv.ALTYN_VISOR,
        sheetKey = gearKey,
        sheet = gearSheet,
        transform = ::toWorldAim,
        isEmissive = true,
      )
    }

    // --- 7. CULL BACKFACES FIRST, THEN SORT & DRAW CRISP 128x128 TEXTURED QUADS ---
    val visibleQuads = ArrayList<VisibleQuad>(quads.size)
    for (q in quads) {
      val pTL = project(q.tl)
      val pTR = project(q.tr)
      val pBR = project(q.br)
      val pBL = project(q.bl)

      val cross2D = (pTR.x - pTL.x) * (pBL.y - pTL.y) - (pTR.y - pTL.y) * (pBL.x - pTL.x)
      if (cross2D <= 0.05f) continue

      val center = (q.tl + q.tr + q.br + q.bl) * 0.25f
      visibleQuads.add(VisibleQuad(q, pTL, pTR, pBR, pBL, depthOf(center)))
    }

    val depthOrdered =
      visibleQuads.sortedWith(
        compareBy<VisibleQuad> { it.sortDepth }
          .thenBy { it.quad.layerOrder }
      )

    val matrix = Matrix()
    val srcPts = FloatArray(8)
    val dstPts = FloatArray(8)

    scope.drawIntoCanvas { canvas ->
      val native = canvas.nativeCanvas
      for (vq in depthOrdered) {
        val q = vq.quad
        val pTL = vq.pTL
        val pTR = vq.pTR
        val pBR = vq.pBR
        val pBL = vq.pBL

        val ndotl = q.outwardNormal.dot(TOON_LIGHT_DIR)
        val paint = if (q.isEmissive || ndotl > 0.12f) litPaint else shadedPaint

        val bw = q.faceBitmap.width.toFloat()
        val bh = q.faceBitmap.height.toFloat()
        srcPts[0] = 0f; srcPts[1] = 0f
        srcPts[2] = bw; srcPts[3] = 0f
        srcPts[4] = bw; srcPts[5] = bh
        srcPts[6] = 0f; srcPts[7] = bh

        dstPts[0] = pTL.x; dstPts[1] = pTL.y
        dstPts[2] = pTR.x; dstPts[3] = pTR.y
        dstPts[4] = pBR.x; dstPts[5] = pBR.y
        dstPts[6] = pBL.x; dstPts[7] = pBL.y

        if (matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
          native.drawBitmap(q.faceBitmap, matrix, paint)
          if (q.drawOutline && scalePx > 68f) {
            outlinePaint.strokeWidth = (scalePx * 0.010f).coerceIn(0.5f, 1.1f)
            val path =
              android.graphics.Path().apply {
                moveTo(pTL.x, pTL.y)
                lineTo(pTR.x, pTR.y)
                lineTo(pBR.x, pBR.y)
                lineTo(pBL.x, pBL.y)
                close()
              }
            native.drawPath(path, outlinePaint)
          }
        }
      }
    }
  }

  private fun addJointedLimb(
    out: MutableList<TexturedQuad3D>,
    rootPivot: Vec3,
    upperLen: Float,
    lowerLen: Float,
    sizeX: Float,
    sizeZ: Float,
    upperPitchZ: Float,
    upperYawY: Float,
    lowerBendZ: Float,
    lowerYawY: Float,
    boxUv: BoxUvMap,
    sheetKey: String,
    sheet: Bitmap,
    worldTransform: (Vec3) -> Vec3,
    shellPrefix: String,
    isOverlay: Boolean,
  ) {
    val (upperUv, lowerUv) = boxUv.splitVertical()
    val layer = if (isOverlay) 1 else 0
    val outline = !isOverlay

    // Upper Segment (Shoulder/Hip -> Elbow/Knee)
    addTexturedBox(
      out = out,
      center = Vec3(0f, 0f, 0f),
      size = Vec3(sizeX, upperLen, sizeZ),
      boxUv = upperUv,
      sheetKey = sheetKey,
      sheet = sheet,
      transform = { local ->
        worldTransform(
          rootPivot + (Vec3(0f, -upperLen * 0.5f, 0f) + local).rotateZ(upperPitchZ).rotateY(upperYawY)
        )
      },
      shellGroup = "${shellPrefix}_UPPER",
      layerOrder = layer,
      drawOutline = outline,
    )

    // Joint Hinge Pivot + Lower Segment (Elbow/Knee -> Hand/Boot)
    val jointPivot = rootPivot + Vec3(0f, -upperLen, 0f).rotateZ(upperPitchZ).rotateY(upperYawY)
    val lowerPitchZ = upperPitchZ + lowerBendZ
    val totalYawY = upperYawY + lowerYawY
    addTexturedBox(
      out = out,
      center = Vec3(0f, 0f, 0f),
      size = Vec3(sizeX * 0.96f, lowerLen, sizeZ * 0.96f),
      boxUv = lowerUv,
      sheetKey = sheetKey,
      sheet = sheet,
      transform = { local ->
        worldTransform(
          jointPivot + (Vec3(0f, -lowerLen * 0.5f, 0f) + local).rotateZ(lowerPitchZ).rotateY(totalYawY)
        )
      },
      shellGroup = "${shellPrefix}_LOWER",
      layerOrder = layer,
      drawOutline = outline,
    )
  }

  private fun addTexturedBox(
    out: MutableList<TexturedQuad3D>,
    center: Vec3,
    size: Vec3,
    boxUv: BoxUvMap,
    sheetKey: String,
    sheet: Bitmap,
    transform: (Vec3) -> Vec3,
    isEmissive: Boolean = false,
    shellGroup: String? = null,
    layerOrder: Int = 0,
    drawOutline: Boolean = true,
  ) {
    val hx = size.x * 0.5f
    val hy = size.y * 0.5f
    val hz = size.z * 0.5f

    val x0 = center.x - hx
    val x1 = center.x + hx
    val y0 = center.y - hy
    val y1 = center.y + hy
    val z0 = center.z - hz
    val z1 = center.z + hz

    val wCenter = transform(center)

    fun emitFace(uv: FaceUv, lTL: Vec3, lTR: Vec3, lBR: Vec3, lBL: Vec3) {
      val bmp = PixelAtlasBitmapCache.getFaceBitmap(sheetKey, sheet, uv) ?: return
      val tl = transform(lTL)
      val tr = transform(lTR)
      val br = transform(lBR)
      val bl = transform(lBL)
      val fc = (tl + tr + br + bl) * 0.25f
      out.add(
        TexturedQuad3D(
          tl = tl,
          tr = tr,
          br = br,
          bl = bl,
          outwardNormal = (fc - wCenter).normalized(),
          faceBitmap = bmp,
          isEmissive = isEmissive,
          shellGroup = shellGroup,
          layerOrder = layerOrder,
          drawOutline = drawOutline,
        )
      )
    }

    emitFace(boxUv.front, Vec3(x1, y1, z1), Vec3(x1, y1, z0), Vec3(x1, y0, z0), Vec3(x1, y0, z1))
    emitFace(boxUv.back, Vec3(x0, y1, z0), Vec3(x0, y1, z1), Vec3(x0, y0, z1), Vec3(x0, y0, z0))
    emitFace(boxUv.right, Vec3(x0, y1, z1), Vec3(x1, y1, z1), Vec3(x1, y0, z1), Vec3(x0, y0, z1))
    emitFace(boxUv.left, Vec3(x1, y1, z0), Vec3(x0, y1, z0), Vec3(x0, y0, z0), Vec3(x1, y0, z0))
    emitFace(boxUv.top, Vec3(x0, y1, z1), Vec3(x0, y1, z0), Vec3(x1, y1, z0), Vec3(x1, y1, z1))
    emitFace(boxUv.bottom, Vec3(x1, y0, z1), Vec3(x1, y0, z0), Vec3(x0, y0, z0), Vec3(x0, y0, z1))
  }
}
