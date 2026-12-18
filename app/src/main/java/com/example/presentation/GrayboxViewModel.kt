package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GrayboxCatalog
import com.example.data.HubCatalog
import com.example.domain.AppScreen
import com.example.domain.ClaimItem
import com.example.domain.ComputeTDollStatsUseCase
import com.example.domain.ContainerStatus
import com.example.domain.CoverType
import com.example.domain.ElevationTier
import com.example.domain.EquipmentItem
import com.example.domain.GearSlot
import com.example.domain.GrayboxSimWorld
import com.example.domain.GrayboxSimulationEngine
import com.example.domain.HexCoord
import com.example.domain.HideoutFacility
import com.example.domain.ItemCategory
import com.example.domain.LoadoutPreset
import com.example.domain.LobbyBackdrop
import com.example.domain.LootContainerNode
import com.example.domain.LootGridPlacementUseCase
import com.example.domain.MarketListing
import com.example.domain.PlacedGridItem
import com.example.domain.ShowcasePoseOption
import com.example.domain.SortieMode
import com.example.domain.TDollProfile
import com.example.domain.TimeOfDay
import com.example.domain.WeaponModSlot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class GrayboxMode(val label: String) {
  COMBAT("Combat"),
  HEX_EDITOR("Hex Brush"),
  GUNSMITH("Gunsmith"),
}

enum class EditorBrush(val label: String) {
  TIER_0("Tier 0"),
  TIER_1("Tier 1"),
  TIER_2("Tier 2"),
  HALF_COVER("Half Cover"),
  FULL_COVER("Full Cover"),
  CLEAR_COVER("Clear Cover"),
  ADD_CRATE("Add Crate"),
}

data class GrayboxUiState(
  // Core Simulation & Combat State
  val world: GrayboxSimWorld = GrayboxCatalog.createGrayboxWorld(),
  val profiles: List<TDollProfile> = GrayboxCatalog.squadProfiles,
  val isDeploymentPhase: Boolean = true,
  val selectedUnitId: String? = "doll_smg",
  val allUnitsSelected: Boolean = false,
  val timeScale: Float = 1.0f,
  val activeMode: GrayboxMode = GrayboxMode.COMBAT,
  val editorBrush: EditorBrush = EditorBrush.TIER_2,
  val cameraYawSteps: Int = 0,
  val cameraZoom: Float = 1.0f,
  val cameraPanX: Float = 0f,
  val cameraPanZ: Float = 0f,
  val lastTappedHex: HexCoord? = null,
  val backpackItems: List<PlacedGridItem> = GrayboxCatalog.initialBackpack(),
  val secureCaseItems: List<PlacedGridItem> = emptyList(),
  val stashItems: List<EquipmentItem> = GrayboxCatalog.initialStash(),
  val activeLootModalId: String? = null,
  val gunsmithDollId: String = "doll_smg",
  val isFullscreenMaximized: Boolean = false,
  val inspectedUnitId: String? = null,
  val statusToast: String? = null,
  val simTicks: Long = 0L,

  // Hub Navigation & Profile State (UI-01 ~ UI-13)
  val currentScreen: AppScreen = AppScreen.MAIN_LOBBY,
  val screenHistory: List<AppScreen> = emptyList(),
  val commanderLevel: Int = 60,
  val commanderXpProgress: Float = 0.74f,
  val rubles: Int = 37345,
  val stamina: Int = 140,
  val maxStamina: Int = 240,

  // Lobby & Customization Sync (UI-01 <-> UI-10)
  val lobbyUnitId: String = "doll_smg",
  val lobbyPose: ShowcasePoseOption = ShowcasePoseOption.IDLE,
  val lobbyBackdrop: LobbyBackdrop = LobbyBackdrop.BLUE_SECTOR,
  val showEquippedGearInShowcase: Boolean = true,
  val showLobbyCustomizeDrawer: Boolean = false,

  // Sortie, Briefing & Loading (UI-02, UI-03, UI-04)
  val selectedSortieMode: SortieMode = SortieMode.EXTRACTION_RAID,
  val selectedChapterId: String = "ch_1",
  val selectedStageId: String = "df_1_1",
  val isHardMode: Boolean = false,
  val timeOfDay: TimeOfDay = TimeOfDay.DAY,
  val insuranceEnabled: Boolean = true,
  val deployedSquadIds: List<String> = listOf("doll_smg", "doll_sg", "doll_ar", "doll_rf"),
  val loadingPhaseIndex: Int = 0,
  val loadingElapsedSec: Int = 0,
  val loadingProgress: Float = 0f,

  // Deployment & Combat Overlays (UI-05, UI-06, UI-07)
  val showInlineGearModal: Boolean = false,
  val showPauseOverlay: Boolean = false,
  val showAbortConfirmDialog: Boolean = false,
  val repairNeededRubles: Int = 420,
  val lastEarnedRubles: Int = 0,

  // Armory, Stash QoL & Presets (UI-08, UI-09, UI-11)
  val stashFilterCategory: ItemCategory? = null,
  val stashSearchQuery: String = "",
  val loadoutPresets: List<LoadoutPreset> = HubCatalog.initialPresets,
  val selectedPresetId: String = "preset_leva_cqb",

  // Economy, Requisition & Hideout (UI-12A/B/C)
  val marketListings: List<MarketListing> = HubCatalog.initialMarketListings(),
  val marketSearchQuery: String = "",
  val marketExcludeBarter: Boolean = true,
  val claimsInbox: List<ClaimItem> = HubCatalog.initialClaims(),
  val hideoutFacilities: List<HideoutFacility> = HubCatalog.initialHideoutFacilities(),
  val isShootingRangeActive: Boolean = false,
  val requisitionPityCount: Int = 24,
  val requisitionSkipAnimation: Boolean = false,
  val lastRequisitionDropText: String? = null,

  // Cross-Cutting System UI (UI-13)
  val showQuickNavDrawer: Boolean = false,
  val showSettingsModal: Boolean = false,
  val showCommanderProfileModal: Boolean = false,
  val showCurrencyLedgerModal: Boolean = false,
  val numericTelemetryEnabled: Boolean = true,
  val colorblindPreset: String = "Standard",
) {
  val backpackCols: Int
    get() {
      val hasRaidPack =
        world.units.any { !it.isEnemy && it.loadout.gear.values.any { g -> g.extraBagCols > 0 } }
      return if (hasRaidPack) 5 else 4
    }

  val backpackRows: Int = 4

  val activeSquadPower: Int
    get() =
      world.units
        .filter { !it.isEnemy && it.id in deployedSquadIds }
        .sumOf { u ->
          val st = u.effectiveStats
          (st.maxHp * 2 + st.firepower * 38 + st.armor * 45 + st.ap * 24)
        }
}

class GrayboxViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(GrayboxUiState())
  val uiState: StateFlow<GrayboxUiState> = _uiState.asStateFlow()

  private var lootInstanceSeq = 100
  private var loadingJob: Job? = null

  init {
    startSimulationLoop()
  }

  private fun startSimulationLoop() {
    viewModelScope.launch {
      val fixedStepSec = 0.033f
      while (isActive) {
        delay(33L)
        val snap = _uiState.value
        val inCombatScreen =
          snap.currentScreen == AppScreen.COMBAT_ARENA || snap.currentScreen == AppScreen.BASE_HIDEOUT && snap.isShootingRangeActive
        if (
          inCombatScreen &&
            !snap.isDeploymentPhase &&
            snap.activeMode != GrayboxMode.GUNSMITH &&
            snap.timeScale > 0f &&
            snap.activeLootModalId == null &&
            snap.inspectedUnitId == null &&
            !snap.showPauseOverlay &&
            !snap.showInlineGearModal
        ) {
          val dt = fixedStepSec * snap.timeScale
          val nextWorld = GrayboxSimulationEngine.step(snap.world, dt)
          val newlyOpened = nextWorld.newlyOpenedContainerId
          val finishedNow =
            (nextWorld.objectives.isExtracted || nextWorld.objectives.isMissionFailed) &&
              snap.currentScreen == AppScreen.COMBAT_ARENA &&
              !snap.isShootingRangeActive
          _uiState.update { current ->
            val lootValue =
              if (nextWorld.objectives.isExtracted) {
                (current.backpackItems + current.secureCaseItems).sumOf { it.item.barterValue } + 1850
              } else {
                current.secureCaseItems.sumOf { it.item.barterValue }
              }
            current.copy(
              world = nextWorld,
              simTicks = current.simTicks + 1,
              activeLootModalId = newlyOpened ?: current.activeLootModalId,
              timeScale = if (newlyOpened != null) 0.25f else current.timeScale,
              currentScreen = if (finishedNow) AppScreen.POST_OP_RESULTS else current.currentScreen,
              lastEarnedRubles = if (finishedNow) lootValue else current.lastEarnedRubles,
            )
          }
        }
      }
    }
  }

  // --- Navigation & Cross-Cutting (UI-13) ---
  fun navigateTo(screen: AppScreen, resetHistory: Boolean = false) {
    loadingJob?.cancel()
    _uiState.update { state ->
      val nextHistory =
        if (resetHistory) {
          emptyList()
        } else if (state.currentScreen != screen) {
          (state.screenHistory + state.currentScreen).takeLast(8)
        } else {
          state.screenHistory
        }
      val nextMode =
        when (screen) {
          AppScreen.ARMORY_REFITTING -> GrayboxMode.GUNSMITH
          AppScreen.COMBAT_ARENA ->
            if (state.selectedSortieMode == SortieMode.SIMULATION_LAB) GrayboxMode.HEX_EDITOR else GrayboxMode.COMBAT
          else -> state.activeMode
        }
      state.copy(
        currentScreen = screen,
        screenHistory = nextHistory,
        activeMode = nextMode,
        showQuickNavDrawer = false,
        showPauseOverlay = false,
        showAbortConfirmDialog = false,
        showInlineGearModal = false,
        isShootingRangeActive = false,
        statusToast = null,
      )
    }
  }

  fun navigateBack() {
    val snap = _uiState.value
    when {
      snap.showAbortConfirmDialog -> _uiState.update { it.copy(showAbortConfirmDialog = false) }
      snap.showPauseOverlay -> _uiState.update { it.copy(showPauseOverlay = false) }
      snap.showInlineGearModal -> _uiState.update { it.copy(showInlineGearModal = false) }
      snap.showQuickNavDrawer -> _uiState.update { it.copy(showQuickNavDrawer = false) }
      snap.showSettingsModal -> _uiState.update { it.copy(showSettingsModal = false) }
      snap.showLobbyCustomizeDrawer -> _uiState.update { it.copy(showLobbyCustomizeDrawer = false) }
      snap.showCommanderProfileModal -> _uiState.update { it.copy(showCommanderProfileModal = false) }
      snap.showCurrencyLedgerModal -> _uiState.update { it.copy(showCurrencyLedgerModal = false) }
      snap.isShootingRangeActive -> _uiState.update { it.copy(isShootingRangeActive = false, isDeploymentPhase = true) }
      snap.currentScreen == AppScreen.LOADING_RAID -> cancelLoadingToBriefing()
      snap.screenHistory.isNotEmpty() -> {
        val prev = snap.screenHistory.last()
        _uiState.update {
          it.copy(
            currentScreen = prev,
            screenHistory = it.screenHistory.dropLast(1),
            activeMode = if (prev == AppScreen.ARMORY_REFITTING) GrayboxMode.GUNSMITH else GrayboxMode.COMBAT,
          )
        }
      }
      snap.currentScreen != AppScreen.MAIN_LOBBY -> navigateTo(AppScreen.MAIN_LOBBY, resetHistory = true)
    }
  }

  fun toggleQuickNavDrawer(open: Boolean? = null) {
    _uiState.update { it.copy(showQuickNavDrawer = open ?: !it.showQuickNavDrawer) }
  }

  fun toggleSettingsModal(open: Boolean? = null) {
    _uiState.update { it.copy(showSettingsModal = open ?: !it.showSettingsModal) }
  }

  fun setNumericTelemetry(enabled: Boolean) {
    _uiState.update { it.copy(numericTelemetryEnabled = enabled) }
  }

  fun setColorblindPreset(preset: String) {
    _uiState.update { it.copy(colorblindPreset = preset) }
  }

  fun toggleCommanderProfileModal(open: Boolean) {
    _uiState.update { it.copy(showCommanderProfileModal = open) }
  }

  fun toggleCurrencyLedgerModal(open: Boolean) {
    _uiState.update { it.copy(showCurrencyLedgerModal = open) }
  }

  // --- Lobby & Showcase Sync (UI-01 / UI-10) ---
  fun toggleLobbyCustomizeDrawer(open: Boolean? = null) {
    _uiState.update { it.copy(showLobbyCustomizeDrawer = open ?: !it.showLobbyCustomizeDrawer) }
  }

  fun setLobbyUnit(unitId: String) {
    _uiState.update {
      it.copy(
        lobbyUnitId = unitId,
        selectedUnitId = unitId,
        gunsmithDollId = unitId,
        statusToast = "로비 대표 인형이 변경되었습니다.",
      )
    }
  }

  fun setLobbyPose(pose: ShowcasePoseOption) {
    _uiState.update { it.copy(lobbyPose = pose) }
  }

  fun setLobbyBackdrop(backdrop: LobbyBackdrop) {
    _uiState.update { it.copy(lobbyBackdrop = backdrop) }
  }

  fun toggleShowEquippedGearInShowcase() {
    _uiState.update { it.copy(showEquippedGearInShowcase = !it.showEquippedGearInShowcase) }
  }

  // --- Sortie, Briefing & Loading (UI-02, UI-03, UI-04) ---
  fun selectSortieMode(mode: SortieMode) {
    _uiState.update { it.copy(selectedSortieMode = mode) }
    if (mode == SortieMode.SIMULATION_LAB) {
      val freshWorld = GrayboxCatalog.createGrayboxWorld(_uiState.value.profiles)
      _uiState.update {
        it.copy(
          world = freshWorld,
          isDeploymentPhase = true,
          activeMode = GrayboxMode.HEX_EDITOR,
          currentScreen = AppScreen.COMBAT_ARENA,
          screenHistory = it.screenHistory + AppScreen.MODE_SELECT,
          statusToast = "모의 작전 그레이박스 랩 진입",
        )
      }
    } else {
      navigateTo(AppScreen.STAGE_BRIEFING)
    }
  }

  fun selectChapter(chapterId: String) {
    val ch = HubCatalog.chapters.firstOrNull { it.id == chapterId } ?: return
    _uiState.update {
      it.copy(
        selectedChapterId = chapterId,
        selectedStageId = ch.nodes.firstOrNull()?.id ?: it.selectedStageId,
      )
    }
  }

  fun selectStageNode(stageId: String) {
    _uiState.update { it.copy(selectedStageId = stageId) }
  }

  fun toggleHardMode(hard: Boolean) {
    _uiState.update { it.copy(isHardMode = hard) }
  }

  fun setTimeOfDay(tod: TimeOfDay) {
    _uiState.update { it.copy(timeOfDay = tod) }
  }

  fun toggleInsurance() {
    _uiState.update { it.copy(insuranceEnabled = !it.insuranceEnabled) }
  }

  fun startRaidLoading() {
    val snap = _uiState.value
    val cost = snap.selectedSortieMode.staminaCost
    val insCost = if (snap.insuranceEnabled && snap.selectedSortieMode.gearLossOn) 850 else 0
    if (snap.stamina < cost) {
      _uiState.update { it.copy(statusToast = "작전 배터리가 부족합니다.") }
      return
    }
    if (snap.rubles < insCost) {
      _uiState.update { it.copy(statusToast = "보험 비용(₽ $insCost)이 부족합니다.") }
      return
    }
    loadingJob?.cancel()
    val freshWorld = GrayboxCatalog.createGrayboxWorld(snap.profiles)
    _uiState.update {
      it.copy(
        world = freshWorld,
        stamina = it.stamina - cost,
        rubles = it.rubles - insCost,
        isDeploymentPhase = true,
        activeMode = GrayboxMode.COMBAT,
        currentScreen = AppScreen.LOADING_RAID,
        loadingPhaseIndex = 0,
        loadingElapsedSec = 0,
        loadingProgress = 0.1f,
        backpackItems = GrayboxCatalog.initialBackpack(),
        secureCaseItems = emptyList(),
      )
    }
    loadingJob =
      viewModelScope.launch {
        val phases = listOf(0.25f, 0.55f, 0.85f, 1.0f)
        for (idx in phases.indices) {
          _uiState.update {
            it.copy(
              loadingPhaseIndex = idx,
              loadingProgress = phases[idx],
              loadingElapsedSec = idx + 1,
            )
          }
          delay(420L)
        }
        _uiState.update {
          it.copy(
            currentScreen = AppScreen.COMBAT_ARENA,
            isDeploymentPhase = true,
            statusToast = "전술 배치 단계 — 스폰 헥스를 터치해 위치 조정",
          )
        }
      }
  }

  fun cancelLoadingToBriefing() {
    loadingJob?.cancel()
    _uiState.update {
      it.copy(
        currentScreen = AppScreen.STAGE_BRIEFING,
        statusToast = "매칭이 취소되었습니다.",
      )
    }
  }

  // --- Deployment, Combat HUD & Pause (UI-05, UI-06, UI-07) ---
  fun toggleSquadMemberDeployed(dollId: String) {
    _uiState.update { state ->
      val current = state.deployedSquadIds
      val next =
        if (dollId in current) {
          if (current.size <= 1) return@update state.copy(statusToast = "최소 1명의 인형이 배치되어야 합니다.")
          current - dollId
        } else {
          if (current.size >= 6) current else current + dollId
        }
      state.copy(deployedSquadIds = next)
    }
  }

  fun toggleInlineGearModal(open: Boolean) {
    _uiState.update { it.copy(showInlineGearModal = open) }
  }

  fun togglePauseOverlay(open: Boolean? = null) {
    _uiState.update {
      val next = open ?: !it.showPauseOverlay
      it.copy(showPauseOverlay = next, showAbortConfirmDialog = false)
    }
  }

  fun requestAbortDialog(show: Boolean) {
    _uiState.update { it.copy(showAbortConfirmDialog = show) }
  }

  fun confirmAbortOperation() {
    _uiState.update { state ->
      val retained = state.secureCaseItems.sumOf { it.item.barterValue }
      state.copy(
        showAbortConfirmDialog = false,
        showPauseOverlay = false,
        world =
          state.world.copy(
            objectives = state.world.objectives.copy(isMissionFailed = true, missionBanner = "중도 철수 — 보안 케이스만 회수"),
          ),
        lastEarnedRubles = retained,
        currentScreen = AppScreen.POST_OP_RESULTS,
      )
    }
  }

  fun repairAllEquipment() {
    _uiState.update { state ->
      if (state.repairNeededRubles <= 0) return@update state
      if (state.rubles < state.repairNeededRubles) {
        return@update state.copy(statusToast = "수리 비용(₽ ${state.repairNeededRubles})이 부족합니다.")
      }
      state.copy(
        rubles = state.rubles - state.repairNeededRubles,
        repairNeededRubles = 0,
        statusToast = "모든 전술 장비 내구도 수리 완료!",
      )
    }
  }

  fun quickSellExtractedToTrader() {
    _uiState.update { state ->
      val extracted = state.backpackItems + state.secureCaseItems
      if (extracted.isEmpty()) return@update state
      val total = extracted.sumOf { it.item.barterValue }
      state.copy(
        rubles = state.rubles + total,
        backpackItems = emptyList(),
        secureCaseItems = emptyList(),
        statusToast = "전리품 ${extracted.size}개 상인 일괄 매각 (+₽ $total)",
      )
    }
  }

  // --- Legacy & Core Simulation Actions (Preserved 100% for Existing Tests) ---
  fun setMode(mode: GrayboxMode) {
    _uiState.update {
      it.copy(
        activeMode = mode,
        currentScreen = if (mode == GrayboxMode.GUNSMITH) AppScreen.ARMORY_REFITTING else AppScreen.COMBAT_ARENA,
        statusToast = null,
      )
    }
  }

  fun setEditorBrush(brush: EditorBrush) {
    _uiState.update { it.copy(editorBrush = brush) }
  }

  fun setTimeScale(scale: Float) {
    _uiState.update { it.copy(timeScale = scale) }
  }

  fun rotateCamera(deltaSteps: Int) {
    _uiState.update { it.copy(cameraYawSteps = ((it.cameraYawSteps + deltaSteps) % 4 + 4) % 4) }
  }

  fun panCamera(dxWorld: Float, dzWorld: Float) {
    _uiState.update {
      it.copy(
        cameraPanX = (it.cameraPanX + dxWorld).coerceIn(-6.5f, 6.5f),
        cameraPanZ = (it.cameraPanZ + dzWorld).coerceIn(-6.5f, 6.5f),
      )
    }
  }

  fun zoomCamera(factor: Float) {
    _uiState.update { it.copy(cameraZoom = (it.cameraZoom * factor).coerceIn(0.65f, 1.85f)) }
  }

  fun resetCamera() {
    _uiState.update { it.copy(cameraYawSteps = 0, cameraZoom = 1.0f, cameraPanX = 0f, cameraPanZ = 0f) }
  }

  fun selectUnit(unitId: String) {
    _uiState.update {
      it.copy(
        selectedUnitId = unitId,
        allUnitsSelected = false,
        gunsmithDollId = unitId,
      )
    }
  }

  fun toggleSelectAll() {
    _uiState.update { it.copy(allUnitsSelected = !it.allUnitsSelected) }
  }

  fun toggleFullscreenMaximized() {
    _uiState.update { it.copy(isFullscreenMaximized = !it.isFullscreenMaximized) }
  }

  fun setFullscreenMaximized(maximized: Boolean) {
    _uiState.update { it.copy(isFullscreenMaximized = maximized) }
  }

  fun openCharacterShowcase(unitId: String) {
    _uiState.update { current ->
      val unit = current.world.units.firstOrNull { it.id == unitId }
      val nextSelected = if (unit != null && !unit.isEnemy) unit.id else current.selectedUnitId
      current.copy(
        inspectedUnitId = unitId,
        selectedUnitId = nextSelected,
        gunsmithDollId = nextSelected ?: current.gunsmithDollId,
        allUnitsSelected = if (unit != null && !unit.isEnemy) false else current.allUnitsSelected,
      )
    }
  }

  fun closeCharacterShowcase() {
    _uiState.update { it.copy(inspectedUnitId = null) }
  }

  fun onUnitDirectTapped(unitId: String) {
    val state = _uiState.value
    val unit = state.world.units.firstOrNull { it.id == unitId && it.isAlive } ?: return
    if (state.activeMode == GrayboxMode.HEX_EDITOR) {
      onHexOrWorldTapped(unit.currentHex, unit.worldX, unit.worldZ)
      return
    }
    if (unit.isEnemy || (!state.allUnitsSelected && state.selectedUnitId == unit.id)) {
      openCharacterShowcase(unit.id)
    } else {
      _uiState.update {
        it.copy(
          selectedUnitId = unit.id,
          allUnitsSelected = false,
          gunsmithDollId = unit.id,
          lastTappedHex = unit.currentHex,
          statusToast = "${unit.codename} 선택됨 · 한 번 더 터치하면 3D 크게 회전 감상",
        )
      }
    }
  }

  fun triggerUnitSkill(unitId: String) {
    _uiState.update { state ->
      state.copy(world = GrayboxSimulationEngine.triggerUnitSkill(state.world, unitId))
    }
  }

  fun onHexOrWorldTapped(coord: HexCoord, worldX: Float, worldZ: Float) {
    val state = _uiState.value
    if (!state.world.hexCells.containsKey(coord)) return

    if (state.activeMode == GrayboxMode.HEX_EDITOR) {
      applyEditorBrush(coord)
      return
    }

    val tappedFriendly =
      state.world.units.firstOrNull {
        !it.isEnemy && it.isAlive && GrayboxSimulationEngine.distXZ(it.worldX, it.worldZ, worldX, worldZ) < 0.52f
      }
    if (tappedFriendly != null) {
      _uiState.update {
        it.copy(selectedUnitId = tappedFriendly.id, allUnitsSelected = false, lastTappedHex = coord)
      }
      return
    }

    if (state.isDeploymentPhase) {
      val targetCell = state.world.hexCells[coord] ?: return
      if (targetCell.tag != com.example.domain.HexTag.PLAYER_SPAWN) {
        _uiState.update {
          it.copy(lastTappedHex = coord, statusToast = "파란색 배치 타일을 터치해 위치를 스왑하거나 작전을 시작하세요")
        }
        return
      }
      val selId = state.selectedUnitId ?: return
      val (cx, cz) = HexCoord.hexToWorldXZ(coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
      _uiState.update { current ->
        val units = current.world.units.toMutableList()
        val selIdx = units.indexOfFirst { it.id == selId }
        if (selIdx < 0) return@update current
        val sel = units[selIdx]
        val occupantIdx = units.indexOfFirst { !it.isEnemy && it.id != selId && it.currentHex == coord }
        if (occupantIdx >= 0) {
          val occ = units[occupantIdx]
          units[occupantIdx] =
            occ.copy(
              worldX = sel.worldX,
              worldZ = sel.worldZ,
              targetX = sel.worldX,
              targetZ = sel.worldZ,
              currentHex = sel.currentHex,
              currentElevation = sel.currentElevation,
            )
        }
        units[selIdx] =
          sel.copy(
            worldX = cx,
            worldZ = cz,
            targetX = cx,
            targetZ = cz,
            currentHex = coord,
            currentElevation = targetCell.elevation,
          )
        current.copy(
          world = current.world.copy(units = units),
          lastTappedHex = coord,
          statusToast = "${sel.codename} 배치 완료 (${coord.q}, ${coord.r})",
        )
      }
      return
    }

    val (hexCenterX, hexCenterZ) = HexCoord.hexToWorldXZ(coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
    val destX = if (state.allUnitsSelected) hexCenterX else worldX
    val destZ = if (state.allUnitsSelected) hexCenterZ else worldZ

    _uiState.update { current ->
      val updatedUnits =
        current.world.units.mapIndexed { idx, u ->
          val shouldMove =
            !u.isEnemy && u.isAlive && (current.allUnitsSelected || u.id == current.selectedUnitId)
          if (!shouldMove) {
            u
          } else if (current.allUnitsSelected) {
            val offsetAngle = idx * 1.047f
            val ox = destX + kotlin.math.cos(offsetAngle) * 0.65f
            val oz = destZ + kotlin.math.sin(offsetAngle) * 0.65f
            val clampedHex = HexCoord.worldXZToHex(ox, oz, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
            if (current.world.hexCells[clampedHex]?.walkable == true) {
              u.copy(targetX = ox, targetZ = oz)
            } else {
              u.copy(targetX = hexCenterX, targetZ = hexCenterZ)
            }
          } else {
            u.copy(targetX = destX, targetZ = destZ)
          }
        }
      current.copy(
        world = current.world.copy(units = updatedUnits),
        lastTappedHex = coord,
      )
    }
  }

  private fun applyEditorBrush(coord: HexCoord) {
    _uiState.update { state ->
      val cells = state.world.hexCells.toMutableMap()
      val existing = cells[coord] ?: return@update state
      var containers = state.world.lootContainers

      when (state.editorBrush) {
        EditorBrush.TIER_0 -> cells[coord] = existing.copy(elevation = ElevationTier.TIER_0)
        EditorBrush.TIER_1 -> cells[coord] = existing.copy(elevation = ElevationTier.TIER_1)
        EditorBrush.TIER_2 -> cells[coord] = existing.copy(elevation = ElevationTier.TIER_2)
        EditorBrush.HALF_COVER -> {
          val nextEdges = existing.edges.toMutableList()
          nextEdges[1] = CoverType.HALF
          nextEdges[2] = CoverType.HALF
          cells[coord] = existing.copy(edges = nextEdges)
        }
        EditorBrush.FULL_COVER -> {
          val nextEdges = existing.edges.toMutableList()
          nextEdges[1] = CoverType.FULL
          nextEdges[2] = CoverType.FULL
          cells[coord] = existing.copy(edges = nextEdges)
        }
        EditorBrush.CLEAR_COVER -> {
          cells[coord] = existing.copy(edges = List(6) { CoverType.NONE })
        }
        EditorBrush.ADD_CRATE -> {
          if (containers.none { it.coord == coord }) {
            containers =
              containers +
                LootContainerNode(
                  id = "crate_custom_${coord.q}_${coord.r}",
                  coord = coord,
                  label = "Field Supply Crate",
                  items =
                    listOf(
                      GrayboxCatalog.itemById("mod_holo"),
                      GrayboxCatalog.itemById("barter_core"),
                    ),
                )
          }
        }
      }

      state.copy(
        world = state.world.copy(hexCells = cells, lootContainers = containers),
        lastTappedHex = coord,
        statusToast = "Painted ${state.editorBrush.label} at (${coord.q}, ${coord.r})",
      )
    }
  }

  fun takeLootItem(containerId: String, item: EquipmentItem, toSecureCase: Boolean) {
    _uiState.update { state ->
      val containers = state.world.lootContainers.toMutableList()
      val cIdx = containers.indexOfFirst { it.id == containerId }
      if (cIdx < 0) return@update state
      val container = containers[cIdx]
      if (!container.items.contains(item)) return@update state

      if (toSecureCase) {
        val pos = LootGridPlacementUseCase.findFirstFit(state.secureCaseItems, 2, 2, item)
        if (pos == null) {
          return@update state.copy(statusToast = "2x2 보안 케이스가 가득 찼습니다!")
        }
        val placed = PlacedGridItem("loot_${lootInstanceSeq++}", item, pos.first, pos.second)
        containers[cIdx] = container.copy(items = container.items - item)
        state.copy(
          world = state.world.copy(lootContainers = containers),
          secureCaseItems = state.secureCaseItems + placed,
          statusToast = "${item.name} — 2x2 보안 케이스 확보",
        )
      } else {
        val pos =
          LootGridPlacementUseCase.findFirstFit(
            state.backpackItems,
            state.backpackCols,
            state.backpackRows,
            item,
          )
        if (pos == null) {
          return@update state.copy(statusToast = "작전 배낭이 가득 찼습니다! 2x2 케이스를 활용하세요")
        }
        val placed = PlacedGridItem("loot_${lootInstanceSeq++}", item, pos.first, pos.second)
        containers[cIdx] = container.copy(items = container.items - item)
        state.copy(
          world = state.world.copy(lootContainers = containers),
          backpackItems = state.backpackItems + placed,
          statusToast = "${item.name} (${item.gridW}x${item.gridH}) 배낭 적재",
        )
      }
    }
  }

  fun closeLootModal() {
    _uiState.update { it.copy(activeLootModalId = null, statusToast = null) }
  }

  fun selectGunsmithDoll(dollId: String) {
    _uiState.update { it.copy(gunsmithDollId = dollId) }
  }

  fun equipItemFromStash(dollId: String, item: EquipmentItem) {
    _uiState.update { state ->
      val unitIdx = state.world.units.indexOfFirst { it.id == dollId && !it.isEnemy }
      val profIdx = state.profiles.indexOfFirst { it.id == dollId }
      if (unitIdx < 0 || profIdx < 0) return@update state

      val profile = state.profiles[profIdx]
      val unit = state.world.units[unitIdx]
      var updatedLoadout = unit.loadout
      var displaced: EquipmentItem? = null

      if (item.category == ItemCategory.GEAR && item.gearSlot != null) {
        displaced = updatedLoadout.gear[item.gearSlot]
        val newGear = updatedLoadout.gear.toMutableMap().apply { put(item.gearSlot, item) }
        updatedLoadout = updatedLoadout.copy(gear = newGear)
      } else if (item.category == ItemCategory.WEAPON_MOD && item.modSlot != null) {
        displaced = updatedLoadout.mods[item.modSlot]
        val newMods = updatedLoadout.mods.toMutableMap().apply { put(item.modSlot, item) }
        updatedLoadout = updatedLoadout.copy(mods = newMods)
      } else {
        return@update state
      }

      val newEffective = ComputeTDollStatsUseCase.compute(profile.baseStats, updatedLoadout)
      val hpRatio = unit.hp.toFloat() / unit.effectiveStats.maxHp.coerceAtLeast(1)
      val updatedUnit =
        unit.copy(
          loadout = updatedLoadout,
          effectiveStats = newEffective,
          hp = (newEffective.maxHp * hpRatio).toInt().coerceIn(1, newEffective.maxHp),
        )

      val newUnits = state.world.units.toMutableList().apply { set(unitIdx, updatedUnit) }
      val newProfiles =
        state.profiles.toMutableList().apply {
          set(profIdx, profile.copy(defaultLoadout = updatedLoadout))
        }
      val newStash = state.stashItems.toMutableList()
      newStash.remove(item)
      if (displaced != null) {
        newStash.add(displaced)
      }

      state.copy(
        world = state.world.copy(units = newUnits),
        profiles = newProfiles,
        stashItems = newStash,
        statusToast = "${profile.codename}에 ${item.name} 장착 완료",
      )
    }
  }

  fun unequipGearSlot(dollId: String, slot: GearSlot) {
    _uiState.update { state ->
      val unitIdx = state.world.units.indexOfFirst { it.id == dollId && !it.isEnemy }
      val profIdx = state.profiles.indexOfFirst { it.id == dollId }
      if (unitIdx < 0 || profIdx < 0) return@update state
      val profile = state.profiles[profIdx]
      val unit = state.world.units[unitIdx]
      val removed = unit.loadout.gear[slot] ?: return@update state

      val newGear = unit.loadout.gear.toMutableMap().apply { remove(slot) }
      val updatedLoadout = unit.loadout.copy(gear = newGear)
      val newEffective = ComputeTDollStatsUseCase.compute(profile.baseStats, updatedLoadout)
      val updatedUnit =
        unit.copy(
          loadout = updatedLoadout,
          effectiveStats = newEffective,
          hp = unit.hp.coerceAtMost(newEffective.maxHp),
        )
      state.copy(
        world = state.world.copy(units = state.world.units.toMutableList().apply { set(unitIdx, updatedUnit) }),
        profiles = state.profiles.toMutableList().apply { set(profIdx, profile.copy(defaultLoadout = updatedLoadout)) },
        stashItems = state.stashItems + removed,
        statusToast = "${removed.name} 창고로 이동",
      )
    }
  }

  fun unequipWeaponMod(dollId: String, slot: WeaponModSlot) {
    _uiState.update { state ->
      val unitIdx = state.world.units.indexOfFirst { it.id == dollId && !it.isEnemy }
      val profIdx = state.profiles.indexOfFirst { it.id == dollId }
      if (unitIdx < 0 || profIdx < 0) return@update state
      val profile = state.profiles[profIdx]
      val unit = state.world.units[unitIdx]
      val removed = unit.loadout.mods[slot] ?: return@update state

      val newMods = unit.loadout.mods.toMutableMap().apply { remove(slot) }
      val updatedLoadout = unit.loadout.copy(mods = newMods)
      val newEffective = ComputeTDollStatsUseCase.compute(profile.baseStats, updatedLoadout)
      val updatedUnit = unit.copy(loadout = updatedLoadout, effectiveStats = newEffective)
      state.copy(
        world = state.world.copy(units = state.world.units.toMutableList().apply { set(unitIdx, updatedUnit) }),
        profiles = state.profiles.toMutableList().apply { set(profIdx, profile.copy(defaultLoadout = updatedLoadout)) },
        stashItems = state.stashItems + removed,
        statusToast = "${removed.name} 분리 완료",
      )
    }
  }

  // --- Stash QoL & Presets (UI-08, UI-09, UI-11) ---
  fun setStashFilter(category: ItemCategory?) {
    _uiState.update { it.copy(stashFilterCategory = category) }
  }

  fun setStashSearch(query: String) {
    _uiState.update { it.copy(stashSearchQuery = query) }
  }

  fun autoSortStash() {
    _uiState.update { state ->
      val sorted =
        state.stashItems.sortedWith(
          compareBy<EquipmentItem> { it.category.ordinal }
            .thenByDescending { it.gridW * it.gridH }
            .thenByDescending { it.barterValue },
        )
      state.copy(stashItems = sorted, statusToast = "창고 자동 정렬 완료 (${sorted.size}개)")
    }
  }

  fun applyPresetOrBuyMissing(presetId: String) {
    val preset = _uiState.value.loadoutPresets.firstOrNull { it.id == presetId } ?: return
    _uiState.update { state ->
      var currentStash = state.stashItems.toMutableList()
      var rubles = state.rubles
      val dollId = state.gunsmithDollId
      val unitIdx = state.world.units.indexOfFirst { it.id == dollId && !it.isEnemy }
      val profIdx = state.profiles.indexOfFirst { it.id == dollId }
      if (unitIdx < 0 || profIdx < 0) return@update state
      val profile = state.profiles[profIdx]
      val unit = state.world.units[unitIdx]

      // Return current equipped gear/mods to stash first
      currentStash.addAll(unit.loadout.gear.values)
      currentStash.addAll(unit.loadout.mods.values)

      val nextGear = mutableMapOf<GearSlot, EquipmentItem>()
      val nextMods = mutableMapOf<WeaponModSlot, EquipmentItem>()
      var boughtCost = 0

      for ((slot, itemId) in preset.gearIds) {
        val inStash = currentStash.firstOrNull { it.id == itemId }
        if (inStash != null) {
          currentStash.remove(inStash)
          nextGear[slot] = inStash
        } else {
          val catalogItem = GrayboxCatalog.itemById(itemId)
          if (rubles >= catalogItem.barterValue) {
            rubles -= catalogItem.barterValue
            boughtCost += catalogItem.barterValue
            nextGear[slot] = catalogItem
          }
        }
      }
      for ((slot, itemId) in preset.modIds) {
        val inStash = currentStash.firstOrNull { it.id == itemId }
        if (inStash != null) {
          currentStash.remove(inStash)
          nextMods[slot] = inStash
        } else {
          val catalogItem = GrayboxCatalog.itemById(itemId)
          if (rubles >= catalogItem.barterValue) {
            rubles -= catalogItem.barterValue
            boughtCost += catalogItem.barterValue
            nextMods[slot] = catalogItem
          }
        }
      }

      val nextLoadout = unit.loadout.copy(gear = nextGear, mods = nextMods)
      val nextStats = ComputeTDollStatsUseCase.compute(profile.baseStats, nextLoadout)
      val nextUnit = unit.copy(loadout = nextLoadout, effectiveStats = nextStats, hp = nextStats.maxHp)

      state.copy(
        world = state.world.copy(units = state.world.units.toMutableList().apply { set(unitIdx, nextUnit) }),
        profiles = state.profiles.toMutableList().apply { set(profIdx, profile.copy(defaultLoadout = nextLoadout)) },
        stashItems = currentStash,
        rubles = rubles,
        selectedPresetId = presetId,
        statusToast =
          if (boughtCost > 0) "프리셋 적용 완료 (미보유 파츠 ₽ $boughtCost 자동 구매)" else "프리셋 '${preset.name}' 적용 완료",
      )
    }
  }

  fun saveCurrentAsPreset() {
    _uiState.update { state ->
      val unit = state.world.units.firstOrNull { it.id == state.gunsmithDollId && !it.isEnemy } ?: return@update state
      val newPreset =
        LoadoutPreset(
          id = "preset_${System.currentTimeMillis()}",
          name = "${unit.codename.substringAfter("'").removeSuffix("'")} 커스텀",
          dollId = unit.id,
          gearIds = unit.loadout.gear.mapValues { it.value.id },
          modIds = unit.loadout.mods.mapValues { it.value.id },
        )
      state.copy(
        loadoutPresets = state.loadoutPresets + newPreset,
        selectedPresetId = newPreset.id,
        statusToast = "현재 세팅이 프리셋으로 저장되었습니다.",
      )
    }
  }

  // --- Economy, Requisition & Base (UI-12A/B/C) ---
  fun jumpToMarketLinkedSearch(itemNameOrTag: String) {
    _uiState.update {
      it.copy(
        marketSearchQuery = itemNameOrTag,
        currentScreen = AppScreen.TRADING_POST,
        screenHistory = it.screenHistory + it.currentScreen,
        statusToast = "교역소 연관 검색: $itemNameOrTag",
      )
    }
  }

  fun setMarketSearchQuery(query: String) {
    _uiState.update { it.copy(marketSearchQuery = query) }
  }

  fun toggleMarketExcludeBarter() {
    _uiState.update { it.copy(marketExcludeBarter = !it.marketExcludeBarter) }
  }

  fun buyMarketListing(listing: MarketListing) {
    _uiState.update { state ->
      if (listing.isBarterOnly) {
        val tech = state.stashItems.firstOrNull { it.category == ItemCategory.BARTER_TECH }
        if (tech == null) {
          return@update state.copy(statusToast = "물물교환용 기술 부품(CORE/CELL)이 창고에 없습니다.")
        }
        val nextStash = state.stashItems.toMutableList().apply { remove(tech); add(listing.item) }
        return@update state.copy(stashItems = nextStash, statusToast = "${tech.shortTag} 교환으로 ${listing.item.name} 획득!")
      }
      if (state.rubles < listing.priceRubles) {
        return@update state.copy(statusToast = "루블(₽ ${listing.priceRubles})이 부족합니다.")
      }
      state.copy(
        rubles = state.rubles - listing.priceRubles,
        stashItems = state.stashItems + listing.item,
        statusToast = "${listing.item.name} 구매 완료 (-₽ ${listing.priceRubles})",
      )
    }
  }

  fun sellStashItemToTrader(item: EquipmentItem) {
    _uiState.update { state ->
      val nextStash = state.stashItems.toMutableList()
      if (!nextStash.remove(item)) return@update state
      state.copy(
        stashItems = nextStash,
        rubles = state.rubles + item.barterValue,
        statusToast = "${item.name} 판매 (+₽ ${item.barterValue})",
      )
    }
  }

  fun claimInboxItem(claim: ClaimItem) {
    _uiState.update { state ->
      val nextClaims = state.claimsInbox - claim
      val nextStash = if (claim.item != null) state.stashItems + claim.item else state.stashItems
      state.copy(
        claimsInbox = nextClaims,
        stashItems = nextStash,
        rubles = state.rubles + claim.rublesAmount,
        statusToast = "수령 완료: ${claim.sourceLabel}",
      )
    }
  }

  fun toggleFacilityPower(facilityId: String) {
    _uiState.update { state ->
      val updated =
        state.hideoutFacilities.map { fac ->
          if (fac.id == facilityId) fac.copy(isPowered = !fac.isPowered) else fac
        }
      state.copy(hideoutFacilities = updated)
    }
  }

  fun claimHideoutFacilityOutput(facilityId: String) {
    _uiState.update { state ->
      val fac = state.hideoutFacilities.firstOrNull { it.id == facilityId } ?: return@update state
      if (!fac.readyToClaim) return@update state
      val item = fac.rewardItemId?.let { GrayboxCatalog.itemById(it) }
      val updated =
        state.hideoutFacilities.map {
          if (it.id == facilityId) it.copy(readyToClaim = false, progress = 0.25f, craftTitle = "신규 생산 대기 중") else it
        }
      state.copy(
        hideoutFacilities = updated,
        rubles = state.rubles + fac.rewardRubles,
        stashItems = if (item != null) state.stashItems + item else state.stashItems,
        statusToast = "${fac.nameKo} 산출물 수령 완료!",
      )
    }
  }

  fun enterShootingRangeFromBase() {
    val freshWorld = GrayboxCatalog.createGrayboxWorld(_uiState.value.profiles)
    _uiState.update {
      it.copy(
        world = freshWorld,
        isShootingRangeActive = true,
        isDeploymentPhase = false,
        activeMode = GrayboxMode.COMBAT,
        timeScale = 1.0f,
        statusToast = "3D 사격 훈련장 가동 — 장착된 파츠/AP 탄도 성능 테스트",
      )
    }
  }

  fun pullRequisition(bannerId: String, count: Int) {
    val banner = HubCatalog.requisitionBanners.firstOrNull { it.id == bannerId } ?: return
    val totalCost = banner.costRubles * count
    _uiState.update { state ->
      if (state.rubles < totalCost) {
        return@update state.copy(statusToast = "발주 비용(₽ $totalCost)이 부족합니다.")
      }
      val nextPity = (state.requisitionPityCount + count) % 80
      val pool = GrayboxCatalog.gearAndModCatalog
      val drops = List(count) { idx -> pool[(state.requisitionPityCount + idx) % pool.size] }
      val highlight = drops.maxByOrNull { it.barterValue } ?: drops.first()
      state.copy(
        rubles = state.rubles - totalCost,
        stashItems = state.stashItems + drops,
        requisitionPityCount = nextPity,
        lastRequisitionDropText = "${count}회 발주 완료: ${highlight.name} 포함 ${drops.size}종 창고 지급!",
      )
    }
  }

  fun toggleRequisitionSkipAnim() {
    _uiState.update { it.copy(requisitionSkipAnimation = !it.requisitionSkipAnimation) }
  }

  // --- Combat Commands ---
  fun engageCombat() {
    _uiState.update {
      it.copy(
        isDeploymentPhase = false,
        timeScale = 1.0f,
        statusToast = "작전 개시 — 이동 및 6면 엄폐를 활용하세요!",
      )
    }
  }

  private fun issueMoveOrder(coord: HexCoord, worldX: Float, worldZ: Float) {
    val (hexCenterX, hexCenterZ) = HexCoord.hexToWorldXZ(coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
    _uiState.update { current ->
      val destX = if (current.allUnitsSelected) hexCenterX else worldX
      val destZ = if (current.allUnitsSelected) hexCenterZ else worldZ
      val updatedUnits =
        current.world.units.mapIndexed { idx, u ->
          val shouldMove =
            !u.isEnemy && u.isAlive && (current.allUnitsSelected || u.id == current.selectedUnitId)
          if (!shouldMove) {
            u
          } else if (current.allUnitsSelected) {
            val offsetAngle = idx * 1.047f
            val ox = destX + kotlin.math.cos(offsetAngle) * 0.65f
            val oz = destZ + kotlin.math.sin(offsetAngle) * 0.65f
            val clampedHex = HexCoord.worldXZToHex(ox, oz, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
            if (current.world.hexCells[clampedHex]?.walkable == true) {
              u.copy(targetX = ox, targetZ = oz)
            } else {
              u.copy(targetX = hexCenterX, targetZ = hexCenterZ)
            }
          } else {
            u.copy(targetX = destX, targetZ = destZ)
          }
        }
      current.copy(
        world = current.world.copy(units = updatedUnits),
        lastTappedHex = coord,
      )
    }
  }

  fun issueQuickOrderNearestCover() {
    val state = _uiState.value
    if (state.isDeploymentPhase) return
    val targetId = state.selectedUnitId ?: return
    val unit = state.world.units.firstOrNull { it.id == targetId && it.isAlive } ?: return
    val coverHex =
      state.world.hexCells.values
        .filter { cell -> cell.walkable && cell.edges.any { it != CoverType.NONE } }
        .minByOrNull { cell -> cell.coord.distanceTo(unit.currentHex) }
        ?: return
    val (wx, wz) = HexCoord.hexToWorldXZ(coverHex.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
    issueMoveOrder(coverHex.coord, wx, wz)
  }

  fun issueQuickOrderNearestLoot() {
    val state = _uiState.value
    if (state.isDeploymentPhase) return
    val targetId = state.selectedUnitId ?: return
    val unit = state.world.units.firstOrNull { it.id == targetId && it.isAlive } ?: return
    val crate =
      state.world.lootContainers
        .filter { it.status != ContainerStatus.LOOTED }
        .minByOrNull { it.coord.distanceTo(unit.currentHex) }
        ?: return
    val (wx, wz) = HexCoord.hexToWorldXZ(crate.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
    issueMoveOrder(crate.coord, wx, wz)
  }

  fun issueQuickOrderExtract() {
    val state = _uiState.value
    if (state.isDeploymentPhase) return
    val extractCell =
      state.world.hexCells.values.firstOrNull { it.tag == com.example.domain.HexTag.EXTRACTION } ?: return
    val (wx, wz) = HexCoord.hexToWorldXZ(extractCell.coord, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
    _uiState.update { it.copy(allUnitsSelected = true) }
    issueMoveOrder(extractCell.coord, wx, wz)
  }

  fun lootAllRemaining(containerId: String) {
    val container = _uiState.value.world.lootContainers.firstOrNull { it.id == containerId } ?: return
    for (item in container.items) {
      val s = _uiState.value
      val bpFit = LootGridPlacementUseCase.findFirstFit(s.backpackItems, s.backpackCols, s.backpackRows, item)
      if (bpFit != null) {
        takeLootItem(containerId, item, toSecureCase = false)
      } else {
        takeLootItem(containerId, item, toSecureCase = true)
      }
    }
  }

  fun bankExtractedLootToStash() {
    _uiState.update { state ->
      val recovered = (state.backpackItems + state.secureCaseItems).map { it.item }
      val nextStash = state.stashItems + recovered
      val freshWorld = GrayboxCatalog.createGrayboxWorld(state.profiles)
      state.copy(
        world = freshWorld,
        isDeploymentPhase = true,
        stashItems = nextStash,
        rubles = state.rubles + state.lastEarnedRubles,
        backpackItems = emptyList(),
        secureCaseItems = emptyList(),
        activeLootModalId = null,
        currentScreen = AppScreen.COMBAT_ARENA,
        statusToast = "창고에 ${recovered.size}개 이관 및 ₽ ${state.lastEarnedRubles} 정산 완료!",
      )
    }
  }

  fun bankExtractedLootAndExitTo(targetScreen: AppScreen) {
    _uiState.update { state ->
      val recovered = (state.backpackItems + state.secureCaseItems).map { it.item }
      val freshWorld = GrayboxCatalog.createGrayboxWorld(state.profiles)
      state.copy(
        world = freshWorld,
        isDeploymentPhase = true,
        stashItems = state.stashItems + recovered,
        rubles = state.rubles + state.lastEarnedRubles,
        backpackItems = emptyList(),
        secureCaseItems = emptyList(),
        activeLootModalId = null,
        currentScreen = targetScreen,
        activeMode = if (targetScreen == AppScreen.ARMORY_REFITTING) GrayboxMode.GUNSMITH else GrayboxMode.COMBAT,
        statusToast = "전리품 ${recovered.size}개 창고 이관 완료!",
      )
    }
  }

  fun resetGraybox() {
    _uiState.update { state ->
      val freshWorld = GrayboxCatalog.createGrayboxWorld(state.profiles)
      state.copy(
        world = freshWorld,
        isDeploymentPhase = true,
        timeScale = 1.0f,
        activeLootModalId = null,
        backpackItems = GrayboxCatalog.initialBackpack(),
        secureCaseItems = emptyList(),
        currentScreen = AppScreen.COMBAT_ARENA,
        statusToast = "작전 배치 초기화",
      )
    }
  }

  fun clearToast() {
    _uiState.update { it.copy(statusToast = null) }
  }
}
