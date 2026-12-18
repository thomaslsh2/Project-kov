package com.example.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppScreen
import com.example.domain.ContainerStatus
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
import com.example.ui.theme.WarmMarigoldBright

/**
 * UI-07: Post-Operation / Extraction Results
 * - Side-by-side Extracted Bag & 2x2 Case vs Base Stash
 * - 1-Click Repair All (₽), Quick-Sell All (₽), Bank All
 * - Direct CTAs: 재출격, 정비실로 이동, 로비로 복귀
 */
@Composable
fun PostOpResultsScreen(
  state: GrayboxUiState,
  onRepairAll: () -> Unit,
  onQuickSellAll: () -> Unit,
  onBankAndExitTo: (AppScreen) -> Unit,
  onRedeploy: () -> Unit,
) {
  val obj = state.world.objectives
  val aliveCount = state.world.units.count { !it.isEnemy && it.isAlive }
  val lootedCount = state.world.lootContainers.count { it.status == ContainerStatus.LOOTED }
  val stars =
    (if (obj.isExtracted) 1 else 0) +
      (if (aliveCount == 6) 1 else 0) +
      (if (lootedCount > 0) 1 else 0)
  val extractedList = state.backpackItems + state.secureCaseItems
  val totalBagValue = extractedList.sumOf { it.item.barterValue }

  Column(
    modifier = Modifier.fillMaxSize().background(TacticalSlateBg).padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // Outcome Header
    Surface(
      color = TacticalSlatePanel,
      border = BorderStroke(1.5.dp, if (obj.isExtracted) TacticalGreen else CrimsonDanger),
      shape = RoundedCornerShape(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (obj.isExtracted) "작전 완수 · 탈출 성공 (SURVIVED)" else "작전 중단 · 보안 케이스만 회수 (MIA/ABORT)",
            style = MaterialTheme.typography.headlineSmall,
            color = if (obj.isExtracted) TacticalGreen else CrimsonDanger,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "생존 인형 $aliveCount/6 · 적 격파 ${obj.enemiesEliminated}/${obj.totalEnemies} · 보급함 $lootedCount · 정산 보너스 +₽ ${state.lastEarnedRubles}",
            style = MaterialTheme.typography.labelMedium,
            color = SlateTextMuted,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          for (i in 1..3) {
            Icon(
              Icons.Filled.Star,
              contentDescription = null,
              tint = if (i <= stars) WarmMarigoldBright else TacticalSlateBorder,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }
    }

    // Side-by-Side Loot Transfer & Maintenance (FR-07.1, FR-07.2)
    Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      // Left: Extracted Bag & 2x2 Secure Case
      Surface(
        color = TacticalSlatePanel,
        border = BorderStroke(1.dp, TacticalSlateBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).fillMaxHeight(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("회수된 전리품 (${extractedList.size}종 · ₽ $totalBagValue)", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
            if (extractedList.isNotEmpty()) {
              OutlinedButton(
                onClick = onQuickSellAll,
                border = BorderStroke(1.dp, AmberCta),
                modifier = Modifier.testTag("post_op_quick_sell_button"),
              ) {
                Icon(Icons.Filled.Sell, contentDescription = null, tint = AmberCta, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("상인 일괄 매각 (₽ $totalBagValue)", color = AmberCta)
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GridVisualizer(
              title = "배낭 (${state.backpackCols}x${state.backpackRows})",
              cols = state.backpackCols,
              rows = state.backpackRows,
              items = state.backpackItems,
              accent = TacticalCyan,
            )
            GridVisualizer(
              title = "2x2 보안 케이스",
              cols = 2,
              rows = 2,
              items = state.secureCaseItems,
              accent = AmberCta,
            )
          }
        }
      }

      // Right: Base Stash Preview & 1-Click Repair
      Surface(
        color = TacticalSlatePanel,
        border = BorderStroke(1.dp, TacticalSlateBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(1f).fillMaxHeight(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("기지 창고 (${state.stashItems.size} 보유)", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
            Button(
              onClick = onRepairAll,
              enabled = state.repairNeededRubles > 0,
              colors = ButtonDefaults.buttonColors(containerColor = TacticalCyan),
              modifier = Modifier.testTag("post_op_repair_all_button"),
            ) {
              Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (state.repairNeededRubles > 0) "일괄 수리 (₽ ${state.repairNeededRubles})" else "내구도 양호", fontWeight = FontWeight.Bold)
            }
          }

          LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(state.stashItems) { item ->
              Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("${item.shortTag} · ${item.name}", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
                  Text("₽ ${item.barterValue}", style = MaterialTheme.typography.labelSmall, color = AmberCta, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }

    // Bottom Direct Exit CTAs (FR-07.3)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedButton(
        onClick = { onBankAndExitTo(AppScreen.MAIN_LOBBY) },
        border = BorderStroke(1.dp, TacticalSlateBorder),
        modifier = Modifier.weight(1f).testTag("post_op_lobby_button"),
      ) {
        Icon(Icons.Filled.Home, contentDescription = null, tint = SlateTextPrimary, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text("창고 보관 후 로비", color = SlateTextPrimary)
      }
      OutlinedButton(
        onClick = { onBankAndExitTo(AppScreen.ARMORY_REFITTING) },
        border = BorderStroke(1.dp, TacticalCyan),
        modifier = Modifier.weight(1f).testTag("post_op_refit_button"),
      ) {
        Icon(Icons.Filled.Build, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text("정비실로 이동", color = TacticalCyan)
      }
      Button(
        onClick = onRedeploy,
        colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
        modifier = Modifier.weight(1f).testTag("bank_loot_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text("창고 이관 및 재출격", fontWeight = FontWeight.Bold, color = Color.White)
      }
    }
  }
}
