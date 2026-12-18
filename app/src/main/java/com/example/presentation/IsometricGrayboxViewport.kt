package com.example.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.domain.CalloutKind
import com.example.domain.ContainerStatus
import com.example.domain.CoverType
import com.example.domain.ElevationTier
import com.example.domain.GrayboxSimWorld
import com.example.domain.GrayboxSimulationEngine
import com.example.domain.HexCellData
import com.example.domain.HexCoord
import com.example.domain.HexTag
import com.example.domain.LootContainerNode
import com.example.domain.UnitRuntimeState
import com.example.ui.theme.CoralRose
import com.example.ui.theme.CoralRoseBright
import com.example.ui.theme.HexOutlinePlum
import com.example.ui.theme.HexTier0Side
import com.example.ui.theme.HexTier0Top
import com.example.ui.theme.HexTier1Side
import com.example.ui.theme.HexTier1Top
import com.example.ui.theme.HexTier2Side
import com.example.ui.theme.HexTier2Top
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintTeal
import com.example.ui.theme.MintTealBright
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SkyCeruleanBright
import com.example.ui.theme.SkyMistBg
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.WarmMarigold
import com.example.ui.theme.WarmMarigoldBright
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 3D-Projected Isometric Graybox Viewport:
 * - Supports 90-degree yaw rotation, drag pan, and zoom
 * - Painter's depth sorting for multi-tier beveled pastel hexes, cover walls, loot crates, and 3-4 head-tall SD proxies
 * - Zero-collider mathematical screen-to-hex ray picking across elevation tiers
 */
@Composable
fun IsometricGrayboxViewport(
  world: GrayboxSimWorld,
  selectedUnitId: String?,
  allUnitsSelected: Boolean,
  lastTappedHex: HexCoord?,
  cameraYawSteps: Int,
  cameraZoom: Float,
  cameraPanX: Float,
  cameraPanZ: Float,
  onTapHex: (HexCoord, Float, Float) -> Unit,
  onTapUnit: (UnitRuntimeState) -> Unit = {},
  onPanCamera: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  var animTimeSec by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(Unit) {
    val startNanos = withFrameNanos { it }
    while (true) {
      withFrameNanos { now ->
        animTimeSec = (now - startNanos) / 1_000_000_000f
      }
    }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(SkyMistBg, Color(0xFFD6E6F3), Color(0xFFEAF3FA)),
          )
        )
  ) {
    val yawRad = remember(cameraYawSteps) { (cameraYawSteps * 90f + 38f) * (PI.toFloat() / 180f) }

    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(cameraYawSteps, cameraZoom, cameraPanX, cameraPanZ, world.hexCells, world.units) {
            detectTapGestures { tapOffset ->
              val center = Offset(size.width * 0.485f, size.height * 0.54f)
              val scale = (minOf(size.width, size.height) / 13.0f) * cameraZoom
              val proj =
                IsoProjection(
                  center = center,
                  scale = scale,
                  yawRad = yawRad,
                  panX = cameraPanX,
                  panZ = cameraPanZ,
                )

              // 1. Front-to-back 3D character screen-space hit test (catches head/torso/weapon taps accurately)
              val frontToBackUnits =
                world.units.filter { it.isAlive }.sortedByDescending { proj.depthOf(it.worldX, it.worldZ) }
              for (unit in frontToBackUnits) {
                val baseY = unit.currentElevation.worldHeight
                val foot = proj.project(unit.worldX, baseY, unit.worldZ)
                val headTop = proj.project(unit.worldX, baseY + (if (unit.isCrouchedInCover) 0.80f else 0.98f), unit.worldZ)
                val minY = minOf(foot.y, headTop.y) - scale * 0.14f
                val maxY = maxOf(foot.y, headTop.y) + scale * 0.14f
                val halfW = scale * 0.46f
                if (
                  tapOffset.x in (foot.x - halfW)..(foot.x + halfW) &&
                    tapOffset.y in minY..maxY
                ) {
                  onTapUnit(unit)
                  return@detectTapGestures
                }
              }

              // 2. Test Tier 2 -> Tier 1 -> Tier 0 planes top-down for accurate 3D hex picking
              var picked: Triple<HexCoord, Float, Float>? = null
              for (tier in listOf(ElevationTier.TIER_2, ElevationTier.TIER_1, ElevationTier.TIER_0)) {
                val (wx, wz) =
                  screenToWorldXZ(
                    screenPos = tapOffset,
                    worldY = tier.worldHeight,
                    center = center,
                    scale = scale,
                    yawRad = yawRad,
                    panX = cameraPanX,
                    panZ = cameraPanZ,
                  )
                val hex = HexCoord.worldXZToHex(wx, wz, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
                val cell = world.hexCells[hex]
                if (cell != null && cell.elevation == tier) {
                  picked = Triple(hex, wx, wz)
                  break
                }
              }
              if (picked == null) {
                val (wx, wz) =
                  screenToWorldXZ(
                    screenPos = tapOffset,
                    worldY = ElevationTier.TIER_1.worldHeight,
                    center = center,
                    scale = scale,
                    yawRad = yawRad,
                    panX = cameraPanX,
                    panZ = cameraPanZ,
                  )
                val hex = HexCoord.worldXZToHex(wx, wz, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
                if (world.hexCells.containsKey(hex)) {
                  picked = Triple(hex, wx, wz)
                }
              }
              if (picked != null) {
                onTapHex(picked.first, picked.second, picked.third)
              }
            }
          }
          .pointerInput(cameraYawSteps, cameraZoom) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              val scale = (minOf(size.width, size.height) / 13.0f) * cameraZoom
              val cosY = cos(yawRad)
              val sinY = sin(yawRad)
              val dxScreen = -dragAmount.x / scale
              val dyScreen = -dragAmount.y / (scale * 0.60f)
              val dxRot = dxScreen
              val dzRot = dyScreen
              // Inverse yaw rotation to pan smoothly in screen-aligned directions
              val dWorldX = dxRot * cosY - dzRot * sinY
              val dWorldZ = dxRot * sinY + dzRot * cosY
              onPanCamera(dWorldX, dWorldZ)
            }
          }
    ) {
      val center = Offset(size.width * 0.485f, size.height * 0.54f)
      val scale = (minOf(size.width, size.height) / 13.0f) * cameraZoom

      val proj =
        IsoProjection(
          center = center,
          scale = scale,
          yawRad = yawRad,
          panX = cameraPanX,
          panZ = cameraPanZ,
        )

      // 1. Sort hex tiles back-to-front using rotated depth
      val sortedHexes =
        world.hexCells.values.sortedBy { cell ->
          val (wx, wz) = HexCoord.hexToWorldXZ(cell.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
          proj.depthOf(wx, wz)
        }

      for (cell in sortedHexes) {
        drawHexColumn3D(
          cell = cell,
          isSelectedHex = cell.coord == lastTappedHex,
          captureProgress = world.objectives.captureProgress / world.objectives.captureTargetSeconds,
          proj = proj,
        )
      }

      // 2. Build depth-sorted renderables for Cover Edges, Loot Crates, and SD Units
      val renderables = mutableListOf<Pair<Float, () -> Unit>>()

      for (cell in sortedHexes) {
        for (dir in 0 until 6) {
          val cover = cell.edges.getOrElse(dir) { CoverType.NONE }
          if (cover != CoverType.NONE) {
            val (cx, cz) = HexCoord.hexToWorldXZ(cell.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
            val (nx, nz) = HexCoord.edgeNormalXZ(dir)
            val d = proj.depthOf(cx + nx * 0.85f, cz + nz * 0.85f) + 0.05f
            renderables.add(
              d to {
                drawCoverWall3D(cell, dir, cover, proj)
              }
            )
          }
        }
      }

      for (crate in world.lootContainers) {
        val (wx, wz) = HexCoord.hexToWorldXZ(crate.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
        val elev = world.hexCells[crate.coord]?.elevation?.worldHeight ?: 0.45f
        val d = proj.depthOf(wx, wz) + 0.15f
        renderables.add(
          d to {
            drawLootCrate3D(crate, wx, elev, wz, proj, textMeasurer)
          }
        )
      }

      // Draw curved movement ribbons on ground before units
      for (u in world.units) {
        if (!u.isEnemy && u.isAlive && u.isMoving) {
          drawMovePathRibbon(u, world.hexCells[u.currentHex]?.elevation?.worldHeight ?: 0.45f, proj)
        }
      }

      for (unit in world.units) {
        if (!unit.isAlive) continue
        val d = proj.depthOf(unit.worldX, unit.worldZ) + 0.25f
        val isSel = !unit.isEnemy && (allUnitsSelected || unit.id == selectedUnitId)
        renderables.add(
          d to {
            drawSDTDollProxy(unit, isSel, animTimeSec, proj, textMeasurer)
          }
        )
      }

      renderables.sortBy { it.first }
      for ((_, drawCall) in renderables) {
        drawCall()
      }

      // 3. Draw active tracer streaks and floating combat callouts on top
      for (tracer in world.tracers) {
        val p1 = proj.project(tracer.fromX, tracer.fromHeight, tracer.fromZ)
        val p2 = proj.project(tracer.toX, tracer.toHeight, tracer.toZ)
        val alpha = (tracer.ttl / tracer.maxTtl).coerceIn(0f, 1f)
        val color =
          when {
            tracer.isSkillShot -> WarmMarigoldBright.copy(alpha = alpha)
            tracer.isEnemy -> CoralRoseBright.copy(alpha = alpha)
            else -> SkyCeruleanBright.copy(alpha = alpha)
          }
        drawLine(
          color = color,
          start = p1,
          end = p2,
          strokeWidth = if (tracer.isSkillShot) 6.5f else 3.2f,
          cap = StrokeCap.Round,
        )
      }

      for (callout in world.callouts) {
        val screen = proj.project(callout.worldX, callout.elevationHeight + (1f - callout.ttl) * 0.45f, callout.worldZ)
        val color =
          when (callout.kind) {
            CalloutKind.CRIT -> WarmMarigold
            CalloutKind.SKILL -> SkyCerulean
            CalloutKind.COVER_BLOCK -> MintTeal
            CalloutKind.GRAZE -> Color(0xFF64748B)
            CalloutKind.LOOT -> WarmMarigold
            CalloutKind.NORMAL -> CoralRose
          }
        val measured =
          textMeasurer.measure(
            text = callout.text,
            style =
              TextStyle(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = color,
              ),
          )
        drawText(
          textLayoutResult = measured,
          topLeft = Offset(screen.x - measured.size.width / 2f, screen.y - measured.size.height),
        )
      }
    }
  }
}

private data class IsoProjection(
  val center: Offset,
  val scale: Float,
  val yawRad: Float,
  val panX: Float,
  val panZ: Float,
) {
  private val cosY = cos(yawRad)
  private val sinY = sin(yawRad)

  fun depthOf(wx: Float, wz: Float): Float {
    val rx = wx - panX
    val rz = wz - panZ
    // Rotated Z points toward camera (positive = closer to viewer)
    return -rx * sinY + rz * cosY
  }

  fun project(wx: Float, wy: Float, wz: Float): Offset {
    val rx = wx - panX
    val rz = wz - panZ
    val xRot = rx * cosY + rz * sinY
    val zRot = -rx * sinY + rz * cosY
    // Subtle 20-deg FOV perspective factor based on zRot depth
    val persp = 1.0f + (zRot * 0.025f)
    val sx = center.x + xRot * scale * persp
    val sy = center.y + (zRot * 0.60f - wy * 0.92f) * scale * persp
    return Offset(sx, sy)
  }
}

private fun screenToWorldXZ(
  screenPos: Offset,
  worldY: Float,
  center: Offset,
  scale: Float,
  yawRad: Float,
  panX: Float,
  panZ: Float,
): Pair<Float, Float> {
  val xRot = (screenPos.x - center.x) / scale
  val zRot = ((screenPos.y - center.y) / scale + worldY * 0.92f) / 0.60f
  val cosY = cos(yawRad)
  val sinY = sin(yawRad)
  val rx = xRot * cosY - zRot * sinY
  val rz = xRot * sinY + zRot * cosY
  return (rx + panX) to (rz + panZ)
}

private fun DrawScope.drawHexColumn3D(
  cell: HexCellData,
  isSelectedHex: Boolean,
  captureProgress: Float,
  proj: IsoProjection,
) {
  val (cx, cz) = HexCoord.hexToWorldXZ(cell.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
  val topY = cell.elevation.worldHeight
  val baseY = -0.35f
  val r = GrayboxSimulationEngine.HEX_OUTER_RADIUS * 0.96f

  val topCorners = Array(6) { idx ->
    val angle = (60f * idx - 30f) * (PI.toFloat() / 180f)
    proj.project(cx + r * cos(angle), topY, cz + r * sin(angle))
  }
  val bottomCorners = Array(6) { idx ->
    val angle = (60f * idx - 30f) * (PI.toFloat() / 180f)
    proj.project(cx + r * cos(angle), baseY, cz + r * sin(angle))
  }

  val (topColor, sideColor) =
    when (cell.elevation) {
      ElevationTier.TIER_0 -> HexTier0Top to HexTier0Side
      ElevationTier.TIER_1 -> HexTier1Top to HexTier1Side
      ElevationTier.TIER_2 -> HexTier2Top to HexTier2Side
    }

  // Draw visible side faces (bottom edges facing viewer in screen space)
  for (i in 0 until 6) {
    val next = (i + 1) % 6
    val p1 = topCorners[i]
    val p2 = topCorners[next]
    val b2 = bottomCorners[next]
    val b1 = bottomCorners[i]
    if (p1.y + p2.y > proj.project(cx, topY, cz).y * 1.98f || p2.x < p1.x) {
      val sidePath =
        Path().apply {
          moveTo(p1.x, p1.y)
          lineTo(p2.x, p2.y)
          lineTo(b2.x, b2.y)
          lineTo(b1.x, b1.y)
          close()
        }
      val shade = if (i % 2 == 0) sideColor else sideColor.copy(alpha = 0.88f)
      drawPath(sidePath, color = shade)
      drawPath(sidePath, color = HexOutlinePlum.copy(alpha = 0.14f), style = Stroke(width = 1.2f))
    }
  }

  // Top face
  val topPath =
    Path().apply {
      moveTo(topCorners[0].x, topCorners[0].y)
      for (i in 1 until 6) lineTo(topCorners[i].x, topCorners[i].y)
      close()
    }
  drawPath(topPath, color = topColor)
  // Crisp beveled rim highlight
  drawPath(
    topPath,
    color = if (isSelectedHex) SkyCeruleanBright else Color.White.copy(alpha = 0.55f),
    style = Stroke(width = if (isSelectedHex) 3.5f else 1.8f),
  )

  // Objective & Spawn tactical hex overlays
  val centerScreen = proj.project(cx, topY + 0.02f, cz)
  when (cell.tag) {
    HexTag.CAPTURE_ZONE -> {
      drawPath(topPath, color = WarmMarigoldBright.copy(alpha = 0.22f))
      drawPath(topPath, color = WarmMarigold, style = Stroke(width = 3.2f))
      drawCircle(
        color = WarmMarigoldBright.copy(alpha = 0.40f + captureProgress * 0.45f),
        radius = proj.scale * 0.42f,
        center = centerScreen,
        style = Stroke(width = 4f),
      )
    }
    HexTag.EXTRACTION -> {
      drawPath(topPath, color = MintTealBright.copy(alpha = 0.25f))
      drawPath(
        topPath,
        color = MintTeal,
        style = Stroke(width = 3.0f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
      )
    }
    HexTag.PLAYER_SPAWN -> {
      drawCircle(color = SkyCeruleanBright.copy(alpha = 0.30f), radius = proj.scale * 0.16f, center = centerScreen)
    }
    HexTag.ENEMY_SPAWN -> {
      drawCircle(color = CoralRoseBright.copy(alpha = 0.25f), radius = proj.scale * 0.16f, center = centerScreen)
    }
    HexTag.NONE -> Unit
  }
}

private fun DrawScope.drawCoverWall3D(
  cell: HexCellData,
  dir: Int,
  cover: CoverType,
  proj: IsoProjection,
) {
  val (cx, cz) = HexCoord.hexToWorldXZ(cell.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
  val baseY = cell.elevation.worldHeight
  val wallH = if (cover == CoverType.FULL) 0.56f else 0.28f
  val r = GrayboxSimulationEngine.HEX_OUTER_RADIUS * 0.88f

  // Map direction index 0..5 to matching hex edge vertices
  val vIdxA = (dir + 5) % 6
  val vIdxB = dir
  val angA = (60f * vIdxA - 30f) * (PI.toFloat() / 180f)
  val angB = (60f * vIdxB - 30f) * (PI.toFloat() / 180f)

  val ax = cx + r * cos(angA)
  val az = cz + r * sin(angA)
  val bx = cx + r * cos(angB)
  val bz = cz + r * sin(angB)

  val p1 = proj.project(ax, baseY, az)
  val p2 = proj.project(bx, baseY, bz)
  val t2 = proj.project(bx, baseY + wallH, bz)
  val t1 = proj.project(ax, baseY + wallH, az)

  val wallPath =
    Path().apply {
      moveTo(p1.x, p1.y)
      lineTo(p2.x, p2.y)
      lineTo(t2.x, t2.y)
      lineTo(t1.x, t1.y)
      close()
    }
  val wallColor = if (cover == CoverType.FULL) Color(0xFF475569) else Color(0xFF78869B)
  drawPath(wallPath, color = wallColor)
  drawPath(wallPath, color = HexOutlinePlum, style = Stroke(width = 2.0f))
  // Top highlight rim on tactical barricade
  drawLine(
    color = if (cover == CoverType.FULL) WarmMarigoldBright else SkyCeruleanBright,
    start = t1,
    end = t2,
    strokeWidth = 3.0f,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawLootCrate3D(
  crate: LootContainerNode,
  wx: Float,
  elev: Float,
  wz: Float,
  proj: IsoProjection,
  textMeasurer: TextMeasurer,
) {
  val center = proj.project(wx, elev + 0.16f, wz)
  val s = proj.scale * 0.28f
  val boxColor =
    when (crate.status) {
      ContainerStatus.UNSEARCHED -> WarmMarigoldBright
      ContainerStatus.CHANNELING -> SkyCeruleanBright
      ContainerStatus.LOOTED -> Color(0xFF94A3B8)
    }

  // Stylized isometric crate cube
  drawRect(
    color = boxColor,
    topLeft = Offset(center.x - s, center.y - s * 0.7f),
    size = Size(s * 2f, s * 1.4f),
  )
  drawRect(
    color = HexOutlinePlum,
    topLeft = Offset(center.x - s, center.y - s * 0.7f),
    size = Size(s * 2f, s * 1.4f),
    style = Stroke(width = 2.2f),
  )

  if (crate.status == ContainerStatus.CHANNELING) {
    val pct = (crate.searchProgress / crate.searchDuration).coerceIn(0f, 1f)
    drawArc(
      color = SkyCerulean,
      startAngle = -90f,
      sweepAngle = 360f * pct,
      useCenter = false,
      topLeft = Offset(center.x - s * 1.5f, center.y - s * 1.5f),
      size = Size(s * 3f, s * 3f),
      style = Stroke(width = 4.5f, cap = StrokeCap.Round),
    )
  } else if (crate.status == ContainerStatus.UNSEARCHED) {
    val tag =
      textMeasurer.measure(
        text = "LOOT",
        style =
          TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = TacticalInk,
          ),
      )
    drawText(tag, topLeft = Offset(center.x - tag.size.width / 2f, center.y - s * 1.8f))
  }
}

private fun DrawScope.drawMovePathRibbon(
  unit: UnitRuntimeState,
  elev: Float,
  proj: IsoProjection,
) {
  val start = proj.project(unit.worldX, elev + 0.04f, unit.worldZ)
  val end = proj.project(unit.targetX, elev + 0.04f, unit.targetZ)
  drawLine(
    color = SkyCeruleanBright.copy(alpha = 0.85f),
    start = start,
    end = end,
    strokeWidth = 4f,
    cap = StrokeCap.Round,
    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
  )
  drawCircle(
    color = SkyCerulean,
    radius = proj.scale * 0.16f,
    center = end,
    style = Stroke(width = 2.5f),
  )
}

private fun DrawScope.drawSDTDollProxy(
  unit: UnitRuntimeState,
  isSelected: Boolean,
  animTimeSec: Float,
  proj: IsoProjection,
  textMeasurer: TextMeasurer,
) {
  val baseY = unit.currentElevation.worldHeight
  val footScreen = proj.project(unit.worldX, baseY, unit.worldZ)
  val sdSize = proj.scale * 0.34f

  // Soft contact shadow & tactical selection ring
  drawOval(
    color = Color.Black.copy(alpha = 0.20f),
    topLeft = Offset(footScreen.x - sdSize * 0.9f, footScreen.y - sdSize * 0.35f),
    size = Size(sdSize * 1.8f, sdSize * 0.7f),
  )
  if (isSelected) {
    drawOval(
      color = SkyCeruleanBright,
      topLeft = Offset(footScreen.x - sdSize * 1.3f, footScreen.y - sdSize * 0.58f),
      size = Size(sdSize * 2.6f, sdSize * 1.16f),
      style = Stroke(width = 3.2f),
    )
  }

  // Render genuine 3D SD low-poly model with 2-step pastel NPR Toon Shading & modular gear
  SdCharacter3DRenderer.drawUnit3D(
    scope = this,
    unit = unit,
    baseWorldX = unit.worldX,
    baseWorldY = baseY,
    baseWorldZ = unit.worldZ,
    animTimeSec = animTimeSec,
    project = { v -> proj.project(v.x, v.y, v.z) },
    depthOf = { v -> proj.depthOf(v.x, v.z) + v.y * 0.45f },
    scalePx = proj.scale,
  )

  // World-space compact HP & Shield bar + Cover Shield badge above the 3D SD head
  val headTopOffset = if (unit.isCrouchedInCover) 0.80f else 0.96f
  val barAnchor = proj.project(unit.worldX, baseY + headTopOffset, unit.worldZ)
  val barW = sdSize * 2.15f
  val barY = barAnchor.y
  val hpRatio = (unit.hp.toFloat() / unit.effectiveStats.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
  drawRect(
    color = Color(0xFF1E293B).copy(alpha = 0.78f),
    topLeft = Offset(barAnchor.x - barW / 2f, barY),
    size = Size(barW, 7f),
  )
  drawRect(
    color = if (unit.isEnemy) CoralRoseBright else MintTealBright,
    topLeft = Offset(barAnchor.x - barW / 2f, barY),
    size = Size(barW * hpRatio, 7f),
  )
  if (unit.shieldHp > 0) {
    drawRect(
      color = SkyCeruleanBright,
      topLeft = Offset(barAnchor.x - barW / 2f, barY - 4f),
      size = Size(barW * (unit.shieldHp / 250f).coerceIn(0.15f, 1f), 3.5f),
    )
  }

  val tagText =
    if (unit.isCrouchedInCover) "${unit.archetype.code} [CVR]" else unit.archetype.code
  val measured =
    textMeasurer.measure(
      text = tagText,
      style =
        TextStyle(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.sp,
          color = if (unit.isCrouchedInCover) MintTeal else TacticalInk,
        ),
    )
  drawText(
    measured,
    topLeft = Offset(barAnchor.x - measured.size.width / 2f, barY - measured.size.height - 2f),
  )
}
