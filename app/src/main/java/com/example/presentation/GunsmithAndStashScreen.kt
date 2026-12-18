package com.example.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.theme.AmberCta
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MintTeal
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SkyMistBg
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.TacticalMuted
import com.example.ui.theme.WarmMarigold
import kotlin.math.cos
import kotlin.math.sin

private enum class GunsmithRightTab(val label: String) {
  LOADOUT_STASH("세팅 & 창고"),
  PACK_GRID("배낭 & 2x2 케이스"),
}

/**
 * UI-08 / UI-09: Refitting Room & Spatial Stash (정비실)
 * - Left Portrait Rail (6 T-Dolls) + Center 3D SD Turntable + 10-Stat Telemetry (with hover/preview delta)
 * - Right 4 Gear + 4 Weapon Sockets, Presets, Auto-Sort / Filter / Search Stash, and Linked Market Search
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
  onOpenQuickNav: () -> Unit = {},
  onBack: () -> Unit = { onSelectMode(GrayboxMode.COMBAT) },
  onOpenWeaponModding: () -> Unit = {},
  onAutoSortStash: () -> Unit = {},
  onSetStashFilter: (ItemCategory?) -> Unit = {},
  onSetStashSearch: (String) -> Unit = {},
  onApplyPreset: (String) -> Unit = {},
  onLinkedSearchMarket: (String) -> Unit = {},
  onClickRubles: () -> Unit = {},
) {
  val doll =
    state.world.units.firstOrNull { it.id == state.gunsmithDollId && !it.isEnemy }
      ?: state.world.units.first { !it.isEnemy }
  var rightTab by remember { mutableStateOf(GunsmithRightTab.LOADOUT_STASH) }
  var previewItem by remember { mutableStateOf<EquipmentItem?>(null) }

  val filteredStash =
    state.stashItems.filter { item ->
      (state.stashFilterCategory == null || item.category == state.stashFilterCategory) &&
        (state.stashSearchQuery.isBlank() ||
          item.name.contains(state.stashSearchQuery, ignoreCase = true) ||
          item.shortTag.contains(state.stashSearchQuery, ignoreCase = true))
    }

  Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    PersistentQuickNavHeader(
      title = "정비실 & 창고 — ${doll.codename}",
      subtitle = state.statusToast ?: "${doll.archetype.weaponLabel} · ${doll.skillName}",
      stamina = state.stamina,
      maxStamina = state.maxStamina,
      rubles = state.rubles,
      darkTheme = false,
      onBack = onBack,
      onOpenQuickNav = onOpenQuickNav,
      onClickRubles = onClickRubles,
      extraRightContent = {
        Button(
          onClick = onOpenWeaponModding,
          colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
          modifier = Modifier.testTag("open_weapon_modding_button"),
        ) {
          Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(4.dp))
          Text("무기 / 파츠", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
        }
      },
    )

    Row(
      modifier = Modifier.fillMaxSize().padding(8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Left-Edge Vertical Portrait Rail (GFL2 Refitting Room reference)
      LazyColumn(
        modifier = Modifier.width(108.dp).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        items(state.world.units.filter { !it.isEnemy }, key = { it.id }) { u ->
          val selected = u.id == doll.id
          Surface(
            color = if (selected) Color(0xFF1B2026) else Color.White,
            contentColor = if (selected) Color.White else TacticalInk,
            shape = RoundedCornerShape(9.dp),
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AmberCta else Color(0xFFCBD5E1)),
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(9.dp))
                .clickable { onSelectDoll(u.id) }
                .testTag("gunsmith_doll_${u.id}"),
          ) {
            Column(modifier = Modifier.padding(8.dp)) {
              Text(u.archetype.code, style = MaterialTheme.typography.labelSmall, color = if (selected) AmberCta else SkyCerulean, fontWeight = FontWeight.Bold)
              Text(
                text = u.codename.substringAfter("'").removeSuffix("'"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Center (38%): 3D SD Turntable + 10-Stat Combat Telemetry with Delta Previews
      Column(
        modifier = Modifier.weight(0.38f).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SdTurntablePreviewCard(
          doll = doll,
          onOpenFullscreenInspect = { onInspectDoll(doll.id) },
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )

        val st = doll.effectiveStats
        val deltaTarget = previewItem
        Card(
          colors = CardDefaults.cardColors(containerColor = Color.White),
          border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
        ) {
          Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              StatBadge("HP", "${st.maxHp}", deltaTarget?.hpBonus ?: 0)
              StatBadge("ARM", "${st.armor}", deltaTarget?.armorBonus ?: 0)
              StatBadge("EVA", "${(st.evasion * 100).toInt()}%", ((deltaTarget?.evaBonus ?: 0f) * 100).toInt())
              StatBadge("FP", "${st.firepower}", if (deltaTarget != null && deltaTarget.fpMultiplier != 1f) ((st.firepower * (deltaTarget.fpMultiplier - 1f)).toInt()) else 0)
              StatBadge("AP", "${st.ap}", deltaTarget?.apBonus ?: 0)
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

      // Right (62%): Presets + Gear/Weapon Sockets + QoL Spatial Stash / Backpack Grid
      Column(
        modifier = Modifier.weight(0.62f).fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GunsmithRightTab.entries.forEach { tab ->
              val sel = tab == rightTab
              Surface(
                color = if (sel) SkyCerulean else Color.White,
                contentColor = if (sel) Color.White else TacticalInk,
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, if (sel) SkyCerulean else Color(0xFFCBD5E1)),
                modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(9.dp)).clickable { rightTab = tab },
              ) {
                Text(tab.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { onInspectDoll(doll.id) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
              Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
              Spacer(Modifier.width(4.dp))
              Text("3D 감상", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = { onApplyPreset(state.selectedPresetId) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
              Text("프리셋 일괄장착", style = MaterialTheme.typography.labelSmall)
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
                "작전 가방 (${state.backpackCols}x${state.backpackRows} 배낭 + 2x2 보안 케이스)",
                style = MaterialTheme.typography.titleMedium,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                GridVisualizer(
                  title = "배낭 (${state.backpackItems.size} items)",
                  cols = state.backpackCols,
                  rows = state.backpackRows,
                  items = state.backpackItems,
                  accent = SkyCerulean,
                )
                GridVisualizer(
                  title = "2x2 보안 케이스 (${state.secureCaseItems.size} items)",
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
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
              ) {
                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                  Text("전술 방어구 4슬롯 (터치 시 창고로 해제)", style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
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
                  Text("무기 파츠 4소켓 (터치 시 분리)", style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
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

            // Anti-Friction Stash QoL Bar: Auto-Sort, Category Filters, Text Search (FR-08.2)
            item {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                  value = state.stashSearchQuery,
                  onValueChange = onSetStashSearch,
                  placeholder = { Text("창고 검색...", style = MaterialTheme.typography.labelSmall) },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                Button(
                  onClick = onAutoSortStash,
                  colors = ButtonDefaults.buttonColors(containerColor = SkyCerulean),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                  Icon(Icons.Filled.Sort, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("자동 정렬", style = MaterialTheme.typography.labelSmall)
                }
              }
            }

            item {
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                StashFilterPill("전체 (${state.stashItems.size})", state.stashFilterCategory == null) { onSetStashFilter(null) }
                StashFilterPill("방어구/장비", state.stashFilterCategory == ItemCategory.GEAR) { onSetStashFilter(ItemCategory.GEAR) }
                StashFilterPill("무기 파츠", state.stashFilterCategory == ItemCategory.WEAPON_MOD) { onSetStashFilter(ItemCategory.WEAPON_MOD) }
                StashFilterPill("교역 부품", state.stashFilterCategory == ItemCategory.BARTER_TECH) { onSetStashFilter(ItemCategory.BARTER_TECH) }
              }
            }

            items(filteredStash) { item ->
              val equippable =
                item.category == ItemCategory.GEAR || item.category == ItemCategory.WEAPON_MOD
              Surface(
                color = if (previewItem == item) Color(0xFFE0F2FE) else Color.White,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (previewItem == item) SkyCerulean else Color(0xFFD8E3EE)),
                modifier = Modifier.clickable { previewItem = if (previewItem == item) null else item },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    val slotName = item.gearSlot?.label ?: item.modSlot?.label ?: "교역 부품"
                    Text(
                      "$slotName • ${item.gridW}x${item.gridH} • ${describeItemDelta(item)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = TacticalMuted,
                    )
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                      onClick = { onLinkedSearchMarket(item.shortTag) },
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                      Icon(Icons.Filled.Search, contentDescription = "교역소 검색", modifier = Modifier.size(14.dp))
                    }
                    if (equippable) {
                      Button(
                        onClick = {
                          previewItem = null
                          onEquipFromStash(doll.id, item)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintTeal),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      ) {
                        Text("장착")
                      }
                    } else {
                      Text("₽ ${item.barterValue}", style = MaterialTheme.typography.labelMedium, color = WarmMarigold, fontWeight = FontWeight.Bold)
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
}

@Composable
private fun StashFilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
  Surface(
    color = if (selected) SkyCerulean else Color.White,
    contentColor = if (selected) Color.White else TacticalInk,
    shape = RoundedCornerShape(7.dp),
    border = BorderStroke(1.dp, if (selected) SkyCerulean else Color(0xFFCBD5E1)),
    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(7.dp)).clickable(onClick = onClick),
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
  }
}

@Composable
private fun StatBadge(label: String, value: String, delta: Int = 0) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = TacticalMuted)
    Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TacticalInk)
    if (delta != 0) {
      Text(
        text = if (delta > 0) "+$delta" else "$delta",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (delta > 0) TacticalGreen else CoralRose,
      )
    }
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
        Text("해제", style = MaterialTheme.typography.labelSmall, color = CoralRose)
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
    Text(title, style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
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
                  .background(if (occupant != null) accent.copy(alpha = 0.28f) else Color(0xFFE2E8F0)),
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
              detectTapGestures { onOpenFullscreenInspect() }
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
            Text("128×128 Skin", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Image(
              bitmap = skinBmp,
              contentDescription = "128x128 Character Skin Atlas",
              filterQuality = FilterQuality.None,
              contentScale = ContentScale.Fit,
              modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFFE2E8F0), RoundedCornerShape(6.dp)).border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(6.dp)).padding(4.dp),
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Text("128×128 Gear", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Image(
              bitmap = gearBmp,
              contentDescription = "128x128 Gear and Weapon Atlas",
              filterQuality = FilterQuality.None,
              contentScale = ContentScale.Fit,
              modifier = Modifier.weight(1f).fillMaxWidth().background(Color(0xFFE2E8F0), RoundedCornerShape(6.dp)).border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(6.dp)).padding(4.dp),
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
        Surface(color = Color.White.copy(alpha = 0.88f), shape = RoundedCornerShape(8.dp)) {
          Text(
            text = "${doll.codename} · 128×128",
            style = MaterialTheme.typography.labelSmall,
            color = TacticalInk,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TurntableToggleChip("L2", showOverlay && !showAtlasSheet, "toggle_layer2_button") { showOverlay = !showOverlay }
          TurntableToggleChip(pose.label, pose != TurntablePose.IDLE && !showAtlasSheet, "cycle_pose_button") {
            val entries = TurntablePose.entries
            pose = entries[(pose.ordinal + 1) % entries.size]
          }
          TurntableToggleChip(if (showAtlasSheet) "3D" else "128×128", showAtlasSheet, "toggle_atlas_button") { showAtlasSheet = !showAtlasSheet }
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
    modifier = Modifier.minimumInteractiveComponentSize().testTag(tag).clip(RoundedCornerShape(7.dp)).clickable(onClick = onClick),
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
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
  return if (parts.isEmpty()) "₽ ${item.barterValue}" else parts.joinToString(", ")
}
