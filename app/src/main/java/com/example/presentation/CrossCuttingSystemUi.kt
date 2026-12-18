package com.example.presentation

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppScreen
import com.example.ui.theme.AmberCta
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalSlateBorder
import com.example.ui.theme.TacticalSlateElevated
import com.example.ui.theme.TacticalSlatePanel

/**
 * Standardized Persistent Quick-Navigation Header (UI-02 ~ UI-12):
 * - Top-Left Cluster: Back button + Quick-Nav Drawer button + Screen Title
 * - Top-Right Resource Bar: Stamina + Rubles (₽)
 */
@Composable
fun PersistentQuickNavHeader(
  title: String,
  subtitle: String,
  stamina: Int,
  maxStamina: Int,
  rubles: Int,
  darkTheme: Boolean = true,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onClickRubles: () -> Unit = {},
  extraRightContent: @Composable () -> Unit = {},
) {
  val bg = if (darkTheme) TacticalSlatePanel.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.94f)
  val border = if (darkTheme) TacticalSlateBorder else Color(0xFFD8E3EE)
  val primaryText = if (darkTheme) SlateTextPrimary else Color(0xFF23273A)
  val mutedText = if (darkTheme) SlateTextMuted else Color(0xFF5D667D)

  Surface(
    color = bg,
    border = BorderStroke(1.dp, border),
    shadowElevation = 4.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("header_back_button")) {
        Icon(
          Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "뒤로가기",
          tint = primaryText,
          modifier = Modifier.size(20.dp),
        )
      }
      IconButton(onClick = onOpenQuickNav, modifier = Modifier.testTag("header_quick_nav_button")) {
        Icon(
          Icons.Filled.Layers,
          contentDescription = "빠른 이동 드로어",
          tint = TacticalCyan,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = primaryText,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = mutedText,
          maxLines = 1,
        )
      }

      extraRightContent()

      Surface(
        color = if (darkTheme) TacticalSlateElevated else Color(0xFFF1F5F9),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, border),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(Icons.Filled.Bolt, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(14.dp))
          Text(
            "$stamina/$maxStamina",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = primaryText,
          )
        }
      }

      Surface(
        color = if (darkTheme) TacticalSlateElevated else Color(0xFFF1F5F9),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, border),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClickRubles),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = AmberCta, modifier = Modifier.size(14.dp))
          Text(
            "₽ %,d".format(rubles),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = AmberCta,
          )
        }
      }
    }
  }
}

@Composable
fun GlobalQuickNavDrawerOverlay(
  currentScreen: AppScreen,
  onNavigate: (AppScreen) -> Unit,
  onOpenSettings: () -> Unit,
  onClose: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onClose),
  ) {
    Surface(
      color = TacticalSlatePanel,
      border = BorderStroke(1.dp, TacticalSlateBorder),
      modifier = Modifier.width(290.dp).fillMaxHeight().clickable(enabled = false) {},
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("AEGIS-80 QUICK NAV", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
            Text("//.SECTOR-404 COMMAND LINK", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
          }
          IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "닫기", tint = SlateTextMuted)
          }
        }
        HorizontalDivider(color = TacticalSlateBorder)

        QuickNavItem("메인 로비 (Hub)", Icons.Filled.Home, currentScreen == AppScreen.MAIN_LOBBY) {
          onNavigate(AppScreen.MAIN_LOBBY)
        }
        QuickNavItem("출격준비 (Sortie)", Icons.Filled.PlayArrow, currentScreen == AppScreen.MODE_SELECT || currentScreen == AppScreen.STAGE_BRIEFING) {
          onNavigate(AppScreen.MODE_SELECT)
        }
        QuickNavItem("정비실 & 창고 (Refitting)", Icons.Filled.Build, currentScreen == AppScreen.ARMORY_REFITTING) {
          onNavigate(AppScreen.ARMORY_REFITTING)
        }
        QuickNavItem("무기 / 파츠 개조 (Modding)", Icons.Filled.Warehouse, currentScreen == AppScreen.WEAPON_MODDING) {
          onNavigate(AppScreen.WEAPON_MODDING)
        }
        QuickNavItem("교역소 (Trading Post)", Icons.Filled.Storefront, currentScreen == AppScreen.TRADING_POST) {
          onNavigate(AppScreen.TRADING_POST)
        }
        QuickNavItem("발주실 (Requisition)", Icons.Filled.LocalShipping, currentScreen == AppScreen.REQUISITION) {
          onNavigate(AppScreen.REQUISITION)
        }
        QuickNavItem("거점 / 3D 사격장 (Base)", Icons.Filled.Layers, currentScreen == AppScreen.BASE_HIDEOUT) {
          onNavigate(AppScreen.BASE_HIDEOUT)
        }

        Spacer(Modifier.weight(1f))
        HorizontalDivider(color = TacticalSlateBorder)
        QuickNavItem("시스템 설정 (Settings)", Icons.Filled.Settings, false) {
          onClose()
          onOpenSettings()
        }
      }
    }
  }
}

@Composable
private fun QuickNavItem(
  label: String,
  icon: ImageVector,
  active: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    color = if (active) AmberCta.copy(alpha = 0.18f) else TacticalSlateElevated,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, if (active) AmberCta else TacticalSlateBorder),
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(icon, contentDescription = null, tint = if (active) AmberCta else TacticalCyan, modifier = Modifier.size(18.dp))
      Text(label, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
fun SettingsModalDialog(
  numericTelemetryEnabled: Boolean,
  colorblindPreset: String,
  onToggleNumericTelemetry: (Boolean) -> Unit,
  onSelectColorblind: (String) -> Unit,
  onClose: () -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("게임/HUD", "그래픽", "사운드", "조작")

  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
      border = BorderStroke(1.dp, TacticalSlateBorder),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(0.84f),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("시스템 설정 (UI-13)", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
          IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "닫기", tint = SlateTextMuted)
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          tabs.forEachIndexed { idx, label ->
            Surface(
              color = if (selectedTab == idx) AmberCta else TacticalSlateElevated,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { selectedTab = idx },
            ) {
              Text(label, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
            }
          }
        }

        when (selectedTab) {
          0 -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("수치형 HP / 엄폐 / AP 텔레메트리", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                Text("전투 중 유닛 머리 위 및 카드에 정확한 장갑/관통 수치를 표기합니다.", style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
              }
              Switch(checked = numericTelemetryEnabled, onCheckedChange = onToggleNumericTelemetry)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("색각 이상 프리셋 (Colorblind Mode)", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Standard", "Deuteranopia", "Tritanopia").forEach { preset ->
                  val sel = preset == colorblindPreset
                  Surface(
                    color = if (sel) TacticalGreen.copy(alpha = 0.25f) else TacticalSlateElevated,
                    border = BorderStroke(1.dp, if (sel) TacticalGreen else TacticalSlateBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectColorblind(preset) },
                  ) {
                    Text(preset, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
                  }
                }
              }
            }
          }
          1 -> Text("3D 아이소메트릭 헥스 렌더링: 60 FPS 소프트웨어 파이프라인 · 128×128 픽셀 아틀라스 필터링 OFF(선명화)", style = MaterialTheme.typography.bodyMedium, color = SlateTextMuted)
          2 -> Text("전술 효과음 85% · 인형 보이스 100% · BGM 70%", style = MaterialTheme.typography.bodyMedium, color = SlateTextMuted)
          else -> Text("모바일 터치: 헥스 탭 이동 / 인형 더블탭 3D 감상 / 핀치 줌 / 90° 카메라 회전", style = MaterialTheme.typography.bodyMedium, color = SlateTextMuted)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = AmberCta)) {
            Text("확인", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun CommanderInfoDialog(
  title: String,
  lines: List<String>,
  onClose: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
      border = BorderStroke(1.dp, TacticalSlateBorder),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(0.8f),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
        lines.forEach {
          Text("• $it", style = MaterialTheme.typography.labelMedium, color = SlateTextMuted)
        }
        Spacer(Modifier.height(4.dp))
        Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = AmberCta), modifier = Modifier.align(Alignment.End)) {
          Text("닫기")
        }
      }
    }
  }
}
