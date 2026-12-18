package com.example.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GrayboxCatalog
import com.example.domain.ComputeTDollStatsUseCase
import com.example.domain.ContainerStatus
import com.example.domain.CoverType
import com.example.domain.ElevationTier
import com.example.domain.EquipmentItem
import com.example.domain.GrayboxSimWorld
import com.example.domain.GrayboxSimulationEngine
import com.example.domain.HexCoord
import com.example.domain.ItemCategory
import com.example.domain.LootContainerNode
import com.example.domain.LootGridPlacementUseCase
import com.example.domain.PlacedGridItem
import com.example.domain.TDollProfile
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
) {
  val backpackCols: Int
    get() {
      val hasRaidPack =
        world.units.any { !it.isEnemy && it.loadout.gear.values.any { g -> g.extraBagCols > 0 } }
      return if (hasRaidPack) 5 else 4
    }

  val backpackRows: Int = 4
}

class GrayboxViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(GrayboxUiState())
  val uiState: StateFlow<GrayboxUiState> = _uiState.asStateFlow()

  private var lootInstanceSeq = 100

  init {
    startSimulationLoop()
  }

  private fun startSimulationLoop() {
    viewModelScope.launch {
      val fixedStepSec = 0.033f
      while (isActive) {
        delay(33L)
        val snap = _uiState.value
        if (
          !snap.isDeploymentPhase &&
            snap.activeMode != GrayboxMode.GUNSMITH &&
            snap.timeScale > 0f &&
            snap.activeLootModalId == null &&
            snap.inspectedUnitId == null
        ) {
          val dt = fixedStepSec * snap.timeScale
          val nextWorld = GrayboxSimulationEngine.step(snap.world, dt)
          val newlyOpened = nextWorld.newlyOpenedContainerId
          _uiState.update { current ->
            current.copy(
              world = nextWorld,
              simTicks = current.simTicks + 1,
              activeLootModalId = newlyOpened ?: current.activeLootModalId,
              timeScale = if (newlyOpened != null) 0.25f else current.timeScale,
            )
          }
        }
      }
    }
  }

  fun setMode(mode: GrayboxMode) {
    _uiState.update { it.copy(activeMode = mode, statusToast = null) }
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

    // Combat Mode: Check if user tapped directly on a friendly T-Doll first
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
          it.copy(lastTappedHex = coord, statusToast = "Tap a blue spawn hex to reposition or tap ENGAGE")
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
          statusToast = "Deployed ${sel.codename} at (${coord.q}, ${coord.r})",
        )
      }
      return
    }

    // Check if tapped an already-looted or unsearched crate while wanting to open/move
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
          return@update state.copy(statusToast = "2x2 Secure Case is full!")
        }
        val placed = PlacedGridItem("loot_${lootInstanceSeq++}", item, pos.first, pos.second)
        containers[cIdx] = container.copy(items = container.items - item)
        state.copy(
          world = state.world.copy(lootContainers = containers),
          secureCaseItems = state.secureCaseItems + placed,
          statusToast = "Secured ${item.name} in 2x2 Case",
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
          return@update state.copy(statusToast = "Raid Backpack full! Try 2x2 Secure Case")
        }
        val placed = PlacedGridItem("loot_${lootInstanceSeq++}", item, pos.first, pos.second)
        containers[cIdx] = container.copy(items = container.items - item)
        state.copy(
          world = state.world.copy(lootContainers = containers),
          backpackItems = state.backpackItems + placed,
          statusToast = "Packed ${item.name} (${item.gridW}x${item.gridH})",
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
        statusToast = "Equipped ${item.name} on ${profile.codename}",
      )
    }
  }

  fun unequipGearSlot(dollId: String, slot: com.example.domain.GearSlot) {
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
        statusToast = "Moved ${removed.name} to Base Stash",
      )
    }
  }

  fun unequipWeaponMod(dollId: String, slot: com.example.domain.WeaponModSlot) {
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
        statusToast = "Detached ${removed.name} to Base Stash",
      )
    }
  }

  fun engageCombat() {
    _uiState.update {
      it.copy(
        isDeploymentPhase = false,
        timeScale = 1.0f,
        statusToast = "Raid Engaged — Move & Cover!",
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
        backpackItems = emptyList(),
        secureCaseItems = emptyList(),
        activeLootModalId = null,
        statusToast = "Banked ${recovered.size} extracted items to Base Stash!",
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
        statusToast = "Deployment Reset",
      )
    }
  }

  fun clearToast() {
    _uiState.update { it.copy(statusToast = null) }
  }
}
