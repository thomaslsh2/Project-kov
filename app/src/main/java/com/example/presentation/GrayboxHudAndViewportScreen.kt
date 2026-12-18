package com.example.presentation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.AppScreen
import com.example.domain.CoverType
import com.example.domain.EquipmentItem
import com.example.domain.LootContainerNode
import com.example.domain.UnitRuntimeState
import com.example.ui.theme.AmberCta
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MintTeal
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalGreen
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.TacticalMuted
import com.example.ui.theme.TacticalSlateBorder
import com.example.ui.theme.TacticalSlateElevated
import com.example.ui.theme.TacticalSlatePanel
import com.example.ui.theme.WarmMarigold

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

@Composable
fun GrayboxTestRoot(viewModel: GrayboxViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val view = LocalView.current
  val isImmersive = state.isFullscreenMaximized || state.inspectedUnitId != null

  LaunchedEffect(isImmersive) {
    val window = view.context.findActivity()?.window ?: return@LaunchedEffect
    val controller = WindowCompat.getInsetsController(window, view)
    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (isImmersive) {
      controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      controller.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  BackHandler(
    enabled =
      state.inspectedUnitId != null ||
        state.isFullscreenMaximized ||
        state.activeLootModalId != null ||
        state.showPauseOverlay ||
        state.showQuickNavDrawer ||
        state.showSettingsModal ||
        state.showLobbyCustomizeDrawer ||
        state.showInlineGearModal ||
        state.currentScreen != AppScreen.MAIN_LOBBY,
  ) {
    when {
      state.inspectedUnitId != null -> viewModel.closeCharacterShowcase()
      state.isFullscreenMaximized -> viewModel.setFullscreenMaximized(false)
      state.activeLootModalId != null -> viewModel.closeLootModal()
      else -> viewModel.navigateBack()
    }
  }

  Scaffold(
    contentWindowInsets = if (isImmersive) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      when (state.currentScreen) {
        AppScreen.MAIN_LOBBY -> {
          MainLobbyScreen(
            state = state,
            onNavigate = { viewModel.navigateTo(it) },
            onSelectSortieMode = viewModel::selectSortieMode,
            onOpenSettings = { viewModel.toggleSettingsModal(true) },
            onToggleLobbyCustomize = { viewModel.toggleLobbyCustomizeDrawer() },
            onOpenProfile = { viewModel.toggleCommanderProfileModal(true) },
            onOpenLedger = { viewModel.toggleCurrencyLedgerModal(true) },
            onInspectUnit = viewModel::openCharacterShowcase,
            onSetLobbyUnit = viewModel::setLobbyUnit,
            onSetLobbyPose = viewModel::setLobbyPose,
            onSetLobbyBackdrop = viewModel::setLobbyBackdrop,
          )
        }

        AppScreen.MODE_SELECT -> {
          SortieModeSelectionScreen(
            state = state,
            onSelectMode = viewModel::selectSortieMode,
            onBack = viewModel::navigateBack,
            onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
            onClickRubles = { viewModel.toggleCurrencyLedgerModal(true) },
          )
        }

        AppScreen.STAGE_BRIEFING -> {
          StageBriefingScreen(
            state = state,
            onSelectChapter = viewModel::selectChapter,
            onSelectStage = viewModel::selectStageNode,
            onToggleHard = viewModel::toggleHardMode,
            onSelectTimeOfDay = viewModel::setTimeOfDay,
            onToggleInsurance = viewModel::toggleInsurance,
            onConfirmLaunch = viewModel::startRaidLoading,
            onBack = viewModel::navigateBack,
            onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
            onClickRubles = { viewModel.toggleCurrencyLedgerModal(true) },
          )
        }

        AppScreen.LOADING_RAID -> {
          RaidLoadingScreen(
            state = state,
            onCancel = viewModel::cancelLoadingToBriefing,
          )
        }

        AppScreen.POST_OP_RESULTS -> {
          PostOpResultsScreen(
            state = state,
            onRepairAll = viewModel::repairAllEquipment,
            onQuickSellAll = viewModel::quickSellExtractedToTrader,
            onBankAndExitTo = viewModel::bankExtractedLootAndExitTo,
            onRedeploy = viewModel::bankExtractedLootToStash,
          )
        }

        AppScreen.ARMORY_REFITTING -> {
          GunsmithAndStashScreen(
            state = state,
            onSelectMode = viewModel::setMode,
            onSelectDoll = viewModel::selectGunsmithDoll,
            onEquipFromStash = viewModel::equipItemFromStash,
            onUnequipGear = viewModel::unequipGearSlot,
            onUnequipMod = viewModel::unequipWeaponMod,
            onInspectDoll = viewModel::openCharacterShowcase,
            onToggleMaximize = viewModel::toggleFullscreenMaximized,
            onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
            onBack = viewModel::navigateBack,
            onOpenWeaponModding = { viewModel.navigateTo(AppScreen.WEAPON_MODDING) },
            onAutoSortStash = viewModel::autoSortStash,
            onSetStashFilter = viewModel::setStashFilter,
            onSetStashSearch = viewModel::setStashSearch,
            onApplyPreset = viewModel::applyPresetOrBuyMissing,
            onLinkedSearchMarket = viewModel::jumpToMarketLinkedSearch,
            onClickRubles = { viewModel.toggleCurrencyLedgerModal(true) },
          )
        }

        AppScreen.WEAPON_MODDING -> {
          WeaponModdingScreen(
            state = state,
            onSelectDoll = viewModel::selectGunsmithDoll,
            onEquipMod = viewModel::equipItemFromStash,
            onUnequipMod = viewModel::unequipWeaponMod,
            onApplyPreset = viewModel::applyPresetOrBuyMissing,
            onSavePreset = viewModel::saveCurrentAsPreset,
            onLinkedSearchMarket = viewModel::jumpToMarketLinkedSearch,
            onBack = viewModel::navigateBack,
            onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
            onClickRubles = { viewModel.toggleCurrencyLedgerModal(true) },
          )
        }

        AppScreen.TRADING_POST -> {
          TradingPostScreen(
            state = state,
            onSearchQueryChange = viewModel::setMarketSearchQuery,
            onToggleExcludeBarter = viewModel::toggleMarketExcludeBarter,
            onBuyListing = viewModel::buyMarketListing,
            onSellItem = viewModel::sellStashItemToTrader,
            onClaimItem = viewModel::claimInboxItem,
            onBack = viewModel::navigateBack,
            onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
            onClickRubles = { viewModel.toggleCurrencyLedgerModal(true) },
          )
        }

        AppScreen.REQUISITION -> {
          RequisitionScreen(
            state = state,
            onPull = viewModel::pullRequisition,
            onToggleSkipAnim = viewModel::toggleRequisitionSkipAnim,
            onBack = viewModel::navigateBack,
            onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
            onClickRubles = { viewModel.toggleCurrencyLedgerModal(true) },
          )
        }

        AppScreen.BASE_HIDEOUT -> {
          if (state.isShootingRangeActive) {
            CombatArenaViewportLayer(state = state, viewModel = viewModel)
          } else {
            BaseHideoutScreen(
              state = state,
              onTogglePower = viewModel::toggleFacilityPower,
              onClaimOutput = viewModel::claimHideoutFacilityOutput,
              onEnterShootingRange = viewModel::enterShootingRangeFromBase,
              onEnterHexLab = { viewModel.selectSortieMode(com.example.domain.SortieMode.SIMULATION_LAB) },
              onBack = viewModel::navigateBack,
              onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
              onClickRubles = { viewModel.toggleCurrencyLedgerModal(true) },
            )
          }
        }

        AppScreen.COMBAT_ARENA -> {
          CombatArenaViewportLayer(state = state, viewModel = viewModel)
        }
      }

      // Cross-Cutting Overlays (UI-10, UI-13)
      if (state.showQuickNavDrawer) {
        GlobalQuickNavDrawerOverlay(
          currentScreen = state.currentScreen,
          onNavigate = { viewModel.navigateTo(it) },
          onOpenSettings = { viewModel.toggleSettingsModal(true) },
          onClose = { viewModel.toggleQuickNavDrawer(false) },
        )
      }

      if (state.showSettingsModal) {
        SettingsModalDialog(
          numericTelemetryEnabled = state.numericTelemetryEnabled,
          colorblindPreset = state.colorblindPreset,
          onToggleNumericTelemetry = viewModel::setNumericTelemetry,
          onSelectColorblind = viewModel::setColorblindPreset,
          onClose = { viewModel.toggleSettingsModal(false) },
        )
      }

      if (state.showCommanderProfileModal) {
        CommanderInfoDialog(
          title = "지휘관 프로필 (Lv.${state.commanderLevel})",
          lines =
            listOf(
              "소속: 404 전술지원제대 (Project Aegis-80)",
              "보유 전술인형: 6기 (Leva, Bastion, Sora, Vesper, Aegis-L, Lumen)",
              "누적 작전능력: ${state.activeSquadPower}",
            ),
          onClose = { viewModel.toggleCommanderProfileModal(false) },
        )
      }

      if (state.showCurrencyLedgerModal) {
        CommanderInfoDialog(
          title = "재화 원장 — 루블 (₽ %,d)".format(state.rubles),
          lines =
            listOf(
              "작전 배터리: ${state.stamina} / ${state.maxStamina}",
              "창고 보유 자산: ${state.stashItems.size}개 (예상 가치 ₽ ${state.stashItems.sumOf { it.barterValue }})",
              "교역소 수령 대기: ${state.claimsInbox.size}건",
            ),
          onClose = { viewModel.toggleCurrencyLedgerModal(false) },
        )
      }

      val inspectedUnit =
        state.inspectedUnitId?.let { id -> state.world.units.firstOrNull { it.id == id } }
      if (inspectedUnit != null) {
        CharacterShowcaseOverlay(
          unit = inspectedUnit,
          allInspectableUnits = state.world.units.filter { it.isAlive },
          onSelectUnit = viewModel::openCharacterShowcase,
          onClose = viewModel::closeCharacterShowcase,
          showEquippedGear = state.showEquippedGearInShowcase,
          onToggleShowEquippedGear = viewModel::toggleShowEquippedGearInShowcase,
          onSyncToLobby = { unitId, pose ->
            viewModel.setLobbyUnit(unitId)
            viewModel.setLobbyPose(pose)
            viewModel.closeCharacterShowcase()
            viewModel.navigateTo(AppScreen.MAIN_LOBBY, resetHistory = true)
          },
        )
      }
    }
  }
}

@Composable
private fun CombatArenaViewportLayer(
  state: GrayboxUiState,
  viewModel: GrayboxViewModel,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    IsometricGrayboxViewport(
      world = state.world,
      selectedUnitId = state.selectedUnitId,
      allUnitsSelected = state.allUnitsSelected,
      lastTappedHex = state.lastTappedHex,
      cameraYawSteps = state.cameraYawSteps,
      cameraZoom = state.cameraZoom,
      cameraPanX = state.cameraPanX,
      cameraPanZ = state.cameraPanZ,
      onTapHex = viewModel::onHexOrWorldTapped,
      onTapUnit = { unit -> viewModel.onUnitDirectTapped(unit.id) },
      onPanCamera = viewModel::panCamera,
      modifier = Modifier.fillMaxSize(),
    )

    val selectedDoll =
      state.world.units.firstOrNull { !it.isEnemy && it.id == state.selectedUnitId }
        ?: state.world.units.first { !it.isEnemy }

    if (state.isFullscreenMaximized) {
      Row(
        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = TacticalSlatePanel.copy(alpha = 0.88f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, TacticalSlateBorder),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable { viewModel.openCharacterShowcase(selectedDoll.id) }
              .testTag("maximized_inspect_3d_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.Visibility, contentDescription = null, tint = TacticalCyan, modifier = Modifier.size(16.dp))
            Text("3D 감상", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SlateTextPrimary)
          }
        }

        Surface(
          color = AmberCta,
          contentColor = Color.White,
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable { viewModel.setFullscreenMaximized(false) }
              .testTag("exit_maximize_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Filled.FullscreenExit, contentDescription = "HUD 복원", modifier = Modifier.size(18.dp))
            Text("HUD 복원", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
        }
      }
    } else {
      Column(
        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        LandscapeTopHudBar(
          state = state,
          onBack = viewModel::navigateBack,
          onOpenQuickNav = { viewModel.toggleQuickNavDrawer(true) },
          onOpenPause = { viewModel.togglePauseOverlay(true) },
          onSelectMode = viewModel::setMode,
          onSetTimeScale = viewModel::setTimeScale,
          onRotateCamera = { viewModel.rotateCamera(1) },
          onZoomIn = { viewModel.zoomCamera(1.15f) },
          onZoomOut = { viewModel.zoomCamera(0.87f) },
          onToggleMaximize = viewModel::toggleFullscreenMaximized,
          onReset = viewModel::resetGraybox,
        )

        AnimatedVisibility(visible = state.statusToast != null) {
          Surface(
            color = TacticalSlatePanel.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, TacticalCyan.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.align(Alignment.CenterHorizontally),
          ) {
            Text(
              text = state.statusToast.orEmpty(),
              color = SlateTextPrimary,
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }
      }

      if (state.activeMode == GrayboxMode.COMBAT) {
        LandscapeLeftSquadRail(
          units = state.world.units.filter { !it.isEnemy },
          selectedUnitId = state.selectedUnitId,
          allSelected = state.allUnitsSelected,
          numericTelemetry = state.numericTelemetryEnabled,
          onSelectUnit = viewModel::selectUnit,
          onToggleAll = viewModel::toggleSelectAll,
          modifier =
            Modifier.align(Alignment.BottomStart)
              .padding(start = 10.dp, top = 66.dp, bottom = 10.dp)
              .width(140.dp)
              .fillMaxHeight(),
        )

        if (state.isDeploymentPhase) {
          DeploymentRightDrawer(
            state = state,
            selectedDoll = selectedDoll,
            onSelectDoll = viewModel::selectUnit,
            onToggleDeployed = viewModel::toggleSquadMemberDeployed,
            onApplyPreset = viewModel::applyPresetOrBuyMissing,
            onOpenInlineGear = { viewModel.toggleInlineGearModal(true) },
            onInspectDoll = { viewModel.openCharacterShowcase(selectedDoll.id) },
            onEngage = viewModel::engageCombat,
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .padding(end = 10.dp, top = 66.dp, bottom = 10.dp)
                .width(232.dp)
                .fillMaxHeight(),
          )
        } else {
          LandscapeRightCommandPanel(
            state = state,
            selectedDoll = selectedDoll,
            onTriggerSkill = { viewModel.triggerUnitSkill(selectedDoll.id) },
            onQuickCover = viewModel::issueQuickOrderNearestCover,
            onQuickLoot = viewModel::issueQuickOrderNearestLoot,
            onQuickExtract = viewModel::issueQuickOrderExtract,
            onOpenGunsmith = { viewModel.setMode(GrayboxMode.GUNSMITH) },
            onInspectDoll = { viewModel.openCharacterShowcase(selectedDoll.id) },
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .padding(end = 10.dp, top = 66.dp, bottom = 10.dp)
                .width(178.dp),
          )
        }
      } else {
        HexBrushToolbar(
          selectedBrush = state.editorBrush,
          onSelectBrush = viewModel::setEditorBrush,
          onDone = { viewModel.setMode(GrayboxMode.COMBAT) },
          modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp, vertical = 10.dp),
        )
      }
    }

    if (state.showInlineGearModal) {
      InlineQuickGearModal(
        state = state,
        doll = selectedDoll,
        onEquipItem = viewModel::equipItemFromStash,
        onUnequipGear = viewModel::unequipGearSlot,
        onUnequipMod = viewModel::unequipWeaponMod,
        onClose = { viewModel.toggleInlineGearModal(false) },
      )
    }

    if (state.showPauseOverlay) {
      CombatPauseInfoOverlay(
        state = state,
        onSetTimeScale = viewModel::setTimeScale,
        onToggleNumericTelemetry = viewModel::setNumericTelemetry,
        onRequestAbort = { viewModel.requestAbortDialog(true) },
        onConfirmAbort = viewModel::confirmAbortOperation,
        onDismissAbort = { viewModel.requestAbortDialog(false) },
        onResume = { viewModel.togglePauseOverlay(false) },
      )
    }

    val openedContainer = state.world.lootContainers.firstOrNull { it.id == state.activeLootModalId }
    if (openedContainer != null) {
      LootSearchSplitDialog(
        state = state,
        container = openedContainer,
        onTakeToBackpack = { item -> viewModel.takeLootItem(openedContainer.id, item, toSecureCase = false) },
        onTakeToSecure = { item -> viewModel.takeLootItem(openedContainer.id, item, toSecureCase = true) },
        onLootAll = { viewModel.lootAllRemaining(openedContainer.id) },
        onClose = viewModel::closeLootModal,
      )
    }
  }
}

@Composable
private fun LandscapeTopHudBar(
  state: GrayboxUiState,
  onBack: () -> Unit,
  onOpenQuickNav: () -> Unit,
  onOpenPause: () -> Unit,
  onSelectMode: (GrayboxMode) -> Unit,
  onSetTimeScale: (Float) -> Unit,
  onRotateCamera: () -> Unit,
  onZoomIn: () -> Unit,
  onZoomOut: () -> Unit,
  onToggleMaximize: () -> Unit,
  onReset: () -> Unit,
) {
  val obj = state.world.objectives
  Surface(
    color = TacticalSlatePanel.copy(alpha = 0.90f),
    shape = RoundedCornerShape(12.dp),
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, TacticalSlateBorder),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("combat_back_button")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로가기", tint = SlateTextPrimary, modifier = Modifier.size(18.dp))
      }
      IconButton(onClick = onOpenQuickNav) {
        Icon(Icons.Filled.Layers, contentDescription = "빠른 이동", tint = TacticalCyan, modifier = Modifier.size(18.dp))
      }

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ModeChip("전투", state.activeMode == GrayboxMode.COMBAT, "mode_combat_tab") { onSelectMode(GrayboxMode.COMBAT) }
        ModeChip("헥스 브러시", state.activeMode == GrayboxMode.HEX_EDITOR, "mode_hex_editor_tab") { onSelectMode(GrayboxMode.HEX_EDITOR) }
        ModeChip("정비실", state.activeMode == GrayboxMode.GUNSMITH, "mode_gunsmith_tab") { onSelectMode(GrayboxMode.GUNSMITH) }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (state.isDeploymentPhase) "배치 단계: 파란색 스폰 헥스를 터치해 위치 변경" else obj.missionBanner,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = SlateTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "KO ${obj.enemiesEliminated}/${obj.totalEnemies} · 가방 ${state.backpackItems.size} · 2x2 ${state.secureCaseItems.size}",
            style = MaterialTheme.typography.labelSmall,
            color = TacticalCyan,
            modifier = Modifier.padding(start = 6.dp),
          )
        }
        LinearProgressIndicator(
          progress = { (obj.captureProgress / obj.captureTargetSeconds).coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
          color = AmberCta,
          trackColor = TacticalSlateElevated,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        TimeScalePill("0x", state.timeScale == 0f, "pause_toggle_button") { onSetTimeScale(if (state.timeScale == 0f) 1.0f else 0f) }
        TimeScalePill("0.25x", state.timeScale == 0.25f, "slowmo_toggle_button") { onSetTimeScale(if (state.timeScale == 0.25f) 1.0f else 0.25f) }
        TimeScalePill("2x", state.timeScale == 2.0f, "fast_toggle_button") { onSetTimeScale(if (state.timeScale == 2.0f) 1.0f else 2.0f) }
        IconButton(onClick = onRotateCamera, modifier = Modifier.testTag("rotate_camera_button")) {
          Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "카메라 회전", tint = SlateTextPrimary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onZoomOut) {
          Icon(Icons.Filled.ZoomOut, contentDescription = "축소", tint = SlateTextPrimary, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onZoomIn) {
          Icon(Icons.Filled.ZoomIn, contentDescription = "확대", tint = SlateTextPrimary, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onToggleMaximize, modifier = Modifier.testTag("maximize_screen_button")) {
          Icon(Icons.Filled.Fullscreen, contentDescription = "전체화면", tint = TacticalCyan, modifier = Modifier.size(19.dp))
        }
        IconButton(onClick = onOpenPause, modifier = Modifier.testTag("combat_pause_overlay_button")) {
          Icon(Icons.Filled.Pause, contentDescription = "일시정지 메뉴", tint = AmberCta, modifier = Modifier.size(19.dp))
        }
        IconButton(onClick = onReset, modifier = Modifier.testTag("reset_graybox_button")) {
          Icon(Icons.Filled.Refresh, contentDescription = "초기화", tint = CoralRose, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@Composable
private fun LandscapeLeftSquadRail(
  units: List<UnitRuntimeState>,
  selectedUnitId: String?,
  allSelected: Boolean,
  numericTelemetry: Boolean,
  onSelectUnit: (String) -> Unit,
  onToggleAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Surface(
      color = if (allSelected) AmberCta else TacticalSlatePanel.copy(alpha = 0.90f),
      contentColor = Color.White,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, if (allSelected) AmberCta else TacticalSlateBorder),
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("select_all_button").clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggleAll),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(if (allSelected) "전원 선택됨" else "전원 선택 (6)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
      }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
      items(units, key = { it.id }) { unit ->
        val isSel = allSelected || unit.id == selectedUnitId
        val hpRatio = (unit.hp.toFloat() / unit.effectiveStats.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
        val cdReady = unit.skillCooldownRemaining <= 0.05f && unit.isAlive

        Surface(
          color =
            when {
              !unit.isAlive -> TacticalSlateElevated.copy(alpha = 0.65f)
              isSel -> TacticalSlateElevated
              else -> TacticalSlatePanel.copy(alpha = 0.90f)
            },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) TacticalCyan else TacticalSlateBorder),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("doll_card_${unit.id}")
              .clip(RoundedCornerShape(10.dp))
              .clickable(enabled = unit.isAlive) { onSelectUnit(unit.id) },
        ) {
          Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(color = Color(unit.archetype.accentHex), shape = RoundedCornerShape(4.dp)) {
                  Text(unit.archetype.code, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TacticalInk, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                }
                Text(
                  text = unit.codename.substringAfter("'").removeSuffix("'"),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = SlateTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = if (cdReady) "RDY" else "${unit.skillCooldownRemaining.toInt() + 1}s",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (cdReady) AmberCta else SlateTextMuted,
              )
            }

            LinearProgressIndicator(
              progress = { hpRatio },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
              color = if (unit.isAlive) TacticalGreen else Color.Gray,
              trackColor = TacticalSlateElevated,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = if (numericTelemetry) "${unit.hp}/${unit.effectiveStats.maxHp}" else "${(hpRatio * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = SlateTextMuted,
              )
              if (unit.isCrouchedInCover && unit.activeCoverType != CoverType.NONE) {
                Text(
                  text = if (unit.activeCoverType == CoverType.FULL) "완전엄폐" else "반엄폐",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = TacticalGreen,
                )
              } else if (unit.isMoving) {
                Text("기동", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LandscapeRightCommandPanel(
  state: GrayboxUiState,
  selectedDoll: UnitRuntimeState,
  onTriggerSkill: () -> Unit,
  onQuickCover: () -> Unit,
  onQuickLoot: () -> Unit,
  onQuickExtract: () -> Unit,
  onOpenGunsmith: () -> Unit,
  onInspectDoll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TacticalSlatePanel.copy(alpha = 0.92f),
    shape = RoundedCornerShape(14.dp),
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, TacticalSlateBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = selectedDoll.codename,
          style = MaterialTheme.typography.labelMedium,
          color = SlateTextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text("ARM ${selectedDoll.effectiveStats.armor} · AP ${selectedDoll.effectiveStats.ap}", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
      }

      val cdReady = selectedDoll.skillCooldownRemaining <= 0.05f && selectedDoll.isAlive
      Button(
        onClick = onTriggerSkill,
        enabled = cdReady,
        colors = ButtonDefaults.buttonColors(containerColor = AmberCta, disabledContainerColor = TacticalSlateElevated),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxWidth().testTag("skill_button_${selectedDoll.id}"),
      ) {
        Icon(Icons.Filled.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(
          text = if (cdReady) selectedDoll.skillName else "쿨다운 ${selectedDoll.skillCooldownRemaining.toInt() + 1}s",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        QuickOrderChip("엄폐", { Icon(Icons.Filled.Shield, null, Modifier.size(14.dp)) }, "quick_cover_button", onQuickCover, Modifier.weight(1f))
        QuickOrderChip("보급함", { Icon(Icons.Filled.Inventory2, null, Modifier.size(14.dp)) }, "quick_loot_button", onQuickLoot, Modifier.weight(1f))
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        QuickOrderChip("탈출", { Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.size(14.dp)) }, "quick_extract_button", onQuickExtract, Modifier.weight(1f))
        QuickOrderChip("가방(${state.backpackItems.size + state.secureCaseItems.size})", { Icon(Icons.Filled.Backpack, null, Modifier.size(14.dp)) }, "open_backpack_button", onOpenGunsmith, Modifier.weight(1f))
      }

      QuickOrderChip("3D 크게 감상", { Icon(Icons.Filled.Visibility, null, Modifier.size(14.dp)) }, "inspect_selected_doll_button", onInspectDoll, Modifier.fillMaxWidth())
    }
  }
}

@Composable
private fun QuickOrderChip(
  label: String,
  icon: @Composable () -> Unit,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TacticalSlateElevated,
    contentColor = SlateTextPrimary,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, TacticalSlateBorder),
    modifier = modifier.minimumInteractiveComponentSize().testTag(tag).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      icon()
      Spacer(Modifier.width(3.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
    }
  }
}

@Composable
private fun ModeChip(
  label: String,
  selected: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = if (selected) AmberCta else TacticalSlateElevated,
    contentColor = SlateTextPrimary,
    shape = RoundedCornerShape(8.dp),
    modifier = Modifier.minimumInteractiveComponentSize().testTag(tag).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
  ) {
    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
  }
}

@Composable
private fun TimeScalePill(
  label: String,
  active: Boolean,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = if (active) AmberCta else TacticalSlateElevated,
    contentColor = SlateTextPrimary,
    shape = RoundedCornerShape(8.dp),
    modifier = Modifier.minimumInteractiveComponentSize().testTag(tag).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Icon(if (label == "0x") Icons.Filled.Pause else Icons.Filled.SlowMotionVideo, contentDescription = null, modifier = Modifier.size(13.dp))
      Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun HexBrushToolbar(
  selectedBrush: EditorBrush,
  onSelectBrush: (EditorBrush) -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = TacticalSlatePanel.copy(alpha = 0.94f),
    shape = RoundedCornerShape(14.dp),
    shadowElevation = 6.dp,
    border = BorderStroke(1.dp, TacticalSlateBorder),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f, fill = false)) {
        items(EditorBrush.entries) { brush ->
          val selected = brush == selectedBrush
          Surface(
            color = if (selected) TacticalGreen else TacticalSlateElevated,
            contentColor = SlateTextPrimary,
            shape = RoundedCornerShape(9.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("brush_${brush.name.lowercase()}").clip(RoundedCornerShape(9.dp)).clickable { onSelectBrush(brush) },
          ) {
            Text(brush.label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp))
          }
        }
      }
      Button(onClick = onDone, colors = ButtonDefaults.buttonColors(containerColor = AmberCta)) {
        Text("전장 플레이", color = Color.White, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun LootSearchSplitDialog(
  state: GrayboxUiState,
  container: LootContainerNode,
  onTakeToBackpack: (EquipmentItem) -> Unit,
  onTakeToSecure: (EquipmentItem) -> Unit,
  onLootAll: () -> Unit,
  onClose: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = TacticalSlatePanel),
      border = BorderStroke(1.dp, TacticalSlateBorder),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(0.88f),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Column {
            Text("보급 상자 탐색: ${container.label}", style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
            Text("0.25x 전술 슬로우모션 활성화 — 고가치 파츠는 2x2 보안 케이스에 보관하세요", style = MaterialTheme.typography.labelSmall, color = TacticalCyan)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (container.items.isNotEmpty()) {
              FilledTonalButton(onClick = onLootAll, modifier = Modifier.testTag("loot_all_button")) {
                Text("모두 획득")
              }
            }
            Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = AmberCta), modifier = Modifier.testTag("close_loot_modal_button")) {
              Text("전투 재개", color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("발견된 전리품", style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
            if (container.items.isEmpty()) {
              Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp)) {
                Text("상자가 비어 있습니다.", style = MaterialTheme.typography.labelMedium, color = SlateTextMuted, modifier = Modifier.padding(12.dp))
              }
            } else {
              Column(modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                container.items.forEach { item ->
                  Surface(color = TacticalSlateElevated, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, TacticalSlateBorder)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.labelMedium, color = SlateTextPrimary, fontWeight = FontWeight.Bold)
                        Text("${item.gridW}x${item.gridH} • ${item.shortTag} • ₽ ${item.barterValue}", style = MaterialTheme.typography.labelSmall, color = AmberCta)
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = { onTakeToBackpack(item) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                          Text("배낭", color = SlateTextPrimary)
                        }
                        Button(
                          onClick = { onTakeToSecure(item) },
                          colors = ButtonDefaults.buttonColors(containerColor = AmberCta),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                          Text("2x2", color = Color.White)
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          Column(modifier = Modifier.weight(0.9f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              GridVisualizer("배낭 (${state.backpackCols}x${state.backpackRows})", state.backpackCols, state.backpackRows, state.backpackItems, TacticalCyan)
              GridVisualizer("2x2 보안 케이스", 2, 2, state.secureCaseItems, AmberCta)
            }
          }
        }
      }
    }
  }
}
