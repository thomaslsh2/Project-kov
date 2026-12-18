package com.example.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.HubCatalog
import com.example.domain.SortieMode
import com.example.domain.TimeOfDay
import com.example.ui.theme.AmberCta
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.DioramaSurface
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.TacticalMuted
import com.example.ui.theme.TacticalSlateBg
import com.example.ui.theme.TacticalSlateBorder
import com.example.ui.theme.TacticalSlateElevated
import com.example.ui.theme.TacticalSlatePanel
import com.example.ui.theme.WarmMarigoldBright

/**
 * UI-02: Sortie — Mode Selection (스토리 전역 / 전술 탈출 / 보급 작전 / 모의 작전)
 */
@Composable
fun SortieModeSelectionScreen(
  state: GrayboxUiState,
  onSelectMode: (SortieMode) -> Unit,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onClickRubles: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize().background(TacticalSlateBg)) {
    PersistentQuickNavHeader(
      title = "출격준비 — 작전 모드 선택 (UI-02)",
      subtitle = "//.AEGIS-80 OPERATION DISPATCH · 3-CLICK CORE LOOP",
      stamina = state.stamina,
      maxStamina = state.maxStamina,
      rubles = state.rubles,
      darkTheme = true,
      onBack = onBack,
      onOpenQuickNav = onOpenQuickNav,
      onClickRubles = onClickRubles,
    )

    // Segmented Mode Tabs
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SortieMode.entries.forEach { mode ->
        val sel = mode == state.selectedSortieMode
        Surface(
          color = if (sel) TacticalSlateElevated else TacticalSlatePanel,
          border = BorderStroke(1.dp, if (sel) AmberCta else TacticalSlateBorder),
          shape = RoundedCornerShape(8.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(8.dp))
              .clickable { onSelectMode(mode) }
              .testTag("mode_tab_${mode.name.lowercase()}"),
        ) {
          Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(mode.titleKo, style = MaterialTheme.typography.labelMedium, color = if (sel) AmberCta else SlateTextPrimary, fontWeight = FontWeight.Bold)
            Box(modifier = Modifier.padding(top = 3.dp).width(42.dp).height(2.dp).background(if (sel) AmberCta else Color.Transparent))
          }
        }
      }
    }

    // Horizontal Carousel of Vertical Mode Cards (FR-02.1)
    LazyRow(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(SortieMode.entries, key = { it.name }) { mode ->
        val accent =
          when (mode) {
            SortieMode.EXTRACTION_RAID -> AmberCta
            SortieMode.STORY_CAMPAIGN -> TacticalCyan
            SortieMode.SUPPLY_OPS -> TacticalGreen
            SortieMode.SIMULATION_LAB -> Color(0xFFC084FC)
          }
        val unlocked = state.commanderLevel >= mode.minLevel

        Card(
          colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
          border = BorderStroke(1.5.dp, if (mode == state.selectedSortieMode) accent else TacticalSlateBorder),
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier.width(248.dp)
              .fillMaxHeight()
              .padding(bottom = 10.dp)
              .clickable(enabled = unlocked) { onSelectMode(mode) }
              .testTag("mode_card_${mode.name.lowercase()}"),
        ) {
          Column(modifier = Modifier.fillMaxSize()) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(100.dp)
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(accent.copy(alpha = 0.35f), TacticalSlatePanel),
                    )
                  )
                  .padding(14.dp),
            ) {
              Column(modifier = Modifier.align(Alignment.TopStart)) {
                Text(mode.code, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                Text(mode.titleKo, style = MaterialTheme.typography.headlineSmall, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
              }
              Surface(
                color = if (mode.gearLossOn) CrimsonDanger else TacticalGreen,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.align(Alignment.BottomEnd),
              ) {
                Text(
                  text = if (mode.gearLossOn) "장비 손실 ON" else "장비 손실 OFF",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }

            Column(
              modifier = Modifier.fillMaxSize().padding(14.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Filled.Bolt, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                  Text(
                    text = if (mode.staminaCost == 0) "소모 스태미나: 없음 (무료)" else "입장 비용: 스태미나 ${mode.staminaCost} · Lv.${mode.minLevel}+",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateTextPrimary,
                  )
                }
                Text("핵심 보상 미리보기", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, TacticalSlateBorder)) {
                  Text(
                    text = mode.rewardSummary,
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateTextPrimary,
                    modifier = Modifier.padding(10.dp),
                  )
                }
              }

              Button(
                onClick = { onSelectMode(mode) },
                colors = ButtonDefaults.buttonColors(containerColor = if (mode == SortieMode.EXTRACTION_RAID) AmberCta else accent),
                modifier = Modifier.fillMaxWidth().testTag("enter_mode_${mode.name.lowercase()}"),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (mode == SortieMode.SIMULATION_LAB) "그레이박스 랩 열기" else "작전 구역 선택",
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * UI-03: Stage Selection & Unified Tactical Briefing
 * Reference: GFL2 Campaign Chapter List (1.0 쌍추연역) + Topographic Node Map (DF-1-1, DF-1-2) + Unified Briefing Drawer
 */
@Composable
fun StageBriefingScreen(
  state: GrayboxUiState,
  onSelectChapter: (String) -> Unit,
  onSelectStage: (String) -> Unit,
  onToggleHard: (Boolean) -> Unit,
  onSelectTimeOfDay: (TimeOfDay) -> Unit,
  onToggleInsurance: () -> Unit,
  onConfirmLaunch: () -> Unit,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onClickRubles: () -> Unit,
) {
  val chapter = HubCatalog.chapters.firstOrNull { it.id == state.selectedChapterId } ?: HubCatalog.chapters.first()
  val stage = chapter.nodes.firstOrNull { it.id == state.selectedStageId } ?: chapter.nodes.first()
  val insuranceCost = if (state.selectedSortieMode.gearLossOn) 850 else 0
  val hasAnyOptic = state.world.units.any { !it.isEnemy && it.id in state.deployedSquadIds && it.loadout.mods.containsKey(com.example.domain.WeaponModSlot.OPTIC) }

  Column(modifier = Modifier.fillMaxSize().background(DioramaSurface)) {
    PersistentQuickNavHeader(
      title = "${chapter.indexCode} ${chapter.titleKo} — ${state.selectedSortieMode.titleKo}",
      subtitle = "노드 맵 선택 및 작전 브리핑 (UI-03)",
      stamina = state.stamina,
      maxStamina = state.maxStamina,
      rubles = state.rubles,
      darkTheme = false,
      onBack = onBack,
      onOpenQuickNav = onOpenQuickNav,
      onClickRubles = onClickRubles,
    )

    Row(modifier = Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      // Left 20%: Chapter List + Normal/Hard Toggle (GFL2 Reference)
      Surface(
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(0.22f).fillMaxHeight(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("전역 챕터", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = TacticalMuted)
          LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(HubCatalog.chapters, key = { it.id }) { ch ->
              val sel = ch.id == chapter.id
              Surface(
                color = if (sel) TacticalSlateBg else Color(0xFFF8FAFC),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (sel) AmberCta else Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectChapter(ch.id) },
              ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                  Column {
                    Text(ch.indexCode, style = MaterialTheme.typography.labelSmall, color = if (sel) AmberCta else TacticalMuted, fontWeight = FontWeight.Bold)
                    Text(ch.titleKo, style = MaterialTheme.typography.labelMedium, color = if (sel) SlateTextPrimary else TacticalInk, fontWeight = FontWeight.Bold)
                  }
                  Text("${ch.completedNodes}/${ch.totalNodes}", style = MaterialTheme.typography.labelSmall, color = if (sel) TacticalGreen else TacticalMuted)
                }
              }
            }
          }

          // Normal / Hard Toggle
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
              color = if (!state.isHardMode) TacticalSlateBg else Color(0xFFF1F5F9),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onToggleHard(false) },
            ) {
              Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text("노멀", style = MaterialTheme.typography.labelMedium, color = if (!state.isHardMode) Color.White else TacticalInk, fontWeight = FontWeight.Bold)
              }
            }
            Surface(
              color = if (state.isHardMode) CrimsonDanger else Color(0xFFF1F5F9),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onToggleHard(true) },
            ) {
              Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text("하드", style = MaterialTheme.typography.labelMedium, color = if (state.isHardMode) Color.White else TacticalInk, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Center 40%: Topographic Node Map (DF-1-1, DF-1-2, DF-1-3)
      Surface(
        color = Color(0xFFEAF0F6),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(0.40f).fillMaxHeight(),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          // Topographic grid lines & node connectors
          Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36f
            var x = 0f
            while (x < size.width) {
              drawLine(Color(0xFFCBD5E1).copy(alpha = 0.55f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
              x += step
            }
            var y = 0f
            while (y < size.height) {
              drawLine(Color(0xFFCBD5E1).copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
              y += step
            }
            drawLine(
              color = Color(0xFF64748B),
              start = Offset(size.width * 0.14f, size.height * 0.52f),
              end = Offset(size.width * 0.86f, size.height * 0.52f),
              strokeWidth = 3f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
            )
          }

          Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = "챕터 진도 ${((chapter.completedNodes.toFloat() / chapter.totalNodes) * 100).toInt()}% (${chapter.completedNodes}/${chapter.totalNodes})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TacticalInk,
              )
              Surface(color = if (state.isHardMode) CrimsonDanger else SkyCerulean, shape = RoundedCornerShape(6.dp)) {
                Text(
                  text = if (state.isHardMode) "HARD MODE" else "NORMAL",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }

            // Connected Stage Nodes
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              chapter.nodes.forEach { node ->
                val sel = node.id == stage.id
                Surface(
                  color = TacticalSlatePanel,
                  border = BorderStroke(if (sel) 2.5.dp else 1.dp, if (sel) AmberCta else TacticalSlateBorder),
                  shape = RoundedCornerShape(10.dp),
                  shadowElevation = if (sel) 6.dp else 2.dp,
                  modifier =
                    Modifier.weight(1f)
                      .minimumInteractiveComponentSize()
                      .clip(RoundedCornerShape(10.dp))
                      .clickable { onSelectStage(node.id) }
                      .testTag("stage_node_${node.id}"),
                ) {
                  Column {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Text(
                        text = if (node.isElite) "/ 정예 전투" else "/ 일반 전투",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (node.isElite) AmberCta else TacticalCyan,
                      )
                      Text(node.code, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                      Text(node.titleKo, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        for (s in 1..3) {
                          Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (s <= node.starsEarned) WarmMarigoldBright else TacticalSlateBorder,
                            modifier = Modifier.size(13.dp),
                          )
                        }
                      }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(4.dp).background(if (sel) AmberCta else TacticalSlateBorder))
                  }
                }
              }
            }

            Surface(color = Color.White.copy(alpha = 0.88f), shape = RoundedCornerShape(8.dp)) {
              Text(
                text = chapter.loreBlurb,
                style = MaterialTheme.typography.labelSmall,
                color = TacticalMuted,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }

      // Right 38%: Unified Briefing Drawer (FR-03.1, FR-03.2, FR-03.3)
      Surface(
        color = TacticalSlatePanel,
        border = BorderStroke(1.dp, TacticalSlateBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.weight(0.38f).fillMaxHeight(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
              Text("${stage.code} · ${stage.titleKo}", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
              Text("권장 작전능력 ${stage.recommendedPower} · 제한시간 ${stage.raidDurationSec}s", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
            }
          }

          HorizontalDivider(color = TacticalSlateBorder)

          // Time of Day Selector (FR-03.2)
          Text("작전 시간대 (EFT 환경 변수)", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            TimeOfDay.entries.forEach { tod ->
              val sel = tod == state.timeOfDay
              Surface(
                color = if (sel) TacticalCyan.copy(alpha = 0.2f) else TacticalSlateElevated,
                border = BorderStroke(1.dp, if (sel) TacticalCyan else TacticalSlateBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectTimeOfDay(tod) },
              ) {
                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(
                    if (tod == TimeOfDay.DAY) Icons.Filled.WbSunny else Icons.Filled.NightsStay,
                    contentDescription = null,
                    tint = if (tod == TimeOfDay.DAY) WarmMarigoldBright else TacticalCyan,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(tod.labelKo, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }

          if (state.timeOfDay == TimeOfDay.NIGHT && !hasAnyOptic) {
            Surface(color = CrimsonDanger.copy(alpha = 0.2f), border = BorderStroke(1.dp, CrimsonDanger), shape = RoundedCornerShape(8.dp)) {
              Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonDanger, modifier = Modifier.size(16.dp))
                Text(state.timeOfDay.warning.orEmpty(), style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary)
              }
            }
          }

          // Mission Objectives (Max 3)
          Text("작전 목표", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted, fontWeight = FontWeight.Bold)
          stage.objectives.forEach { obj ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = TacticalGreen, modifier = Modifier.size(14.dp))
              Text(obj, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary)
            }
          }

          // Enemy Roster & Loot Pool
          Text("적군 정보 & 전리품 풀", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted, fontWeight = FontWeight.Bold)
          Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp)) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              stage.enemySummary.forEach { e ->
                Text("• $e", style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary)
              }
              Text("보상: ${stage.lootPreview.joinToString(" · ")}", style = MaterialTheme.typography.labelSmall, color = AmberCta)
            }
          }

          // 1-Click Insurance Toggle (FR-03.3)
          if (state.selectedSortieMode.gearLossOn) {
            Surface(
              color = TacticalSlateElevated,
              border = BorderStroke(1.dp, if (state.insuranceEnabled) TacticalGreen else TacticalSlateBorder),
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleInsurance),
            ) {
              Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = state.insuranceEnabled, onCheckedChange = { onToggleInsurance() })
                Icon(Icons.Filled.Shield, contentDescription = null, tint = TacticalGreen, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text("장비 일괄 보험 가입", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                  Text("미탈출 시 4+4 장비·파츠 교역소 수령함 회수 (₽ $insuranceCost)", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                }
              }
            }
          }

          Button(
            onClick = onConfirmLaunch,
            colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
            modifier = Modifier.fillMaxWidth().testTag("briefing_confirm_launch_button"),
          ) {
            Text(
              text = "확인 · 출격 동기화 (${state.selectedSortieMode.staminaCost} 스태미나)",
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }
      }
    }
  }
}

/**
 * UI-04: Granular Telemetry Loading Screen with Abort Safety
 */
@Composable
fun RaidLoadingScreen(
  state: GrayboxUiState,
  onCancel: () -> Unit,
) {
  val phases = listOf("전장 헥스 생성", "엄폐물 및 보급 상자 배치", "세션 매칭", "동기화 대기")
  val canCancel = state.loadingPhaseIndex < 3

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(Color(0xFF0E1722), TacticalSlateBg, Color(0xFF141E2B)),
          )
        )
        .padding(24.dp),
  ) {
    Column(modifier = Modifier.align(Alignment.TopStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text("OPERATION LOADING // ${state.selectedStageId.uppercase()}", style = MaterialTheme.typography.headlineSmall, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
      Text("${state.selectedSortieMode.titleKo} · ${state.timeOfDay.labelKo} · 경과 ${state.loadingElapsedSec}s", style = MaterialTheme.typography.labelMedium, color = TacticalCyan)
    }

    // Center Tactical Summary & Tips (FR-04.3)
    Row(
      modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Surface(color = TacticalSlatePanel.copy(alpha = 0.9f), border = BorderStroke(1.dp, TacticalSlateBorder), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("출격 스쿼드 요약 (${state.deployedSquadIds.size}기)", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
          state.world.units.filter { !it.isEnemy && it.id in state.deployedSquadIds }.forEach { u ->
            Text("• [${u.archetype.code}] ${u.codename} — ARM ${u.effectiveStats.armor} · AP ${u.effectiveStats.ap}", style = MaterialTheme.typography.labelMedium, color = SlateTextMuted)
          }
        }
      }
      Surface(color = TacticalSlatePanel.copy(alpha = 0.9f), border = BorderStroke(1.dp, TacticalSlateBorder), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("전술 브리핑 팁", style = MaterialTheme.typography.titleMedium, color = AmberCta, fontWeight = FontWeight.Bold)
          Text("• Tier 2 고지대는 명중률 +12% 및 사거리 +0.75 Hex 보너스를 제공합니다.", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
          Text("• 6면 방향성 엄폐 중 완전 엄폐(Full Cover)는 적 사격 피해를 65% 경감합니다.", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
          Text("• 고가치 파츠는 사망 시에도 유지되는 2x2 보안 케이스에 우선 보관하세요.", style = MaterialTheme.typography.labelMedium, color = TacticalGreen)
        }
      }
    }

    // Bottom State Machine + Abort Safety (FR-04.1, FR-04.2)
    Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        phases.forEachIndexed { idx, label ->
          val active = idx == state.loadingPhaseIndex
          val done = idx < state.loadingPhaseIndex
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
              modifier =
                Modifier.size(10.dp)
                  .background(
                    when {
                      done -> TacticalGreen
                      active -> AmberCta
                      else -> TacticalSlateBorder
                    },
                    CircleShape,
                  ),
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (active || done) SlateTextPrimary else SlateTextMuted, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
          }
        }
      }

      LinearProgressIndicator(
        progress = { state.loadingProgress },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        color = AmberCta,
        trackColor = TacticalSlateElevated,
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        OutlinedButton(
          onClick = onCancel,
          enabled = canCancel,
          border = BorderStroke(1.dp, if (canCancel) CrimsonDanger else TacticalSlateBorder),
          modifier = Modifier.testTag("loading_cancel_button"),
        ) {
          Text(
            text = if (canCancel) "매칭 취소 / 뒤로" else "세션 동기화 잠금...",
            color = if (canCancel) CrimsonDanger else SlateTextMuted,
          )
        }
      }
    }
  }
}
