package com.example.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppScreen
import com.example.domain.LobbyBackdrop
import com.example.domain.ShowcasePoseOption
import com.example.domain.SortieMode
import com.example.domain.UnitRuntimeState
import com.example.ui.theme.AmberCta
import com.example.ui.theme.SkyMistBg
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.TacticalSlateBg
import com.example.ui.theme.TacticalSlateBorder
import com.example.ui.theme.TacticalSlateElevated
import com.example.ui.theme.TacticalSlatePanel
import kotlin.math.cos
import kotlin.math.sin

/**
 * UI-01: Main Lobby (Aegis Hub)
 * Matches GFL2 Exilium spatial composition & user wireframe:
 * - Center 65%+ unobstructed interactive 3D SD Character Pose with drag-rotation & voice bubble
 * - Right vertical stack: 출격준비 (1.5x + Amber accent bar), 정비실, 교역소, 발주실, 거점
 * - Bottom-left status cluster: Settings, Lobby Backdrop/Pose, Commander Lv, Stamina, Rubles (₽)
 */
@Composable
fun MainLobbyScreen(
  state: GrayboxUiState,
  onNavigate: (AppScreen) -> Unit,
  onSelectSortieMode: (SortieMode) -> Unit,
  onOpenSettings: () -> Unit,
  onToggleLobbyCustomize: () -> Unit,
  onOpenProfile: () -> Unit,
  onOpenLedger: () -> Unit,
  onInspectUnit: (String) -> Unit,
  onSetLobbyUnit: (String) -> Unit,
  onSetLobbyPose: (ShowcasePoseOption) -> Unit,
  onSetLobbyBackdrop: (LobbyBackdrop) -> Unit,
) {
  val lobbyUnit =
    state.world.units.firstOrNull { !it.isEnemy && it.id == state.lobbyUnitId }
      ?: state.world.units.first { !it.isEnemy }

  var yawOffset by remember(lobbyUnit.id) { mutableFloatStateOf(-1.25f) }
  var animSec by remember { mutableFloatStateOf(0f) }
  var voiceLine by remember(lobbyUnit.id) { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    val startNanos = withFrameNanos { it }
    while (true) {
      withFrameNanos { now ->
        animSec = (now - startNanos) / 1_000_000_000f
      }
    }
  }

  val bgBrush =
    when (state.lobbyBackdrop) {
      LobbyBackdrop.BLUE_SECTOR ->
        Brush.verticalGradient(listOf(Color(0xFF0E1D2F), Color(0xFF15293E), Color(0xFF0D131A)))
      LobbyBackdrop.DAWN_DIORAMA ->
        Brush.verticalGradient(listOf(SkyMistBg, Color(0xFFD5E6F3), Color(0xFFB5CEE3)))
      LobbyBackdrop.HANGAR_BAY ->
        Brush.verticalGradient(listOf(Color(0xFF1A2029), Color(0xFF27303C), Color(0xFF12161C)))
    }
  val isLightBg = state.lobbyBackdrop == LobbyBackdrop.DAWN_DIORAMA
  val baseReadyCount = state.hideoutFacilities.count { it.readyToClaim }
  val claimsCount = state.claimsInbox.size

  Box(modifier = Modifier.fillMaxSize().background(bgBrush)) {
    // 1. Center 65%+ Interactive 3D SD Character Viewport
    Canvas(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(lobbyUnit.id) {
            detectHorizontalDragGestures { change, dragAmount ->
              change.consume()
              yawOffset = (yawOffset + dragAmount * 0.011f).coerceIn(-2.7f, 0.3f)
            }
          }
          .pointerInput(lobbyUnit.id) {
            detectTapGestures {
              voiceLine =
                when (lobbyUnit.id) {
                  "doll_smg" -> "\"404 소대 UMP45. 작전 지시만 내려줘, 지휘관.\""
                  "doll_sg" -> "\"S-404 바스티온. 전면 방탄판 점검 완료.\""
                  "doll_ar" -> "\"A-115 소라, 언제든 돌입 준비 됐어!\""
                  "doll_rf" -> "\"R-702 베스퍼. 고지대 사선 확보 중.\""
                  "doll_mg" -> "\"M-880 에이지스-L, 제압 사격 대기.\""
                  else -> "\"H-204 루멘, 전술 드론 링크 정상!\""
                }
            }
          }
          .testTag("lobby_3d_character_viewport"),
    ) {
      val scale = minOf(size.width, size.height) * 0.96f
      val center = Offset(size.width * 0.45f, size.height * 0.78f)
      val cosY = cos(yawOffset)
      val sinY = sin(yawOffset)

      fun project(v: Vec3): Offset {
        val rx = v.x * cosY + v.z * sinY
        val rz = -v.x * sinY + v.z * cosY
        val persp = 1.0f + rz * 0.04f
        return Offset(
          center.x + rx * scale * persp,
          center.y + (rz * 0.34f - v.y * 0.95f) * scale * persp,
        )
      }

      fun depthOf(v: Vec3): Float {
        val rz = -v.x * sinY + v.z * cosY
        return rz + v.y * 0.35f
      }

      drawOval(
        color = Color.Black.copy(alpha = if (isLightBg) 0.16f else 0.35f),
        topLeft = Offset(center.x - scale * 0.36f, center.y - scale * 0.10f),
        size = Size(scale * 0.72f, scale * 0.22f),
      )

      val poseUnit =
        lobbyUnit.copy(
          worldX = 0f,
          worldZ = 0f,
          facingAngleRad = 0f,
          aimAngleRad = 0f,
          isMoving = state.lobbyPose == ShowcasePoseOption.RUN,
          isCrouchedInCover = state.lobbyPose == ShowcasePoseOption.CROUCH,
          loadout = if (state.showEquippedGearInShowcase) lobbyUnit.loadout else lobbyUnit.loadout.copy(gear = emptyMap()),
        )

      SdCharacter3DRenderer.drawUnit3D(
        scope = this,
        unit = poseUnit,
        baseWorldX = 0f,
        baseWorldY = 0f,
        baseWorldZ = 0f,
        animTimeSec = animSec,
        project = ::project,
        depthOf = ::depthOf,
        scalePx = scale * 0.78f,
        showOverlayLayer = true,
      )
    }

    // Top-Left Micro Telemetry & Left Tactical Banner Feed
    Column(
      modifier = Modifier.align(Alignment.TopStart).padding(16.dp).width(210.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column {
        Text(
          text = "PROJECT AEGIS-80",
          style = MaterialTheme.typography.titleMedium,
          color = if (isLightBg) TacticalInk else SlateTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${state.lobbyBackdrop.envCode} · ${lobbyUnit.codename}",
          style = MaterialTheme.typography.labelSmall,
          color = if (isLightBg) TacticalInk.copy(alpha = 0.7f) else TacticalCyan,
        )
      }

      LobbyEventBannerCard(
        title = "엘모-404 탈출 작전",
        tag = "EXTRACTION",
        accent = AmberCta,
        onClick = { onSelectSortieMode(SortieMode.EXTRACTION_RAID) },
      )
      LobbyEventBannerCard(
        title = "반복 릴레이 보급전",
        tag = "SUPPLY",
        accent = TacticalCyan,
        onClick = { onSelectSortieMode(SortieMode.SUPPLY_OPS) },
      )
      LobbyEventBannerCard(
        title = "그레이박스 헥스 랩",
        tag = "SIMULATION",
        accent = TacticalGreen,
        onClick = { onSelectSortieMode(SortieMode.SIMULATION_LAB) },
      )
    }

    // Voice / Interaction Bubble when character is tapped
    AnimatedVisibility(
      visible = voiceLine != null,
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 20.dp),
    ) {
      Surface(
        color = TacticalSlatePanel.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(12.dp),
      ) {
        Text(
          text = voiceLine.orEmpty(),
          style = MaterialTheme.typography.labelMedium,
          color = SlateTextPrimary,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
      }
    }

    // 2. Right Vertical Menu Stack (Wireframe & GFL2 Reference Priority)
    Column(
      modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp).width(216.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      horizontalAlignment = Alignment.End,
    ) {
      // Primary CTA: 출격준비 (1.5x typographic scale + Amber-Orange accent bar)
      Surface(
        color = TacticalSlatePanel.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AmberCta.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onNavigate(AppScreen.MODE_SELECT) }
            .testTag("lobby_sortie_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "출격준비",
              fontSize = 23.sp,
              fontWeight = FontWeight.Bold,
              color = SlateTextPrimary,
            )
            Text(
              text = "//.AEGIS-404 SORTIE",
              style = MaterialTheme.typography.labelSmall,
              color = AmberCta,
            )
          }
          Box(modifier = Modifier.width(6.dp).height(34.dp).background(AmberCta, RoundedCornerShape(3.dp)))
        }
      }

      LobbyNavButton(
        title = "정비실",
        subCode = "//.REFITTING & STASH",
        icon = Icons.Filled.Build,
        badgeCount = 0,
        tag = "lobby_refitting_button",
        onClick = { onNavigate(AppScreen.ARMORY_REFITTING) },
      )
      LobbyNavButton(
        title = "교역소",
        subCode = "//.TRADING POST",
        icon = Icons.Filled.Storefront,
        badgeCount = claimsCount,
        tag = "lobby_trading_button",
        onClick = { onNavigate(AppScreen.TRADING_POST) },
      )
      LobbyNavButton(
        title = "발주실",
        subCode = "//.REQUISITION",
        icon = Icons.Filled.LocalShipping,
        badgeCount = 1,
        tag = "lobby_requisition_button",
        onClick = { onNavigate(AppScreen.REQUISITION) },
      )
      LobbyNavButton(
        title = "거점",
        subCode = "//.BASE & RANGE",
        icon = Icons.Filled.Home,
        badgeCount = baseReadyCount,
        tag = "lobby_base_button",
        onClick = { onNavigate(AppScreen.BASE_HIDEOUT) },
      )
    }

    // 3. Bottom-Left Status & Utility Cluster (Wireframe Bottom-Left)
    Surface(
      color = TacticalSlatePanel.copy(alpha = 0.88f),
      border = BorderStroke(1.dp, TacticalSlateBorder),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
    ) {
      Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("lobby_settings_button")) {
            Icon(Icons.Filled.Settings, contentDescription = "설정", tint = SlateTextPrimary, modifier = Modifier.size(20.dp))
          }
          IconButton(onClick = onToggleLobbyCustomize, modifier = Modifier.testTag("lobby_backdrop_button")) {
            Icon(Icons.Filled.Palette, contentDescription = "로비 배경/포즈 설정", tint = TacticalCyan, modifier = Modifier.size(20.dp))
          }
          IconButton(onClick = { onInspectUnit(lobbyUnit.id) }, modifier = Modifier.testTag("lobby_inspect_3d_button")) {
            Icon(Icons.Filled.Visibility, contentDescription = "3D 인형 감상", tint = AmberCta, modifier = Modifier.size(20.dp))
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
          // Commander Level + XP
          Column(
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onOpenProfile)
                .padding(horizontal = 4.dp, vertical = 2.dp),
          ) {
            Text(
              "지휘 레벨 ${state.commanderLevel}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = SlateTextPrimary,
            )
            LinearProgressIndicator(
              progress = { state.commanderXpProgress },
              modifier = Modifier.width(86.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
              color = TacticalCyan,
              trackColor = TacticalSlateElevated,
            )
          }

          // Stamina
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Filled.Bolt, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(15.dp))
            Text(
              "${state.stamina}/${state.maxStamina}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = SlateTextPrimary,
            )
          }

          // Rubles (₽)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onOpenLedger)
                .padding(horizontal = 6.dp, vertical = 4.dp),
          ) {
            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = AmberCta, modifier = Modifier.size(15.dp))
            Text(
              "₽ %,d".format(state.rubles),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = AmberCta,
            )
          }
        }
      }
    }

    // Bottom Center Compact Utility Bar
    Row(
      modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BottomShortcutPill("무기 개조", Icons.Filled.Build) { onNavigate(AppScreen.WEAPON_MODDING) }
      BottomShortcutPill("그레이박스 랩", Icons.Filled.GridOn) { onSelectSortieMode(SortieMode.SIMULATION_LAB) }
      BottomShortcutPill("즉시 전장", Icons.Filled.PlayArrow) { onNavigate(AppScreen.COMBAT_ARENA) }
    }

    // Lobby Backdrop / Character / Pose Drawer (FR-01.3)
    if (state.showLobbyCustomizeDrawer) {
      LobbyCustomizeDrawer(
        units = state.world.units.filter { !it.isEnemy },
        currentUnitId = state.lobbyUnitId,
        currentPose = state.lobbyPose,
        currentBackdrop = state.lobbyBackdrop,
        onSelectUnit = onSetLobbyUnit,
        onSelectPose = onSetLobbyPose,
        onSelectBackdrop = onSetLobbyBackdrop,
        onClose = onToggleLobbyCustomize,
      )
    }
  }
}

@Composable
private fun LobbyEventBannerCard(
  title: String,
  tag: String,
  accent: Color,
  onClick: () -> Unit,
) {
  Surface(
    color = TacticalSlatePanel.copy(alpha = 0.84f),
    border = BorderStroke(1.dp, TacticalSlateBorder),
    shape = RoundedCornerShape(8.dp),
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(modifier = Modifier.width(3.dp).height(24.dp).background(accent, RoundedCornerShape(2.dp)))
      Column {
        Text(tag, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
        Text(title, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun LobbyNavButton(
  title: String,
  subCode: String,
  icon: ImageVector,
  badgeCount: Int,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = TacticalSlatePanel.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, TacticalSlateBorder),
    shape = RoundedCornerShape(10.dp),
    modifier =
      Modifier.fillMaxWidth(0.88f)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(18.dp))
        Column {
          Text(title, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
          Text(subCode, style = MaterialTheme.typography.labelSmall, color = SlateTextMuted)
        }
      }
      if (badgeCount > 0) {
        Surface(color = AmberCta, shape = CircleShape) {
          Text(
            text = "$badgeCount",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun BottomShortcutPill(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
) {
  Surface(
    color = TacticalSlatePanel.copy(alpha = 0.88f),
    border = BorderStroke(1.dp, TacticalSlateBorder),
    shape = RoundedCornerShape(10.dp),
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(icon, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(15.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun LobbyCustomizeDrawer(
  units: List<UnitRuntimeState>,
  currentUnitId: String,
  currentPose: ShowcasePoseOption,
  currentBackdrop: LobbyBackdrop,
  onSelectUnit: (String) -> Unit,
  onSelectPose: (ShowcasePoseOption) -> Unit,
  onSelectBackdrop: (LobbyBackdrop) -> Unit,
  onClose: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(onClick = onClose),
    contentAlignment = Alignment.CenterEnd,
  ) {
    Surface(
      color = TacticalSlatePanel,
      border = BorderStroke(1.dp, TacticalSlateBorder),
      shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp),
      modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(0.45f).fillMaxHeight().clickable(enabled = false) {},
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("로비 부관 및 배경 설정", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
          IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, contentDescription = "닫기", tint = SlateTextMuted)
          }
        }

        Text("대표 전술인형", style = MaterialTheme.typography.labelMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
        units.chunked(2).forEach { pair ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pair.forEach { u ->
              val sel = u.id == currentUnitId
              Surface(
                color = if (sel) AmberCta.copy(alpha = 0.2f) else TacticalSlateElevated,
                border = BorderStroke(1.dp, if (sel) AmberCta else TacticalSlateBorder),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectUnit(u.id) },
              ) {
                Text(
                  text = u.codename,
                  style = MaterialTheme.typography.labelSmall,
                  color = SlateTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                )
              }
            }
          }
        }

        Text("로비 포즈 (UI-10 동기화)", style = MaterialTheme.typography.labelMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ShowcasePoseOption.entries.forEach { pose ->
            val sel = pose == currentPose
            Surface(
              color = if (sel) AmberCta else TacticalSlateElevated,
              shape = RoundedCornerShape(8.dp),
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectPose(pose) },
            ) {
              Text(pose.labelKo, style = MaterialTheme.typography.labelSmall, color = SlateTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
            }
          }
        }

        Text("배경 환경", style = MaterialTheme.typography.labelMedium, color = TacticalCyan, fontWeight = FontWeight.Bold)
        LobbyBackdrop.entries.forEach { bg ->
          val sel = bg == currentBackdrop
          Surface(
            color = if (sel) TacticalCyan.copy(alpha = 0.2f) else TacticalSlateElevated,
            border = BorderStroke(1.dp, if (sel) TacticalCyan else TacticalSlateBorder),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clip(RoundedCornerShape(8.dp)).clickable { onSelectBackdrop(bg) },
          ) {
            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(bg.labelKo, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary)
              Text(bg.envCode, style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
            }
          }
        }
      }
    }
  }
}
