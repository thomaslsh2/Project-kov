package com.example.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.EquipmentItem
import com.example.domain.ItemCategory
import com.example.domain.WeaponModSlot
import com.example.ui.theme.AmberCta
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalSlateBg
import com.example.ui.theme.TacticalSlateBorder
import com.example.ui.theme.TacticalSlateElevated
import com.example.ui.theme.TacticalSlatePanel

/**
 * UI-11: Dual-Mode Weapon Modding & Preset Builder (무기 / 파츠)
 * Reference: GFL2 '슈팅스타' floating socket layout + EFT Edit Preset tree & strict AND filtering
 */
@Composable
fun WeaponModdingScreen(
  state: GrayboxUiState,
  onSelectDoll: (String) -> Unit,
  onEquipMod: (String, EquipmentItem) -> Unit,
  onUnequipMod: (String, WeaponModSlot) -> Unit,
  onApplyPreset: (String) -> Unit,
  onSavePreset: () -> Unit,
  onLinkedSearchMarket: (String) -> Unit,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onClickRubles: () -> Unit,
) {
  val doll =
    state.world.units.firstOrNull { !it.isEnemy && it.id == state.gunsmithDollId }
      ?: state.world.units.first { !it.isEnemy }
  var treePresetMode by remember { mutableStateOf(false) }
  var focusedSlot by remember { mutableStateOf<WeaponModSlot?>(null) }
  // Strict AND exact-match stat filters (FR-11.2)
  var requireAp by remember { mutableStateOf(false) }
  var requireMoveFire by remember { mutableStateOf(false) }
  var requireRange by remember { mutableStateOf(false) }

  val filteredParts =
    state.stashItems.filter { item ->
      item.category == ItemCategory.WEAPON_MOD &&
        (focusedSlot == null || item.modSlot == focusedSlot) &&
        (!requireAp || item.apBonus > 0) &&
        (!requireMoveFire || item.moveFireBonus > 0f) &&
        (!requireRange || item.rangeBonus > 0f)
    }

  Column(modifier = Modifier.fillMaxSize().background(TacticalSlateBg)) {
    PersistentQuickNavHeader(
      title = "${doll.archetype.weaponLabel} — 무기 / 파츠 개조 (UI-11)",
      subtitle = "장착 인형: ${doll.codename} · 실시간 탄도 & 4-소켓 모듈 워크벤치",
      stamina = state.stamina,
      maxStamina = state.maxStamina,
      rubles = state.rubles,
      darkTheme = true,
      onBack = onBack,
      onOpenQuickNav = onOpenQuickNav,
      onClickRubles = onClickRubles,
      extraRightContent = {
        Surface(
          color = if (treePresetMode) AmberCta else TacticalSlateElevated,
          shape = RoundedCornerShape(8.dp),
          border = BorderStroke(1.dp, if (treePresetMode) AmberCta else TacticalSlateBorder),
          modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { treePresetMode = !treePresetMode },
        ) {
          Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Filled.AccountTree, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            Text(if (treePresetMode) "표준 뷰" else "프리셋 트리", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      },
    )

    // Squad Weapon Selector Strip
    LazyRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(state.world.units.filter { !it.isEnemy }, key = { it.id }) { u ->
        val sel = u.id == doll.id
        Surface(
          color = if (sel) AmberCta else TacticalSlatePanel,
          border = BorderStroke(1.dp, if (sel) AmberCta else TacticalSlateBorder),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectDoll(u.id) },
        ) {
          Text(
            text = "${u.archetype.code} · ${u.archetype.weaponLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = SlateTextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }

    Row(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      // Left/Center (60%): 3D/Vector Weapon Workbench with Floating Socket Callouts or Tree View
      Surface(
        color = TacticalSlatePanel,
        border = BorderStroke(1.dp, TacticalSlateBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(0.60f).fillMaxHeight(),
      ) {
        if (treePresetMode) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("프리셋 의존 트리 (Auto-Scoped: ${doll.archetype.weaponLabel})", style = MaterialTheme.typography.titleMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onSavePreset) { Text("현재 프리셋 저장", color = SlateTextPrimary) }
                Button(onClick = { onApplyPreset(state.selectedPresetId) }, colors = ButtonDefaults.buttonColors(containerColor = AmberCta)) {
                  Text("프리셋 조립/부족구매", color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
            Text("Base Receiver (${doll.archetype.code}) ──┬── OPTIC ──► ${doll.loadout.mods[WeaponModSlot.OPTIC]?.name ?: "미장착"}", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
            Text("                              ├── MUZZLE ─► ${doll.loadout.mods[WeaponModSlot.MUZZLE]?.name ?: "미장착"}", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
            Text("                              ├── UNDERBARREL ─► ${doll.loadout.mods[WeaponModSlot.UNDERBARREL]?.name ?: "미장착"}", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
            Text("                              └── MAGAZINE ─► ${doll.loadout.mods[WeaponModSlot.MAGAZINE]?.name ?: "표준 탄창"}", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)

            Spacer(Modifier.weight(1f))
            Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp)) {
              Text(
                "호환성 안내: 동일 소켓에 파츠 장착 시 기존 부착물은 자동으로 기지 창고로 분리 보관됩니다.",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalGreen,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        } else {
          Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            // Stylized Tactical Weapon Silhouette Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
              val cx = size.width * 0.5f
              val cy = size.height * 0.5f
              // Receiver
              drawRect(Color(0xFF3A4452), Offset(cx - 130f, cy - 26f), Size(260f, 44f))
              // Barrel & Handguard
              drawRect(Color(0xFF2B323D), Offset(cx - 210f, cy - 16f), Size(85f, 22f))
              // Stock
              drawRect(Color(0xFF232830), Offset(cx + 125f, cy - 20f), Size(85f, 34f))
              // Magazine
              drawRect(Color(0xFF1F242B), Offset(cx - 18f, cy + 16f), Size(32f, 70f))
              // Mounted Optic glow
              if (doll.loadout.mods.containsKey(WeaponModSlot.OPTIC)) {
                drawRect(CrimsonDanger, Offset(cx - 10f, cy - 52f), Size(54f, 24f))
              }
              // Mounted Suppressor/Muzzle
              if (doll.loadout.mods.containsKey(WeaponModSlot.MUZZLE)) {
                drawRect(Color(0xFF475569), Offset(cx - 275f, cy - 15f), Size(65f, 20f))
              }
            }

            // Floating Socket Callouts matching GFL2 '슈팅스타' reference
            FloatingSocketBadge(
              slot = WeaponModSlot.OPTIC,
              mounted = doll.loadout.mods[WeaponModSlot.OPTIC],
              selected = focusedSlot == WeaponModSlot.OPTIC,
              onSelect = { focusedSlot = if (focusedSlot == WeaponModSlot.OPTIC) null else WeaponModSlot.OPTIC },
              onDetach = { onUnequipMod(doll.id, WeaponModSlot.OPTIC) },
              modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
            )
            FloatingSocketBadge(
              slot = WeaponModSlot.MUZZLE,
              mounted = doll.loadout.mods[WeaponModSlot.MUZZLE],
              selected = focusedSlot == WeaponModSlot.MUZZLE,
              onSelect = { focusedSlot = if (focusedSlot == WeaponModSlot.MUZZLE) null else WeaponModSlot.MUZZLE },
              onDetach = { onUnequipMod(doll.id, WeaponModSlot.MUZZLE) },
              modifier = Modifier.align(Alignment.CenterStart),
            )
            FloatingSocketBadge(
              slot = WeaponModSlot.UNDERBARREL,
              mounted = doll.loadout.mods[WeaponModSlot.UNDERBARREL],
              selected = focusedSlot == WeaponModSlot.UNDERBARREL,
              onSelect = { focusedSlot = if (focusedSlot == WeaponModSlot.UNDERBARREL) null else WeaponModSlot.UNDERBARREL },
              onDetach = { onUnequipMod(doll.id, WeaponModSlot.UNDERBARREL) },
              modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 14.dp),
            )
            FloatingSocketBadge(
              slot = WeaponModSlot.MAGAZINE,
              mounted = doll.loadout.mods[WeaponModSlot.MAGAZINE],
              selected = focusedSlot == WeaponModSlot.MAGAZINE,
              onSelect = { focusedSlot = if (focusedSlot == WeaponModSlot.MAGAZINE) null else WeaponModSlot.MAGAZINE },
              onDetach = { onUnequipMod(doll.id, WeaponModSlot.MAGAZINE) },
              modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
            )

            // Real-time Ballistics Bars (Bottom-Right)
            val st = doll.effectiveStats
            Surface(
              color = TacticalSlateElevated.copy(alpha = 0.92f),
              border = BorderStroke(1.dp, TacticalSlateBorder),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.align(Alignment.BottomEnd).width(210.dp),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("실시간 탄도 성능", style = MaterialTheme.typography.labelSmall, color = AmberCta, fontWeight = FontWeight.Bold)
                BallisticBar("화력 (FP)", "${st.firepower}", (st.firepower / 180f).coerceIn(0.1f, 1f), AmberCta)
                BallisticBar("관통 (AP)", "${st.ap}", (st.ap / 40f).coerceIn(0.1f, 1f), TacticalCyan)
                BallisticBar("이동사격", "${(st.moveFireScalar * 100).toInt()}%", st.moveFireScalar, TacticalGreen)
                BallisticBar("사거리", "${st.rangeHex} Hex", (st.rangeHex / 8f).coerceIn(0.1f, 1f), SlateTextPrimary)
              }
            }
          }
        }
      }

      // Right (40%): Exact-Match AND Filter + Owned Parts Shelf + Linked Search
      Surface(
        color = TacticalSlatePanel,
        border = BorderStroke(1.dp, TacticalSlateBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.weight(0.40f).fillMaxHeight(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("보유 파츠 선반 · 엄격 일치 필터(AND)", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AndFilterChip("AP+", requireAp) { requireAp = !requireAp }
            AndFilterChip("이동사격+", requireMoveFire) { requireMoveFire = !requireMoveFire }
            AndFilterChip("사거리+", requireRange) { requireRange = !requireRange }
          }

          if (filteredParts.isEmpty()) {
            Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("조건에 일치하는 파츠가 창고에 없습니다.", style = MaterialTheme.typography.labelMedium, color = SlateTextMuted)
                Button(
                  onClick = { onLinkedSearchMarket(focusedSlot?.label ?: "AP") },
                  colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
                  modifier = Modifier.testTag("modding_linked_search_empty"),
                ) {
                  Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("교역소에서 파츠 연관 검색", color = Color.White, fontWeight = FontWeight.Bold)
                }
              }
            }
          } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
              items(filteredParts) { part ->
                Surface(color = TacticalSlateElevated, border = BorderStroke(1.dp, TacticalSlateBorder), shape = RoundedCornerShape(8.dp)) {
                  Row(modifier = Modifier.fillMaxWidth().padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(part.name, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                      Text("${part.modSlot?.label} · AP+${part.apBonus} Rng+${part.rangeBonus} MvF+${part.moveFireBonus}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      OutlinedButton(
                        onClick = { onLinkedSearchMarket(part.shortTag) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                      ) {
                        Icon(Icons.Filled.Search, contentDescription = "연관 검색", tint = SlateTextMuted, modifier = Modifier.size(14.dp))
                      }
                      Button(
                        onClick = { onEquipMod(doll.id, part) },
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalGreen),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      ) {
                        Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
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
}

@Composable
private fun FloatingSocketBadge(
  slot: WeaponModSlot,
  mounted: EquipmentItem?,
  selected: Boolean,
  onSelect: () -> Unit,
  onDetach: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TacticalSlateElevated.copy(alpha = 0.94f),
    border = BorderStroke(1.5.dp, if (selected) AmberCta else if (mounted != null) TacticalGreen else TacticalSlateBorder),
    shape = RoundedCornerShape(8.dp),
    modifier = modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable(onClick = onSelect),
  ) {
    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Column {
        Text(slot.label, style = MaterialTheme.typography.labelSmall, color = TacticalCyan, fontWeight = FontWeight.Bold)
        Text(mounted?.shortTag ?: "미장착", style = MaterialTheme.typography.labelMedium, color = if (mounted != null) SlateTextPrimary else SlateTextMuted, fontWeight = FontWeight.Bold)
      }
      if (mounted != null) {
        Text(
          text = "해제",
          style = MaterialTheme.typography.labelSmall,
          color = CrimsonDanger,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.clickable(onClick = onDetach).padding(horizontal = 4.dp, vertical = 2.dp),
        )
      }
    }
  }
}

@Composable
private fun AndFilterChip(label: String, active: Boolean, onClick: () -> Unit) {
  Surface(
    color = if (active) TacticalGreen.copy(alpha = 0.25f) else TacticalSlateElevated,
    border = BorderStroke(1.dp, if (active) TacticalGreen else TacticalSlateBorder),
    shape = RoundedCornerShape(7.dp),
    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(7.dp)).clickable(onClick = onClick),
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) TacticalGreen else SlateTextMuted, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
  }
}

@Composable
private fun BallisticBar(label: String, value: String, progress: Float, color: Color) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
      Text(value, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
    }
    LinearProgressIndicator(
      progress = { progress },
      modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
      color = color,
      trackColor = TacticalSlateBg,
    )
  }
}
