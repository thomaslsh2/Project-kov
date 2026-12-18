package com.example.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.EquipmentItem
import com.example.domain.GearSlot
import com.example.domain.ItemCategory
import com.example.domain.TDollArchetype
import com.example.domain.UnitRuntimeState
import com.example.domain.WeaponModSlot
import com.example.ui.theme.AmberCta
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalSlateBorder
import com.example.ui.theme.TacticalSlateElevated
import com.example.ui.theme.TacticalSlatePanel

/**
 * UI-05: GFL2-Inspired Right Deployment & Preset Drawer
 * - 나의 인형 / 친구 조력 tabs
 * - 정비실 세팅 사용 preset dropdown + Inline Quick-Edit Gear button
 * - Archetype filter pills + Squad Power readout + Amber-Orange 작전 시작 CTA
 */
@Composable
fun DeploymentRightDrawer(
  state: GrayboxUiState,
  selectedDoll: UnitRuntimeState,
  onSelectDoll: (String) -> Unit,
  onToggleDeployed: (String) -> Unit,
  onApplyPreset: (String) -> Unit,
  onOpenInlineGear: () -> Unit,
  onInspectDoll: () -> Unit,
  onEngage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var unitTab by remember { mutableIntStateOf(0) } // 0: 나의 인형, 1: 친구 조력
  var filterArch by remember { mutableStateOf<TDollArchetype?>(null) }
  var presetDropdownOpen by remember { mutableStateOf(false) }

  val currentPreset = state.loadoutPresets.firstOrNull { it.id == state.selectedPresetId } ?: state.loadoutPresets.first()
  val friendlyUnits =
    state.world.units
      .filter { !it.isEnemy && (filterArch == null || it.archetype == filterArch) }

  Surface(
    color = TacticalSlatePanel.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, TacticalSlateBorder),
    shape = RoundedCornerShape(14.dp),
    shadowElevation = 6.dp,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
      // Header: 인형 배치 & 작전 능력
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "인형 배치 ${state.deployedSquadIds.size}/6",
          style = MaterialTheme.typography.labelMedium,
          color = SlateTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "작전능력 ${state.activeSquadPower}",
          style = MaterialTheme.typography.labelSmall,
          color = AmberCta,
          fontWeight = FontWeight.Bold,
        )
      }

      // Tabs: 나의 인형 / 친구 조력
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf("나의 인형", "친구 조력").forEachIndexed { idx, label ->
          val sel = unitTab == idx
          Surface(
            color = if (sel) TacticalSlateElevated else Color.Transparent,
            border = BorderStroke(1.dp, if (sel) AmberCta else TacticalSlateBorder),
            shape = RoundedCornerShape(7.dp),
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(7.dp)).clickable { unitTab = idx },
          ) {
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (sel) SlateTextPrimary else SlateTextMuted,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      // Preset Dropdown ("정비실 세팅 사용") + Inline Quick-Edit Gear (FR-05.3)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f)) {
          Surface(
            color = TacticalSlateElevated,
            border = BorderStroke(1.dp, TacticalSlateBorder),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { presetDropdownOpen = true },
          ) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(currentPreset.name, style = MaterialTheme.typography.labelSmall, color = TacticalCyan, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
              Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(14.dp))
            }
          }
          DropdownMenu(expanded = presetDropdownOpen, onDismissRequest = { presetDropdownOpen = false }) {
            state.loadoutPresets.forEach { preset ->
              DropdownMenuItem(
                text = { Text(preset.name) },
                onClick = {
                  presetDropdownOpen = false
                  onApplyPreset(preset.id)
                },
              )
            }
          }
        }

        IconButton(onClick = onOpenInlineGear, modifier = Modifier.testTag("deployment_quick_edit_gear_button")) {
          Icon(Icons.Filled.Build, contentDescription = "장비 빠른 편집", tint = AmberCta, modifier = Modifier.size(18.dp))
        }
      }

      // Archetype filter pills
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FilterPill("ALL", filterArch == null) { filterArch = null }
        TDollArchetype.entries.forEach { arch ->
          FilterPill(arch.code, filterArch == arch) { filterArch = arch }
        }
      }

      // Unit List
      if (unitTab == 1) {
        Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
          Text(
            "서클 지원 인형 연결 대기 중 — 현재 404 정규 분대로 출격합니다.",
            style = MaterialTheme.typography.labelSmall,
            color = SlateTextMuted,
            modifier = Modifier.padding(12.dp),
          )
        }
      } else {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          items(friendlyUnits, key = { it.id }) { u ->
            val sel = u.id == selectedDoll.id
            val deployed = u.id in state.deployedSquadIds
            Surface(
              color = if (sel) TacticalCyan.copy(alpha = 0.16f) else TacticalSlateElevated,
              border = BorderStroke(1.dp, if (sel) TacticalCyan else TacticalSlateBorder),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectDoll(u.id) },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${u.archetype.code} · ${u.codename.substringAfter("'").removeSuffix("'")}", style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                  Text("ARM ${u.effectiveStats.armor} · AP ${u.effectiveStats.ap}", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                }
                Surface(
                  color = if (deployed) AmberCta else TacticalSlatePanel,
                  shape = RoundedCornerShape(5.dp),
                  modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(5.dp)).clickable { onToggleDeployed(u.id) },
                ) {
                  Icon(Icons.Filled.Check, contentDescription = "배치 토글", tint = if (deployed) Color.White else SlateTextMuted, modifier = Modifier.padding(4.dp).size(14.dp))
                }
              }
            }
          }
        }
      }

      // Inspect 3D & Primary CTA: 작전 시작 (Amber-Orange)
      OutlinedButton(
        onClick = onInspectDoll,
        border = BorderStroke(1.dp, TacticalSlateBorder),
        contentPadding = PaddingValues(vertical = 6.dp),
        modifier = Modifier.fillMaxWidth().testTag("inspect_selected_doll_button"),
      ) {
        Icon(Icons.Filled.Visibility, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text("3D 크게 감상", style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary)
      }

      Button(
        onClick = onEngage,
        colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
        modifier = Modifier.fillMaxWidth().testTag("engage_raid_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("작전 시작", fontWeight = FontWeight.Bold, color = Color.White)
      }
    }
  }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
  Surface(
    color = if (selected) AmberCta else TacticalSlateElevated,
    shape = RoundedCornerShape(6.dp),
    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) Color.White else SlateTextMuted,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
    )
  }
}

/**
 * FR-05.3: Context-Jumping Inline Gear/Mod Editor inside Deployment
 */
@Composable
fun InlineQuickGearModal(
  state: GrayboxUiState,
  doll: UnitRuntimeState,
  onEquipItem: (String, EquipmentItem) -> Unit,
  onUnequipGear: (String, GearSlot) -> Unit,
  onUnequipMod: (String, WeaponModSlot) -> Unit,
  onClose: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
      border = BorderStroke(1.dp, TacticalSlateBorder),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(0.86f).fillMaxHeight(0.82f),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column {
            Text("빠른 장비 및 파츠 편집 — ${doll.codename}", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
            Text("배치 화면을 이탈하지 않고 창고 아이템을 즉시 교체합니다.", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
          }
          IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "닫기", tint = SlateTextMuted)
          }
        }

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("장착 슬롯 (터치 시 해제)", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
            GearSlot.entries.forEach { slot ->
              val eq = doll.loadout.gear[slot]
              Surface(
                color = TacticalSlateElevated,
                border = BorderStroke(1.dp, if (eq != null) TacticalGreen else TacticalSlateBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().clickable(enabled = eq != null) { onUnequipGear(doll.id, slot) },
              ) {
                Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(slot.label, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                  Text(eq?.name ?: "미장착", style = MaterialTheme.typography.labelSmall, color = if (eq != null) TacticalGreen else SlateTextMuted, fontWeight = FontWeight.Bold)
                }
              }
            }
            WeaponModSlot.entries.forEach { slot ->
              val mod = doll.loadout.mods[slot]
              Surface(
                color = TacticalSlateElevated,
                border = BorderStroke(1.dp, if (mod != null) TacticalCyan else TacticalSlateBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().clickable(enabled = mod != null) { onUnequipMod(doll.id, slot) },
              ) {
                Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(slot.label, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                  Text(mod?.name ?: "기본", style = MaterialTheme.typography.labelSmall, color = if (mod != null) TacticalCyan else SlateTextMuted, fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("창고 보유 장비/파츠 (${state.stashItems.size})", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              items(state.stashItems.filter { it.category != ItemCategory.BARTER_TECH }) { item ->
                Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp)) {
                  Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(item.name, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                      Text("${item.gridW}x${item.gridH} · ARM+${item.armorBonus} AP+${item.apBonus}", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                    }
                    Button(
                      onClick = { onEquipItem(doll.id, item) },
                      colors = ButtonDefaults.buttonColors(containerColor = TacticalGreen),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                      Text("장착", color = Color.White, style = MaterialTheme.typography.labelSmall)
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

/**
 * UI-06B: Pause / Tactical Info Overlay + Crimson Abort 2nd Confirmation Modal
 */
@Composable
fun CombatPauseInfoOverlay(
  state: GrayboxUiState,
  onSetTimeScale: (Float) -> Unit,
  onToggleNumericTelemetry: (Boolean) -> Unit,
  onRequestAbort: () -> Unit,
  onConfirmAbort: () -> Unit,
  onDismissAbort: () -> Unit,
  onResume: () -> Unit,
) {
  var activeTab by remember { mutableIntStateOf(0) }
  val navTabs = listOf("전장 정보", "전투 속도", "시스템 설정")
  val obj = state.world.objectives
  val aliveEnemies = state.world.units.filter { it.isEnemy && it.isAlive }

  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.68f)),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
      border = BorderStroke(1.dp, TacticalSlateBorder),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(0.86f).fillMaxHeight(0.82f),
    ) {
      Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("작전 전술 일시정지 (UI-06B)", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
        HorizontalDivider(color = TacticalSlateBorder)

        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          // Left Nav Rail
          Column(modifier = Modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            navTabs.forEachIndexed { idx, label ->
              val sel = activeTab == idx
              Surface(
                color = if (sel) AmberCta.copy(alpha = 0.2f) else TacticalSlateElevated,
                border = BorderStroke(1.dp, if (sel) AmberCta else TacticalSlateBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { activeTab = idx },
              ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
              }
            }
          }

          // Main Content Panel
          Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              when (activeTab) {
                0 -> {
                  Text("실시간 작전 목표 현황", style = MaterialTheme.typography.labelMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
                  Text("• 중앙 Relay 점령: ${((obj.captureProgress / obj.captureTargetSeconds) * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
                  Text("• 잔여 적군 (${aliveEnemies.size}기): ${aliveEnemies.joinToString { it.codename }}", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                  Text("• 2x2 보안 케이스 확보 아이템: ${state.secureCaseItems.size}개", style = MaterialTheme.typography.labelMedium, color = TacticalGreen)
                }
                1 -> {
                  Text("전술 시뮬레이션 시간 배속", style = MaterialTheme.typography.labelMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.25f to "0.25x 전술 슬로우", 1.0f to "1.0x 표준", 2.0f to "2.0x 고속").forEach { (scale, label) ->
                      val sel = state.timeScale == scale
                      Surface(
                        color = if (sel) AmberCta else TacticalSlatePanel,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSetTimeScale(scale) },
                      ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                      }
                    }
                  }
                }
                else -> {
                  Text("HUD 텔레메트리 설정", style = MaterialTheme.typography.labelMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
                  OutlinedButton(onClick = { onToggleNumericTelemetry(!state.numericTelemetryEnabled) }) {
                    Text(if (state.numericTelemetryEnabled) "수치형 HP/ARM 표시: ON" else "수치형 HP/ARM 표시: OFF", color = SlateTextPrimary)
                  }
                }
              }
            }
          }
        }

        // Spatial separation: Retreat/Abort (Crimson Bottom-Left) vs Resume (Amber Bottom-Right)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Button(
            onClick = onRequestAbort,
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger),
            modifier = Modifier.testTag("pause_abort_button"),
          ) {
            Text("작전 포기 / 철수", color = Color.White, fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = onResume,
            colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
            modifier = Modifier.testTag("pause_resume_button"),
          ) {
            Text("작전 재개", color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    // 2nd Confirmation Modal for Abort (FR-06.8)
    if (state.showAbortConfirmDialog) {
      Card(
        colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
        border = BorderStroke(2.dp, CrimsonDanger),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(0.76f),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonDanger)
            Text("작전 중도 포기 확인", style = MaterialTheme.typography.titleMedium, color = CrimsonDanger, fontWeight = FontWeight.Bold)
          }
          Text(
            "지금 철수하면 2x2 보안 케이스(${state.secureCaseItems.size}개)를 제외한 배낭 전리품(${state.backpackItems.size}개)을 모두 상실합니다.",
            style = MaterialTheme.typography.bodyMedium,
            color = SlateTextPrimary,
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onDismissAbort, modifier = Modifier.weight(1f)) {
              Text("돌아가기", color = SlateTextPrimary)
            }
            Button(
              onClick = onConfirmAbort,
              colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger),
              modifier = Modifier.weight(1f).testTag("confirm_abort_operation_button"),
            ) {
              Text("철수 확정", color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}
