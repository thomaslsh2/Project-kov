package com.example.presentation

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.data.HubCatalog
import com.example.domain.ClaimItem
import com.example.domain.EquipmentItem
import com.example.domain.MarketListing
import com.example.ui.theme.AmberCta
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalSlateBg
import com.example.ui.theme.TacticalSlateBorder
import com.example.ui.theme.TacticalSlateElevated
import com.example.ui.theme.TacticalSlatePanel

/**
 * UI-12A: Trading Post (교역소) — NPC Traders / Ruble-Only Market / Claims Inbox
 */
@Composable
fun TradingPostScreen(
  state: GrayboxUiState,
  onSearchQueryChange: (String) -> Unit,
  onToggleExcludeBarter: () -> Unit,
  onBuyListing: (MarketListing) -> Unit,
  onSellItem: (EquipmentItem) -> Unit,
  onClaimItem: (ClaimItem) -> Unit,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onClickRubles: () -> Unit,
) {
  var activeTab by remember { mutableIntStateOf(1) } // 0: NPC 상인, 1: 유저 마켓, 2: 수령함
  val tabs = listOf("NPC 상인", "유저 마켓 (거래소)", "보험/정산 수령함 (${state.claimsInbox.size})")

  val filteredListings =
    state.marketListings
      .filter { listing ->
        (!state.marketExcludeBarter || !listing.isBarterOnly) &&
          (state.marketSearchQuery.isBlank() ||
            listing.item.name.contains(state.marketSearchQuery, ignoreCase = true) ||
            listing.item.shortTag.contains(state.marketSearchQuery, ignoreCase = true) ||
            (listing.item.modSlot?.label?.contains(state.marketSearchQuery, ignoreCase = true) == true))
      }
      .sortedBy { it.priceRubles } // Default Sort: Lowest Price-per-Unit (₽)

  Column(modifier = Modifier.fillMaxSize().background(TacticalSlateBg)) {
    PersistentQuickNavHeader(
      title = "교역소 — 상인 / 유저 마켓 / 보험 수령 (UI-12A)",
      subtitle = state.statusToast ?: "기본 정렬: 최저 루블(₽) 단가순 · 물물교환 오퍼 제외 ON",
      stamina = state.stamina,
      maxStamina = state.maxStamina,
      rubles = state.rubles,
      darkTheme = true,
      onBack = onBack,
      onOpenQuickNav = onOpenQuickNav,
      onClickRubles = onClickRubles,
    )

    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      tabs.forEachIndexed { idx, label ->
        val sel = activeTab == idx
        Surface(
          color = if (sel) AmberCta else TacticalSlatePanel,
          border = BorderStroke(1.dp, if (sel) AmberCta else TacticalSlateBorder),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { activeTab = idx },
        ) {
          Text(label, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
        }
      }
    }

    Box(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 4.dp)) {
      when (activeTab) {
        0 -> {
          Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LazyColumn(modifier = Modifier.weight(0.45f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              items(HubCatalog.traders, key = { it.id }) { trader ->
                Surface(color = TacticalSlatePanel, border = BorderStroke(1.dp, TacticalSlateBorder), shape = RoundedCornerShape(10.dp)) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(trader.nameKo, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                      Text("신뢰도 Lv.${trader.loyaltyLevel}", style = MaterialTheme.typography.labelSmall, color = AmberCta, fontWeight = FontWeight.Bold)
                    }
                    Text(trader.role, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                  }
                }
              }
            }

            Surface(color = TacticalSlatePanel, border = BorderStroke(1.dp, TacticalSlateBorder), shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(0.55f).fillMaxHeight()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("보유 창고 아이템 상인 매각 (${state.stashItems.size})", style = MaterialTheme.typography.labelMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(state.stashItems) { item ->
                    Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp)) {
                      Row(modifier = Modifier.fillMaxWidth().padding(9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(item.name, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                          Text("${item.gridW}x${item.gridH} · ${item.shortTag}", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                        }
                        Button(
                          onClick = { onSellItem(item) },
                          colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                          Icon(Icons.Filled.Sell, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("매각 +₽ ${item.barterValue}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
        1 -> {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = state.marketSearchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("파츠·방어구·코드 검색 (예: AP, HOLO, Class-4)") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("market_search_input"),
              )
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(onClick = onToggleExcludeBarter)) {
                Checkbox(checked = state.marketExcludeBarter, onCheckedChange = { onToggleExcludeBarter() })
                Text("물물교환 제외 (루블 전용)", style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary)
              }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
              items(filteredListings, key = { it.id }) { listing ->
                Surface(color = TacticalSlatePanel, border = BorderStroke(1.dp, TacticalSlateBorder), shape = RoundedCornerShape(9.dp)) {
                  Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("${listing.item.name} (${listing.item.shortTag})", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                      Text("판매자: ${listing.sellerName} · ${listing.item.gridW}x${listing.item.gridH} · ARM+${listing.item.armorBonus} AP+${listing.item.apBonus}", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
                    }
                    Button(
                      onClick = { onBuyListing(listing) },
                      colors = ButtonDefaults.buttonColors(containerColor = if (listing.isBarterOnly) TacticalCyan else TacticalGreen),
                      modifier = Modifier.testTag("buy_listing_${listing.id}"),
                    ) {
                      Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(
                        text = if (listing.isBarterOnly) "부품 물물교환" else "구매 ₽ ${listing.priceRubles}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }
              }
            }
          }
        }
        else -> {
          if (state.claimsInbox.isEmpty()) {
            Surface(color = TacticalSlatePanel, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
              Text("현재 수령 대기 중인 보험 장비나 마켓 정산금이 없습니다.", style = MaterialTheme.typography.bodyMedium, color = SlateTextMuted, modifier = Modifier.padding(16.dp))
            }
          } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              items(state.claimsInbox, key = { it.id }) { claim ->
                Surface(color = TacticalSlatePanel, border = BorderStroke(1.dp, TacticalGreen), shape = RoundedCornerShape(10.dp)) {
                  Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                      Text(claim.sourceLabel, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                      val desc = claim.item?.name ?: "판매 대금 +₽ ${claim.rublesAmount}"
                      Text(desc, style = MaterialTheme.typography.labelMedium, color = TacticalGreen)
                    }
                    Button(onClick = { onClaimItem(claim) }, colors = ButtonDefaults.buttonColors(containerColor = AmberCta)) {
                      Text("수령", color = Color.White, fontWeight = FontWeight.Bold)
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
 * UI-12B: Requisition (발주실)
 */
@Composable
fun RequisitionScreen(
  state: GrayboxUiState,
  onPull: (String, Int) -> Unit,
  onToggleSkipAnim: () -> Unit,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onClickRubles: () -> Unit,
) {
  var selectedBannerIdx by remember { mutableIntStateOf(0) }
  var showRatesDialog by remember { mutableStateOf(false) }
  val banner = HubCatalog.requisitionBanners[selectedBannerIdx]

  Column(modifier = Modifier.fillMaxSize().background(TacticalSlateBg)) {
    PersistentQuickNavHeader(
      title = "발주실 — 전술 보급 및 인형 발주 (UI-12B)",
      subtitle = "천장 카운터: ${state.requisitionPityCount}/80 · 투명 확률 공시",
      stamina = state.stamina,
      maxStamina = state.maxStamina,
      rubles = state.rubles,
      darkTheme = true,
      onBack = onBack,
      onOpenQuickNav = onOpenQuickNav,
      onClickRubles = onClickRubles,
    )

    Row(modifier = Modifier.weight(1f).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      // Banner Switcher
      Column(modifier = Modifier.width(240.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HubCatalog.requisitionBanners.forEachIndexed { idx, b ->
          val sel = idx == selectedBannerIdx
          Surface(
            color = if (sel) TacticalSlateElevated else TacticalSlatePanel,
            border = BorderStroke(1.5.dp, if (sel) AmberCta else TacticalSlateBorder),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clip(RoundedCornerShape(10.dp)).clickable { selectedBannerIdx = idx },
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Text(b.titleKo, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
              Text(b.subtitle, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
            }
          }
        }
      }

      // Main Banner Card
      Surface(color = TacticalSlatePanel, border = BorderStroke(1.dp, TacticalSlateBorder), shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).fillMaxHeight()) {
        Column(modifier = Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(banner.titleKo, style = MaterialTheme.typography.headlineSmall, color = AmberCta, fontWeight = FontWeight.Bold)
              OutlinedButton(onClick = { showRatesDialog = !showRatesDialog }) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("확률 정보", color = TacticalCyan)
              }
            }
            Text(banner.subtitle, style = MaterialTheme.typography.bodyMedium, color = SlateTextPrimary)
            Text("천장(Pity) 진행도: ${state.requisitionPityCount} / 80", style = MaterialTheme.typography.labelMedium, color = TacticalCyan)
            LinearProgressIndicator(
              progress = { state.requisitionPityCount / 80f },
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
              color = AmberCta,
              trackColor = TacticalSlateElevated,
            )

            if (showRatesDialog) {
              Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp)) {
                Text(banner.rateSummary, style = MaterialTheme.typography.labelMedium, color = TacticalGreen, modifier = Modifier.padding(10.dp))
              }
            }

            if (state.lastRequisitionDropText != null) {
              Surface(color = TacticalGreen.copy(alpha = 0.2f), border = BorderStroke(1.dp, TacticalGreen), shape = RoundedCornerShape(8.dp)) {
                Text(state.lastRequisitionDropText, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, modifier = Modifier.padding(10.dp))
              }
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(onClick = onToggleSkipAnim)) {
              Checkbox(checked = state.requisitionSkipAnimation, onCheckedChange = { onToggleSkipAnim() })
              Text("연출 스킵", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(onClick = { onPull(banner.id, 1) }, modifier = Modifier.testTag("req_pull_1")) {
                Text("1회 발주 (₽ ${banner.costRubles})", color = SlateTextPrimary)
              }
              Button(
                onClick = { onPull(banner.id, 10) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
                modifier = Modifier.testTag("req_pull_10"),
              ) {
                Text("10회 발주 (₽ ${banner.costRubles * 10})", color = Color.White, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}

/**
 * UI-12C: Base / Hideout (거점) — Mandatory 2D Management Dashboard + 3D Shooting Range CTA
 */
@Composable
fun BaseHideoutScreen(
  state: GrayboxUiState,
  onTogglePower: (String) -> Unit,
  onClaimOutput: (String) -> Unit,
  onEnterShootingRange: () -> Unit,
  onEnterHexLab: () -> Unit,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onClickRubles: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize().background(TacticalSlateBg)) {
    PersistentQuickNavHeader(
      title = "거점 (Base / Hideout) — 2D 시설 관리 & 3D 사격 훈련장 (UI-12C)",
      subtitle = state.statusToast ?: "1~2클릭으로 제작·전력·자원 수령 · 즉시 3D 사격장 진입",
      stamina = state.stamina,
      maxStamina = state.maxStamina,
      rubles = state.rubles,
      darkTheme = true,
      onBack = onBack,
      onOpenQuickNav = onOpenQuickNav,
      onClickRubles = onClickRubles,
      extraRightContent = {
        Button(
          onClick = onEnterShootingRange,
          colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
          modifier = Modifier.testTag("enter_shooting_range_button"),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("3D 사격장 진입", color = Color.White, fontWeight = FontWeight.Bold)
        }
      },
    )

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.hideoutFacilities, key = { it.id }) { fac ->
          Card(
            colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
            border = BorderStroke(1.dp, if (fac.readyToClaim) TacticalGreen else TacticalSlateBorder),
            shape = RoundedCornerShape(12.dp),
          ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(fac.nameKo, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                  Text("Lv.${fac.level}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan, fontWeight = FontWeight.Bold)
                }
                Text(fac.craftTitle, style = MaterialTheme.typography.labelMedium, color = if (fac.readyToClaim) TacticalGreen else SlateTextMuted)
                LinearProgressIndicator(
                  progress = { fac.progress },
                  modifier = Modifier.fillMaxWidth(0.75f).height(5.dp).clip(RoundedCornerShape(2.dp)),
                  color = if (fac.readyToClaim) TacticalGreen else TacticalCyan,
                  trackColor = TacticalSlateElevated,
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Bolt, contentDescription = null, tint = if (fac.isPowered) AmberCta else SlateTextMuted, modifier = Modifier.size(16.dp))
                  Switch(checked = fac.isPowered, onCheckedChange = { onTogglePower(fac.id) })
                }
                if (fac.readyToClaim) {
                  Button(
                    onClick = { onClaimOutput(fac.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalGreen),
                  ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("수령", color = Color.White, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("그레이박스 개발자 도구: 지형 고도차 및 엄폐 테스트를 위해 모의 헥스 브러시로 바로 이동할 수 있습니다.", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
        OutlinedButton(onClick = onEnterHexLab, border = BorderStroke(1.dp, TacticalCyan)) {
          Text("그레이박스 헥스 랩 열기", color = TacticalCyan)
        }
      }
    }
  }
}
