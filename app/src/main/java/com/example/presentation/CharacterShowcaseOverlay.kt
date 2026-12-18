package com.example.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ShowcasePoseOption
import com.example.domain.UnitRuntimeState
import com.example.ui.theme.AmberCta
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MintTeal
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SkyMistBg
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.TacticalMuted
import com.example.ui.theme.WarmMarigold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class ShowcasePose(val label: String) {
  IDLE("Idle"),
  RUN("Run"),
  CROUCH("Crouch"),
}

/**
 * Full-screen interactive 3D Character Inspection Studio (UI-10):
 * - Touch drag horizontally for 360° yaw orbit, vertically for pitch tilt, pinch/buttons for zoom
 * - Quick camera presets (Front / Face Close-up / Side Ponytail / Back), L2 hair toggle, Gear visibility toggle, and Lobby sync
 */
@Composable
fun CharacterShowcaseOverlay(
  unit: UnitRuntimeState,
  allInspectableUnits: List<UnitRuntimeState>,
  onSelectUnit: (String) -> Unit,
  onClose: () -> Unit,
  showEquippedGear: Boolean = true,
  onToggleShowEquippedGear: () -> Unit = {},
  onSyncToLobby: (String, ShowcasePoseOption) -> Unit = { _, _ -> },
) {
  BackHandler(onBack = onClose)

  var yawOffset by remember(unit.id) { mutableFloatStateOf(-1.35f) }
  var pitchTilt by remember(unit.id) { mutableFloatStateOf(0.16f) }
  var zoom by remember(unit.id) { mutableFloatStateOf(1.12f) }
  var focusY by remember(unit.id) { mutableFloatStateOf(0.47f) }
  var autoSpin by remember { mutableStateOf(false) }
  var showOverlay by remember { mutableStateOf(true) }
  var showAtlasPeek by remember { mutableStateOf(false) }
  var pose by remember { mutableStateOf(ShowcasePose.IDLE) }
  var animSec by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(Unit) {
    val startNanos = withFrameNanos { it }
    var lastNanos = startNanos
    while (true) {
      withFrameNanos { now ->
        val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastNanos = now
        animSec = (now - startNanos) / 1_000_000_000f
        if (autoSpin) {
          yawOffset += dt * 0.65f
        }
      }
    }
  }

  val currentIdx = allInspectableUnits.indexOfFirst { it.id == unit.id }.coerceAtLeast(0)

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.radialGradient(
            colors = listOf(Color(0xFFFFFFFF), SkyMistBg, Color(0xFFD7E6F5)),
          )
        )
        .testTag("character_showcase_overlay"),
  ) {
    // Interactive 360-degree 3D Character Orbit Canvas
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(Unit) {
            detectTransformGestures { _, pan, gestureZoom, _ ->
              if (pan != Offset.Zero) {
                autoSpin = false
                yawOffset += pan.x * 0.0085f
                pitchTilt = (pitchTilt + pan.y * 0.0055f).coerceIn(-0.28f, 0.68f)
              }
              if (gestureZoom != 1f) {
                zoom = (zoom * gestureZoom).coerceIn(0.70f, 2.65f)
              }
            }
          }
          .testTag("character_showcase_canvas"),
    ) {
      val baseScale = minOf(size.width, size.height) * 0.90f * zoom
      val center = Offset(size.width * 0.5f, size.height * 0.53f)
      val cosY = cos(yawOffset)
      val sinY = sin(yawOffset)
      val cosP = cos(pitchTilt)
      val sinP = sin(pitchTilt)

      fun project(v: Vec3): Offset {
        val shiftedY = v.y - focusY
        val rx = v.x * cosY + v.z * sinY
        val rz = -v.x * sinY + v.z * cosY
        val ry = shiftedY * cosP - rz * sinP
        val camDepth = shiftedY * sinP + rz * cosP
        val persp = (1.0f + camDepth * 0.055f).coerceIn(0.75f, 1.35f)
        return Offset(
          center.x + rx * baseScale * persp,
          center.y - ry * baseScale * persp,
        )
      }

      fun depthOf(v: Vec3): Float {
        val shiftedY = v.y - focusY
        val rz = -v.x * sinY + v.z * cosY
        return shiftedY * sinP + rz * cosP
      }

      // Turntable studio platform rings under the character's feet
      val floorOrigin = project(Vec3(0f, 0f, 0f))
      val ringTiltRatio = (0.34f + pitchTilt * 0.42f).coerceIn(0.18f, 0.72f)
      val ringRadiusX = baseScale * 0.48f
      val ringRadiusY = ringRadiusX * ringTiltRatio
      drawOval(
        color = Color(0xFF94A3B8).copy(alpha = 0.22f),
        topLeft = Offset(floorOrigin.x - ringRadiusX * 0.86f, floorOrigin.y - ringRadiusY * 0.86f),
        size = Size(ringRadiusX * 1.72f, ringRadiusY * 1.72f),
      )
      drawOval(
        color = SkyCerulean.copy(alpha = 0.45f),
        topLeft = Offset(floorOrigin.x - ringRadiusX, floorOrigin.y - ringRadiusY),
        size = Size(ringRadiusX * 2f, ringRadiusY * 2f),
        style = Stroke(width = 2.5f),
      )

      val previewUnit =
        unit.copy(
          worldX = 0f,
          worldZ = 0f,
          facingAngleRad = 0f,
          aimAngleRad = 0f,
          isMoving = pose == ShowcasePose.RUN,
          isCrouchedInCover = pose == ShowcasePose.CROUCH,
          loadout = if (showEquippedGear) unit.loadout else unit.loadout.copy(gear = emptyMap()),
        )

      SdCharacter3DRenderer.drawUnit3D(
        scope = this,
        unit = previewUnit,
        baseWorldX = 0f,
        baseWorldY = 0f,
        baseWorldZ = 0f,
        animTimeSec = animSec,
        project = ::project,
        depthOf = ::depthOf,
        scalePx = baseScale * 0.88f,
        showOverlayLayer = showOverlay,
      )
    }

    // Top Perimeter Header: Doll Badge + Squad Switcher (Left) & Layer/Pose/Close Controls (Right)
    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = Color.White.copy(alpha = 0.90f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
        shadowElevation = 4.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            onClick = {
              if (allInspectableUnits.isNotEmpty()) {
                val prev = (currentIdx - 1 + allInspectableUnits.size) % allInspectableUnits.size
                onSelectUnit(allInspectableUnits[prev].id)
              }
            },
            modifier = Modifier.testTag("showcase_prev_unit_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = "Previous Character",
              tint = TacticalInk,
            )
          }

          Surface(
            color = if (unit.isEnemy) CoralRose else Color(unit.archetype.accentHex),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = if (unit.isEnemy) "HOSTILE" else unit.archetype.code,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (unit.isEnemy) Color.White else TacticalInk,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }

          Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(
              text = unit.codename,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = TacticalInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${unit.archetype.weaponLabel} · 드래그 회전 / 핀치 확대",
              style = MaterialTheme.typography.labelSmall,
              color = TacticalMuted,
              maxLines = 1,
            )
          }

          IconButton(
            onClick = {
              if (allInspectableUnits.isNotEmpty()) {
                val next = (currentIdx + 1) % allInspectableUnits.size
                onSelectUnit(allInspectableUnits[next].id)
              }
            },
            modifier = Modifier.testTag("showcase_next_unit_button"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = "Next Character",
              tint = TacticalInk,
            )
          }
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ShowcasePillChip(
          label = "L2 헤어",
          active = showOverlay,
          activeColor = MintTeal,
          tag = "showcase_toggle_l2",
          onClick = { showOverlay = !showOverlay },
        )
        ShowcasePillChip(
          label = pose.label,
          active = pose != ShowcasePose.IDLE,
          activeColor = SkyCerulean,
          tag = "showcase_cycle_pose",
          onClick = {
            val entries = ShowcasePose.entries
            pose = entries[(pose.ordinal + 1) % entries.size]
          },
        )
        ShowcasePillChip(
          label = if (autoSpin) "자동회전" else "수동",
          active = autoSpin,
          activeColor = WarmMarigold,
          tag = "showcase_toggle_autospin",
          onClick = { autoSpin = !autoSpin },
        )
        ShowcasePillChip(
          label = if (showEquippedGear) "장비 ON" else "코스메틱",
          active = showEquippedGear,
          activeColor = SkyCerulean,
          tag = "showcase_toggle_gear",
          onClick = onToggleShowEquippedGear,
        )
        ShowcasePillChip(
          label = "128px",
          active = showAtlasPeek,
          activeColor = SkyCerulean,
          tag = "showcase_toggle_atlas",
          onClick = { showAtlasPeek = !showAtlasPeek },
        )
        if (!unit.isEnemy) {
          ShowcasePillChip(
            label = "로비 동기화",
            active = true,
            activeColor = AmberCta,
            tag = "showcase_sync_lobby",
            onClick = {
              val mappedPose =
                when (pose) {
                  ShowcasePose.IDLE -> ShowcasePoseOption.IDLE
                  ShowcasePose.RUN -> ShowcasePoseOption.RUN
                  ShowcasePose.CROUCH -> ShowcasePoseOption.CROUCH
                }
              onSyncToLobby(unit.id, mappedPose)
            },
          )
        }
        Surface(
          color = TacticalInk.copy(alpha = 0.88f),
          contentColor = Color.White,
          shape = CircleShape,
          shadowElevation = 4.dp,
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(CircleShape)
              .clickable(onClick = onClose)
              .testTag("close_showcase_button"),
        ) {
          Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Close, contentDescription = "Close 3D Showcase", modifier = Modifier.size(22.dp))
          }
        }
      }
    }

    // Optional Floating 128x128 Skin Sheet Peek on Left Edge
    if (showAtlasPeek) {
      val skinBmp =
        remember(unit.archetype, unit.isEnemy) {
          PixelAtlasBitmapCache.getSkinSheetBitmap(unit.archetype, unit.isEnemy).asImageBitmap()
        }
      Surface(
        color = Color.White.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        shadowElevation = 6.dp,
        modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp).width(156.dp),
      ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          Text("128×128 Skin Atlas", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(6.dp))
          Image(
            bitmap = skinBmp,
            contentDescription = "128x128 Skin Sheet",
            filterQuality = FilterQuality.None,
            contentScale = ContentScale.Fit,
            modifier =
              Modifier.size(136.dp)
                .background(Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                .border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(8.dp))
                .padding(4.dp),
          )
        }
      }
    }

    // Bottom Floating Camera Angle Presets & Zoom Controls
    Surface(
      color = Color.White.copy(alpha = 0.92f),
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
      shadowElevation = 5.dp,
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        ShowcasePillChip(
          label = "정면",
          active = false,
          activeColor = SkyCerulean,
          tag = "showcase_preset_front",
          onClick = {
            autoSpin = false
            yawOffset = -(PI.toFloat() / 2f)
            pitchTilt = 0.14f
            zoom = 1.08f
            focusY = 0.46f
          },
        )
        ShowcasePillChip(
          label = "얼굴 확대",
          active = zoom >= 1.75f && focusY > 0.65f,
          activeColor = SkyCerulean,
          tag = "showcase_preset_face",
          onClick = {
            autoSpin = false
            yawOffset = -1.40f
            pitchTilt = 0.08f
            zoom = 2.05f
            focusY = 0.72f
          },
        )
        ShowcasePillChip(
          label = "포니테일",
          active = false,
          activeColor = SkyCerulean,
          tag = "showcase_preset_side",
          onClick = {
            autoSpin = false
            yawOffset = -2.85f
            pitchTilt = 0.16f
            zoom = 1.38f
            focusY = 0.54f
          },
        )
        ShowcasePillChip(
          label = "뒷모습",
          active = false,
          activeColor = SkyCerulean,
          tag = "showcase_preset_back",
          onClick = {
            autoSpin = false
            yawOffset = PI.toFloat() / 2f
            pitchTilt = 0.18f
            zoom = 1.15f
            focusY = 0.48f
          },
        )

        Spacer(Modifier.width(4.dp))

        IconButton(
          onClick = { zoom = (zoom * 0.84f).coerceIn(0.70f, 2.65f) },
          modifier = Modifier.testTag("showcase_zoom_out"),
        ) {
          Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out", tint = TacticalInk, modifier = Modifier.size(19.dp))
        }
        IconButton(
          onClick = { zoom = (zoom * 1.18f).coerceIn(0.70f, 2.65f) },
          modifier = Modifier.testTag("showcase_zoom_in"),
        ) {
          Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In", tint = TacticalInk, modifier = Modifier.size(19.dp))
        }
        IconButton(
          onClick = {
            autoSpin = false
            yawOffset = -1.35f
            pitchTilt = 0.16f
            zoom = 1.12f
            focusY = 0.47f
          },
          modifier = Modifier.testTag("showcase_reset_view"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = "Reset Camera", tint = TacticalInk, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun ShowcasePillChip(
  label: String,
  active: Boolean,
  activeColor: Color,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = if (active) activeColor else Color(0xFFF1F5F9),
    contentColor = if (active) Color.White else TacticalInk,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, if (active) activeColor else Color(0xFFCBD5E1)),
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .testTag(tag)
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
    )
  }
}
