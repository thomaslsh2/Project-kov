package com.example.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.EquipmentItem
import com.example.domain.GearSlot
import com.example.domain.ItemCategory
import com.example.domain.PlacedGridItem
import com.example.domain.UnitRuntimeState
import com.example.domain.WeaponModSlot
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MintTeal
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SkyMistBg
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.TacticalMuted
import com.example.ui.theme.WarmMarigold
import kotlin.math.cos
import kotlin.math.sin

private enum class GunsmithRightTab(val label: String) {
  LOADOUT_STASH("Loadout & Stash"),
  PACK_GRID("Backpack & 2x2"),
}

/**
 * Landscape 2-Pane Split Armory & Gunsmith:
 * - Left Pane: 3D SD Model Turntable + 10-Stat Combat Telemetry
 * - Right Pane: 4 Gear Slots + 4 Weapon Sockets (tap to unequip) + Base Stash / Grid Backpack
 */
@Composable
fun GunsmithAndStashScreen(
  state: GrayboxUiState,
  onSelectMode: (GrayboxMode) -> Unit,
  onSelectDoll: (String) -> Unit,
  onEquipFromStash: (String, EquipmentItem) -> Unit,
  onUnequipGear: (String, GearSlot) -> Unit,
  onUnequipMod: (String, WeaponModSlot) -> Unit,
  onInspectDoll: (String) -> Unit = {},
  onToggleMaximize: () -> Unit = {},
) {
  val doll =
    state.world.units.firstOrNull { it.id == state.gunsmithDollId && !it.isEnemy }
      ?: state.world.units.first { !it.isEnemy }
  var rightTab by remember { mutableStateOf(GunsmithRightTab.LOADOUT_STASH) }

  Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    // Compact Landscape Top Header + 6-Doll Selector Tabs
    Surface(color = Color.White, shadowElevation = 3.dp) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(
          onClick = { onSelectMode(GrayboxMode.COMBAT) },
          modifier = Modifier.testTag("back_to_combat_button"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to Combat Arena",
            modifier = Modifier.size(20.dp),
          )
        }
        Column(modifier = Modifier.width(190.dp)) {
          Text("2080 Armory & Gunsmith", style = MaterialTheme.typography.titleMedium, maxLines = 1)
          Text(
            text = state.statusToast ?: doll.archetype.weaponLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TacticalMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          items(state.world.units.filter { !it.isEnemy }, key = { it.id }) { u ->
            val selected = u.id == doll.id
            Surface(
              color = if (selected) SkyCerulean else Color(0xFFF1F5F9),
              contentColor = if (selected) Color.White else TacticalInk,
              shape = RoundedCornerShape(8.dp),
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { onSelectDoll(u.id) }
                  .testTag("gunsmith_doll_${u.id}"),
            ) {
              Text(
                text = "${u.archetype.code}·${u.codename.substringAfter("'").removeSuffix("'")}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              )
            }
          }
        }
        IconButton(
          onClick = onToggleMaximize,
          modifier = Modifier.testTag("gunsmith_maximize_button"),
        ) {
          Icon(
            if (state.isFullscreenMaximized) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
            contentDescription = "Toggle Fullscreen Maximize",
            tint = SkyCerulean,
            modifier = Modifier.size(21.dp),
          )
        }
      }
    }

    // 2-Pane Split Landscape Content
    Row(
      modifier = Modifier.fillMaxSize().padding(10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Left Pane (43%): 3D SD Turntable + Live Stats Card
      Column(
        modifier = Modifier.weight(0.43f).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SdTurntablePreviewCard(
          doll = doll,
          onOpenFullscreenInspect = { onInspectDoll(doll.id) },
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )

        val st = doll.effectiveStats
        Card(
          colors = CardDefaults.cardColors(containerColor = Color.White),
          border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              StatBadge("HP", "${st.maxHp}")
              StatBadge("ARM", "${st.armor}")
              StatBadge("EVA", "${(st.evasion * 100).toInt()}%")
              StatBadge("FP", "${st.firepower}")
              StatBadge("AP", "${st.ap}")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              StatBadge("ROF", String.format("%.1f/s", st.rof))
              StatBadge("RNG", String.format("%.1f", st.rangeHex))
              StatBadge("SPD", String.format("%.1fm", st.moveSpeed))
              StatBadge("MvF", String.format("%.2f", st.moveFireScalar))
              StatBadge("CD", String.format("%.1fs", st.skillCooldown))
            }
          }
        }
      }

      // Right Pane (57%): Sub-Tabs + Gear/Weapon Sockets + Stash or Backpack Grid
      Column(
        modifier = Modifier.weight(0.57f).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          GunsmithRightTab.entries.forEach { tab ->
            val sel = tab == rightTab
            Surface(
              color = if (sel) SkyCerulean else Color.White,
              contentColor = if (sel) Color.White else TacticalInk,
              shape = RoundedCornerShape(9.dp),
              border = BorderStroke(1.dp, if (sel) SkyCerulean else Color(0xFFCBD5E1)),
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(9.dp))
                  .clickable { rightTab = tab },
            ) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
              )
            }
          }
        }

        if (rightTab == GunsmithRightTab.PACK_GRID) {
          Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
            modifier = Modifier.fillMaxSize(),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                "Active Raid Inventory (${state.backpackCols}x${state.backpackRows} Pack + 2x2 Secure Neural Case)",
                style = MaterialTheme.typography.titleMedium,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                GridVisualizer(
                  title = "Backpack (${state.backpackItems.size} items)",
                  cols = state.backpackCols,
                  rows = state.backpackRows,
                  items = state.backpackItems,
                  accent = SkyCerulean,
                )
                GridVisualizer(
                  title = "2x2 Secure Case (${state.secureCaseItems.size} items)",
                  cols = 2,
                  rows = 2,
                  items = state.secureCaseItems,
                  accent = WarmMarigold,
                )
              }
            }
          }
        } else {
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
              ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("Tactical Gear (Tap equipped slot to unequip)", style = MaterialTheme.typography.labelMedium)
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GearSlot.entries.forEach { slot ->
                      val eq = doll.loadout.gear[slot]
                      SlotBox(
                        title = slot.label,
                        value = eq?.shortTag ?: "Empty",
                        active = eq != null,
                        onClick = { if (eq != null) onUnequipGear(doll.id, slot) },
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                  Text("Weapon Sockets (Tap equipped mod to detach)", style = MaterialTheme.typography.labelMedium)
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeaponModSlot.entries.forEach { slot ->
                      val mod = doll.loadout.mods[slot]
                      SlotBox(
                        title = slot.label,
                        value = mod?.shortTag ?: "Stock",
                        active = mod != null,
                        onClick = { if (mod != null) onUnequipMod(doll.id, slot) },
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                }
              }
            }

            item {
              Text(
                "Base Stash (${state.stashItems.size}) — Equip onto ${doll.codename}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            items(state.stashItems) { item ->
              val equippable =
                item.category == ItemCategory.GEAR || item.category == ItemCategory.WEAPON_MOD
              Surface(
                color = Color.White,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    val slotName = item.gearSlot?.label ?: item.modSlot?.label ?: "Barter Tech"
                    Text(
                      "$slotName • ${item.gridW}x${item.gridH} • ${describeItemDelta(item)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = TacticalMuted,
                    )
                  }
                  if (equippable) {
                    Button(
                      onClick = { onEquipFromStash(doll.id, item) },
                      colors = ButtonDefaults.buttonColors(containerColor = MintTeal),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                      Text("Equip")
                    }
                  } else {
                    Text("${item.barterValue} Cr", style = MaterialTheme.typography.labelMedium, color = WarmMarigold)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatBadge(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
    Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TacticalInk)
  }
}

@Composable
private fun SlotBox(
  title: String,
  value: String,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (active) Color(0xFFE0F2FE) else Color(0xFFF8FAFC),
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, if (active) SkyCerulean else Color(0xFFE2E8F0)),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(8.dp))
        .clickable(enabled = active, onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(title, style = MaterialTheme.typography.labelSmall, color = TacticalMuted, maxLines = 1)
      Text(
        text = value,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = if (active) TacticalInk else TacticalMuted,
        maxLines = 1,
      )
      if (active) {
        Text("Tap x", style = MaterialTheme.typography.labelSmall, color = CoralRose)
      }
    }
  }
}

@Composable
fun GridVisualizer(
  title: String,
  cols: Int,
  rows: Int,
  items: List<PlacedGridItem>,
  accent: Color,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
      for (y in 0 until rows) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          for (x in 0 until cols) {
            val occupant =
              items.firstOrNull {
                x >= it.gridX && x < it.gridX + it.item.gridW && y >= it.gridY && y < it.gridY + it.item.gridH
              }
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(if (occupant != null) accent.copy(alpha = 0.28f) else Color(0xFFF1F5F9)),
              contentAlignment = Alignment.Center,
            ) {
              if (occupant != null && occupant.gridX == x && occupant.gridY == y) {
                Text(
                  occupant.item.shortTag,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = TacticalInk,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

private enum class TurntablePose(val label: String) {
  IDLE("Idle"),
  RUN("Run"),
  CROUCH("Crouch"),
}

@Composable
private fun SdTurntablePreviewCard(
  doll: UnitRuntimeState,
  onOpenFullscreenInspect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var yawOffset by remember { mutableFloatStateOf(-1.35f) }
  var animSec by remember { mutableFloatStateOf(0f) }
  var showOverlay by remember { mutableStateOf(true) }
  var showAtlasSheet by remember { mutableStateOf(false) }
  var pose by remember { mutableStateOf(TurntablePose.IDLE) }

  LaunchedEffect(Unit) {
    val startNanos = withFrameNanos { it }
    var lastNanos = startNanos
    while (true) {
      withFrameNanos { now ->
        val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastNanos = now
        animSec = (now - startNanos) / 1_000_000_000f
        if (!showAtlasSheet) {
          yawOffset += dt * 0.55f
        }
      }
    }
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = Color.White),
    border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(SkyMistBg, Color(0xFFE7EFF7), Color(0xFFF6F9FC)),
            )
          )
          .pointerInput(showAtlasSheet, doll.id) {
            if (!showAtlasSheet) {
              detectTapGestures {
                onOpenFullscreenInspect()
              }
            }
          }
          .pointerInput(showAtlasSheet) {
            if (!showAtlasSheet) {
              detectHorizontalDragGestures { change, dragAmount ->
                change.consume()
                yawOffset += dragAmount * 0.012f
              }
            }
          }
          .testTag("gunsmith_3d_turntable"),
    ) {
      if (showAtlasSheet) {
        val skinBmp =
          remember(doll.archetype, doll.isEnemy) {
            PixelAtlasBitmapCache.getSkinSheetBitmap(doll.archetype, doll.isEnemy).asImageBitmap()
          }
        val gearBmp =
          remember {
            PixelAtlasBitmapCache.getGearAndWeaponSheetBitmap().asImageBitmap()
          }
        Row(
          modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 42.dp, bottom = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text("128×128 Character Skin", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Image(
              bitmap = skinBmp,
              contentDescription = "128x128 Character Skin Atlas",
              filterQuality = FilterQuality.None,
              contentScale = ContentScale.Fit,
              modifier =
                Modifier.weight(1f)
                  .fillMaxWidth()
                  .background(Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                  .border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(6.dp))
                  .padding(4.dp),
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text("128×128 Gear & UMP45", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Image(
              bitmap = gearBmp,
              contentDescription = "128x128 Gear and Weapon Atlas",
              filterQuality = FilterQuality.None,
              contentScale = ContentScale.Fit,
              modifier =
                Modifier.weight(1f)
                  .fillMaxWidth()
                  .background(Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                  .border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(6.dp))
                  .padding(4.dp),
            )
          }
        }
      } else {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val scale = minOf(size.width, size.height) * 0.92f
          val center = Offset(size.width / 2f, size.height * 0.78f)
          val cosY = cos(yawOffset)
          val sinY = sin(yawOffset)

          fun project(v: Vec3): Offset {
            val rx = v.x * cosY + v.z * sinY
            val rz = -v.x * sinY + v.z * cosY
            val persp = 1.0f + rz * 0.04f
            return Offset(
              center.x + rx * scale * persp,
              center.y + (rz * 0.42f - v.y * 0.95f) * scale * persp,
            )
          }

          fun depthOf(v: Vec3): Float {
            val rz = -v.x * sinY + v.z * cosY
            return rz + v.y * 0.35f
          }

          drawOval(
            color = Color(0xFF94A3B8).copy(alpha = 0.25f),
            topLeft = Offset(center.x - scale * 0.42f, center.y - scale * 0.14f),
            size = Size(scale * 0.84f, scale * 0.28f),
          )

          val previewUnit =
            doll.copy(
              worldX = 0f,
              worldZ = 0f,
              facingAngleRad = 0f,
              aimAngleRad = 0f,
              isMoving = pose == TurntablePose.RUN,
              isCrouchedInCover = pose == TurntablePose.CROUCH,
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
            scalePx = scale * 0.72f,
            showOverlayLayer = showOverlay,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color.White.copy(alpha = 0.88f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "${doll.codename} · 128×128",
            style = MaterialTheme.typography.labelSmall,
            color = TacticalInk,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TurntableToggleChip(
            label = "L2",
            active = showOverlay && !showAtlasSheet,
            tag = "toggle_layer2_button",
            onClick = { showOverlay = !showOverlay },
          )
          TurntableToggleChip(
            label = pose.label,
            active = pose != TurntablePose.IDLE && !showAtlasSheet,
            tag = "cycle_pose_button",
            onClick = {
              val entries = TurntablePose.entries
              pose = entries[(pose.ordinal + 1) % entries.size]
            },
          )
          TurntableToggleChip(
            label = if (showAtlasSheet) "3D" else "128×128",
            active = showAtlasSheet,
            tag = "toggle_atlas_button",
            onClick = { showAtlasSheet = !showAtlasSheet },
          )
          TurntableToggleChip(
            label = "확대",
            active = false,
            tag = "turntable_fullscreen_button",
            onClick = onOpenFullscreenInspect,
          )
        }
      }
    }
  }
}

@Composable
private fun TurntableToggleChip(
  label: String,
  active: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = if (active) SkyCerulean else Color.White.copy(alpha = 0.90f),
    contentColor = if (active) Color.White else TacticalInk,
    shape = RoundedCornerShape(7.dp),
    border = BorderStroke(1.dp, if (active) SkyCerulean else Color(0xFFCBD5E1)),
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .testTag(tag)
        .clip(RoundedCornerShape(7.dp))
        .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
    )
  }
}

private fun describeItemDelta(item: EquipmentItem): String {
  val parts = mutableListOf<String>()
  if (item.armorBonus != 0) parts.add("${if (item.armorBonus > 0) "+" else ""}${item.armorBonus} ARM")
  if (item.hpBonus != 0) parts.add("+${item.hpBonus} HP")
  if (item.apBonus != 0) parts.add("${if (item.apBonus > 0) "+" else ""}${item.apBonus} AP")
  if (item.rangeBonus != 0f) parts.add("+${item.rangeBonus} Rng")
  if (item.moveFireBonus != 0f) parts.add("${if (item.moveFireBonus > 0) "+" else ""}${item.moveFireBonus} MvFire")
  if (item.moveSpeedBonus != 0f) parts.add("${item.moveSpeedBonus} Spd")
  if (item.fpMultiplier != 1.0f) parts.add("${(item.fpMultiplier * 100).toInt()}% FP")
  if (item.rofMultiplier != 1.0f) parts.add("${(item.rofMultiplier * 100).toInt()}% ROF")
  if (item.cooldownMultiplier != 1.0f) parts.add("${(item.cooldownMultiplier * 100).toInt()}% CD")
  return if (parts.isEmpty()) "${item.barterValue} Cr" else parts.joinToString(", ")
}
