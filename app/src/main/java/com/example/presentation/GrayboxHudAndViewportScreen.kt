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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.filled.Star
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
import com.example.domain.ContainerStatus
import com.example.domain.CoverType
import com.example.domain.EquipmentItem
import com.example.domain.LootContainerNode
import com.example.domain.UnitRuntimeState
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MintTeal
import com.example.ui.theme.SkyCerulean
import com.example.ui.theme.TacticalInk
import com.example.ui.theme.TacticalMuted
import com.example.ui.theme.WarmMarigold
import com.example.ui.theme.WarmMarigoldBright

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
        state.activeMode != GrayboxMode.COMBAT,
  ) {
    when {
      state.inspectedUnitId != null -> viewModel.closeCharacterShowcase()
      state.isFullscreenMaximized -> viewModel.setFullscreenMaximized(false)
      state.activeLootModalId != null -> viewModel.closeLootModal()
      state.activeMode != GrayboxMode.COMBAT -> viewModel.setMode(GrayboxMode.COMBAT)
    }
  }

  Scaffold(
    contentWindowInsets = if (isImmersive) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      when (state.activeMode) {
        GrayboxMode.GUNSMITH -> {
          GunsmithAndStashScreen(
            state = state,
            onSelectMode = viewModel::setMode,
            onSelectDoll = viewModel::selectGunsmithDoll,
            onEquipFromStash = viewModel::equipItemFromStash,
            onUnequipGear = viewModel::unequipGearSlot,
            onUnequipMod = viewModel::unequipWeaponMod,
            onInspectDoll = viewModel::openCharacterShowcase,
            onToggleMaximize = viewModel::toggleFullscreenMaximized,
          )
        }
        GrayboxMode.COMBAT, GrayboxMode.HEX_EDITOR -> {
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
            // Maximized Fullscreen Floating Pill Controls (unobstructed 100% emulator viewport)
            Row(
              modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                color = Color.White.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
                shadowElevation = 4.dp,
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
                  Icon(Icons.Filled.Visibility, contentDescription = null, tint = SkyCerulean, modifier = Modifier.size(16.dp))
                  Text("3D 감상", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TacticalInk)
                }
              }

              Surface(
                color = TacticalInk.copy(alpha = 0.88f),
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp),
                shadowElevation = 4.dp,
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
                  Icon(Icons.Filled.FullscreenExit, contentDescription = "Exit Fullscreen Maximize", modifier = Modifier.size(18.dp))
                  Text("HUD 복원", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
              }
            }
          } else {
            // Landscape Top Perimeter Bar (Mode Switcher + Mission Objective Ribbon + Time/Camera/Maximize Controls)
            Column(
              modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              LandscapeTopHudBar(
                state = state,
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
                  color = TacticalInk.copy(alpha = 0.88f),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                  Text(
                    text = state.statusToast.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                  )
                }
              }
            }

            if (state.activeMode == GrayboxMode.COMBAT) {
              // Left-Edge Vertical 6-Slot Squad Rail (Landscape Thumb Ergonomics)
              LandscapeLeftSquadRail(
                units = state.world.units.filter { !it.isEnemy },
                selectedUnitId = state.selectedUnitId,
                allSelected = state.allUnitsSelected,
                onSelectUnit = viewModel::selectUnit,
                onToggleAll = viewModel::toggleSelectAll,
                modifier =
                  Modifier.align(Alignment.BottomStart)
                    .padding(start = 10.dp, top = 66.dp, bottom = 10.dp)
                    .width(138.dp)
                    .fillMaxHeight(),
              )

              LandscapeRightCommandPanel(
                state = state,
                selectedDoll = selectedDoll,
                onEngage = viewModel::engageCombat,
                onTriggerSkill = { viewModel.triggerUnitSkill(selectedDoll.id) },
                onQuickCover = viewModel::issueQuickOrderNearestCover,
                onQuickLoot = viewModel::issueQuickOrderNearestLoot,
                onQuickExtract = viewModel::issueQuickOrderExtract,
                onOpenGunsmith = { viewModel.setMode(GrayboxMode.GUNSMITH) },
                onInspectDoll = { viewModel.openCharacterShowcase(selectedDoll.id) },
                modifier =
                  Modifier.align(Alignment.BottomEnd)
                    .padding(end = 10.dp, top = 66.dp, bottom = 10.dp)
                    .width(176.dp),
              )
            } else {
              // Hex Editor Brush Floating Bottom Palette
              HexBrushToolbar(
                selectedBrush = state.editorBrush,
                onSelectBrush = viewModel::setEditorBrush,
                onDone = { viewModel.setMode(GrayboxMode.COMBAT) },
                modifier =
                  Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
              )
            }
          }

          // Split-Pane Loot Search Modal
          val openedContainer =
            state.world.lootContainers.firstOrNull { it.id == state.activeLootModalId }
          if (openedContainer != null) {
            LootSearchSplitDialog(
              state = state,
              container = openedContainer,
              onTakeToBackpack = { item ->
                viewModel.takeLootItem(openedContainer.id, item, toSecureCase = false)
              },
              onTakeToSecure = { item ->
                viewModel.takeLootItem(openedContainer.id, item, toSecureCase = true)
              },
              onLootAll = { viewModel.lootAllRemaining(openedContainer.id) },
              onClose = viewModel::closeLootModal,
            )
          }

          // Post-Battle Extraction / Failure Debrief Modal
          val obj = state.world.objectives
          if (obj.isExtracted || obj.isMissionFailed) {
            MissionDebriefDialog(
              state = state,
              onBankAndRedeploy = viewModel::bankExtractedLootToStash,
              onRetry = viewModel::resetGraybox,
            )
          }
        }
      }

      // Full-screen Touch-Orbit 3D Character Inspection Studio
      val inspectedUnit =
        state.inspectedUnitId?.let { id -> state.world.units.firstOrNull { it.id == id } }
      if (inspectedUnit != null) {
        CharacterShowcaseOverlay(
          unit = inspectedUnit,
          allInspectableUnits = state.world.units.filter { it.isAlive },
          onSelectUnit = viewModel::openCharacterShowcase,
          onClose = viewModel::closeCharacterShowcase,
        )
      }
    }
  }
}

@Composable
private fun LandscapeTopHudBar(
  state: GrayboxUiState,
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
    color = Color.White.copy(alpha = 0.92f),
    shape = RoundedCornerShape(12.dp),
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Left: Mode Tabs
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ModeChip(
          label = "Combat",
          selected = state.activeMode == GrayboxMode.COMBAT,
          icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp)) },
          tag = "mode_combat_tab",
          onClick = { onSelectMode(GrayboxMode.COMBAT) },
        )
        ModeChip(
          label = "Hex Brush",
          selected = state.activeMode == GrayboxMode.HEX_EDITOR,
          icon = { Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(15.dp)) },
          tag = "mode_hex_editor_tab",
          onClick = { onSelectMode(GrayboxMode.HEX_EDITOR) },
        )
        ModeChip(
          label = "Gunsmith",
          selected = state.activeMode == GrayboxMode.GUNSMITH,
          icon = { Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(15.dp)) },
          tag = "mode_gunsmith_tab",
          onClick = { onSelectMode(GrayboxMode.GUNSMITH) },
        )
      }

      // Center: Compact Mission Objective Ribbon
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              if (state.isDeploymentPhase) "DEPLOYMENT: Tap blue hexes or ENGAGE" else obj.missionBanner,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = TacticalInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "KO ${obj.enemiesEliminated}/${obj.totalEnemies} · ${state.lastTappedHex?.let { "(${it.q},${it.r})" } ?: "(-,-)"} · ${state.cameraYawSteps * 90}°",
            style = MaterialTheme.typography.labelSmall,
            color = TacticalMuted,
            modifier = Modifier.padding(start = 6.dp),
          )
        }
        LinearProgressIndicator(
          progress = { (obj.captureProgress / obj.captureTargetSeconds).coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
          color = WarmMarigold,
          trackColor = Color(0xFFE2E8F0),
        )
      }

      // Right: Time Dilation & Camera Controls
      Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        TimeScalePill(
          label = "0x",
          active = state.timeScale == 0f,
          tag = "pause_toggle_button",
          onClick = { onSetTimeScale(if (state.timeScale == 0f) 1.0f else 0f) },
        )
        TimeScalePill(
          label = "0.25x",
          active = state.timeScale == 0.25f,
          tag = "slowmo_toggle_button",
          onClick = { onSetTimeScale(if (state.timeScale == 0.25f) 1.0f else 0.25f) },
        )
        IconButton(onClick = onRotateCamera, modifier = Modifier.testTag("rotate_camera_button")) {
          Icon(
            Icons.AutoMirrored.Filled.RotateRight,
            contentDescription = "Rotate Isometric Camera 90 degrees",
            tint = TacticalInk,
            modifier = Modifier.size(19.dp),
          )
        }
        IconButton(onClick = onZoomOut) {
          Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onZoomIn) {
          Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onToggleMaximize, modifier = Modifier.testTag("maximize_screen_button")) {
          Icon(
            Icons.Filled.Fullscreen,
            contentDescription = "Maximize Emulator Fullscreen",
            tint = SkyCerulean,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onReset, modifier = Modifier.testTag("reset_graybox_button")) {
          Icon(Icons.Filled.Refresh, contentDescription = "Reset Raid", tint = CoralRose, modifier = Modifier.size(19.dp))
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
  onSelectUnit: (String) -> Unit,
  onToggleAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
    Surface(
      color = if (allSelected) SkyCerulean else Color.White.copy(alpha = 0.92f),
      contentColor = if (allSelected) Color.White else TacticalInk,
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, if (allSelected) SkyCerulean else Color(0xFFCBD5E1)),
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("select_all_button")
          .clip(RoundedCornerShape(10.dp))
          .clickable(onClick = onToggleAll),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(
          text = if (allSelected) "ALL 6 ACTIVE" else "Select All (6)",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(5.dp),
      modifier = Modifier.weight(1f),
    ) {
      items(units, key = { it.id }) { unit ->
        val isSel = allSelected || unit.id == selectedUnitId
        val hpRatio = (unit.hp.toFloat() / unit.effectiveStats.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
        val cdReady = unit.skillCooldownRemaining <= 0.05f && unit.isAlive

        Surface(
          color =
            when {
              !unit.isAlive -> Color(0xFFE2E8F0)
              isSel -> Color(0xFFE0F2FE)
              else -> Color.White.copy(alpha = 0.92f)
            },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) SkyCerulean else Color(0xFFCBD5E1)),
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("doll_card_${unit.id}")
              .clip(RoundedCornerShape(10.dp))
              .clickable(enabled = unit.isAlive) { onSelectUnit(unit.id) },
        ) {
          Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(color = Color(unit.archetype.accentHex), shape = RoundedCornerShape(4.dp)) {
                  Text(
                    unit.archetype.code,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TacticalInk,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                  )
                }
                Text(
                  text = unit.codename.substringAfter("'").removeSuffix("'"),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = if (cdReady) "RDY" else "${unit.skillCooldownRemaining.toInt() + 1}s",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (cdReady) WarmMarigold else TacticalMuted,
              )
            }

            LinearProgressIndicator(
              progress = { hpRatio },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
              color = if (unit.isAlive) MintTeal else Color.Gray,
              trackColor = Color(0xFFE2E8F0),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = "${unit.hp}/${unit.effectiveStats.maxHp}",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalMuted,
              )
              if (unit.isCrouchedInCover && unit.activeCoverType != CoverType.NONE) {
                Text(
                  text = if (unit.activeCoverType == CoverType.FULL) "FULL CVR" else "HALF CVR",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MintTeal,
                )
              } else if (unit.isMoving) {
                Text("RUN", style = MaterialTheme.typography.labelSmall, color = SkyCerulean)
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
  onEngage: () -> Unit,
  onTriggerSkill: () -> Unit,
  onQuickCover: () -> Unit,
  onQuickLoot: () -> Unit,
  onQuickExtract: () -> Unit,
  onOpenGunsmith: () -> Unit,
  onInspectDoll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color.White.copy(alpha = 0.93f),
    shape = RoundedCornerShape(14.dp),
    shadowElevation = 4.dp,
    border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(10.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      if (state.isDeploymentPhase) {
        Text("Pre-Combat Briefing", style = MaterialTheme.typography.titleMedium, color = TacticalInk)
        Text(
          "• Secure Central Relay or eliminate hostiles\n• Tap any T-Doll twice to inspect & rotate in 3D",
          style = MaterialTheme.typography.labelSmall,
          color = TacticalMuted,
        )
        Button(
          onClick = onEngage,
          colors = ButtonDefaults.buttonColors(containerColor = MintTeal),
          modifier = Modifier.fillMaxWidth().testTag("engage_raid_button"),
        ) {
          Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("ENGAGE RAID", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onInspectDoll,
          modifier = Modifier.fillMaxWidth().testTag("inspect_selected_doll_button"),
        ) {
          Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("3D 크게 감상")
        }
        OutlinedButton(
          onClick = onOpenGunsmith,
          modifier = Modifier.fillMaxWidth().testTag("open_backpack_button"),
        ) {
          Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Mod Squad Gear")
        }
      } else {
        // Selected T-Doll Live Tactical Command Card
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = selectedDoll.codename,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "ARM ${selectedDoll.effectiveStats.armor} · AP ${selectedDoll.effectiveStats.ap}",
            style = MaterialTheme.typography.labelSmall,
            color = TacticalMuted,
          )
        }

        // Large Signature Cooldown Skill Trigger
        val cdReady = selectedDoll.skillCooldownRemaining <= 0.05f && selectedDoll.isAlive
        Button(
          onClick = onTriggerSkill,
          enabled = cdReady,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = WarmMarigold,
              disabledContainerColor = Color(0xFFE2E8F0),
            ),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
          modifier = Modifier.fillMaxWidth().testTag("skill_button_${selectedDoll.id}"),
        ) {
          Icon(Icons.Filled.FlashOn, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(4.dp))
          Text(
            text =
              if (cdReady) selectedDoll.skillName else "CD ${selectedDoll.skillCooldownRemaining.toInt() + 1}s",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        // Quick Tactical Orders Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          QuickOrderChip(
            label = "Cover",
            icon = { Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(14.dp)) },
            tag = "quick_cover_button",
            onClick = onQuickCover,
            modifier = Modifier.weight(1f),
          )
          QuickOrderChip(
            label = "Loot",
            icon = { Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(14.dp)) },
            tag = "quick_loot_button",
            onClick = onQuickLoot,
            modifier = Modifier.weight(1f),
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          QuickOrderChip(
            label = "Extract",
            icon = {
              Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(14.dp))
            },
            tag = "quick_extract_button",
            onClick = onQuickExtract,
            modifier = Modifier.weight(1f),
          )
          QuickOrderChip(
            label = "Pack(${state.backpackItems.size + state.secureCaseItems.size})",
            icon = { Icon(Icons.Filled.Backpack, contentDescription = null, modifier = Modifier.size(14.dp)) },
            tag = "open_backpack_button",
            onClick = onOpenGunsmith,
            modifier = Modifier.weight(1f),
          )
        }

        QuickOrderChip(
          label = "3D 크게 감상",
          icon = { Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(14.dp)) },
          tag = "inspect_selected_doll_button",
          onClick = onInspectDoll,
          modifier = Modifier.fillMaxWidth(),
        )
      }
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
    color = Color(0xFFF1F5F9),
    contentColor = TacticalInk,
    shape = RoundedCornerShape(8.dp),
    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .testTag(tag)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick),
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
  icon: @Composable () -> Unit,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = if (selected) SkyCerulean else Color(0xFFF1F5F9),
    contentColor = if (selected) Color.White else TacticalInk,
    shape = RoundedCornerShape(8.dp),
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .testTag(tag)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      icon()
      Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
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
    color = if (active) WarmMarigold else Color(0xFFF1F5F9),
    contentColor = if (active) Color.White else TacticalInk,
    shape = RoundedCornerShape(8.dp),
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .testTag(tag)
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Icon(
        if (label == "0x") Icons.Filled.Pause else Icons.Filled.SlowMotionVideo,
        contentDescription = null,
        modifier = Modifier.size(14.dp),
      )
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
    color = Color.White.copy(alpha = 0.94f),
    shape = RoundedCornerShape(14.dp),
    shadowElevation = 6.dp,
    border = BorderStroke(1.dp, Color(0xFFD8E3EE)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.weight(1f, fill = false),
      ) {
        items(EditorBrush.entries) { brush ->
          val selected = brush == selectedBrush
          Surface(
            color = if (selected) MintTeal else Color(0xFFF1F5F9),
            contentColor = if (selected) Color.White else TacticalInk,
            shape = RoundedCornerShape(9.dp),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .testTag("brush_${brush.name.lowercase()}")
                .clip(RoundedCornerShape(9.dp))
                .clickable { onSelectBrush(brush) },
          ) {
            Text(
              text = brush.label,
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            )
          }
        }
      }
      Button(onClick = onDone, colors = ButtonDefaults.buttonColors(containerColor = SkyCerulean)) {
        Text("Play Map")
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
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.50f)),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = Color.White),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(0.88f),
    ) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text("Container Search: ${container.label}", style = MaterialTheme.typography.titleMedium)
            Text(
              "Tactical 0.25x Slow-Mo active — Pack items or secure high-value mods in 2x2 Case",
              style = MaterialTheme.typography.labelSmall,
              color = TacticalMuted,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (container.items.isNotEmpty()) {
              FilledTonalButton(onClick = onLootAll, modifier = Modifier.testTag("loot_all_button")) {
                Text("Loot All")
              }
            }
            Button(onClick = onClose, modifier = Modifier.testTag("close_loot_modal_button")) {
              Text("Resume")
            }
          }
        }

        // Landscape Split-Pane: Container Items (Left) + Raid Backpack & 2x2 Secure Case (Right)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Found Items", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            if (container.items.isEmpty()) {
              Surface(color = Color(0xFFF8FAFC), shape = RoundedCornerShape(8.dp)) {
                Text(
                  "Container empty.",
                  style = MaterialTheme.typography.labelMedium,
                  color = TacticalMuted,
                  modifier = Modifier.padding(12.dp),
                )
              }
            } else {
              Column(
                modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                container.items.forEach { item ->
                  Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text(
                          "${item.gridW}x${item.gridH} • ${item.shortTag} • ${item.barterValue} Cr",
                          style = MaterialTheme.typography.labelSmall,
                          color = TacticalMuted,
                        )
                      }
                      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                          onClick = { onTakeToBackpack(item) },
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                          Text("Pack")
                        }
                        Button(
                          onClick = { onTakeToSecure(item) },
                          colors = ButtonDefaults.buttonColors(containerColor = WarmMarigold),
                          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                          Text("2x2")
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
              GridVisualizer(
                title = "Backpack (${state.backpackCols}x${state.backpackRows})",
                cols = state.backpackCols,
                rows = state.backpackRows,
                items = state.backpackItems,
                accent = SkyCerulean,
              )
              GridVisualizer(
                title = "2x2 Secure Case",
                cols = 2,
                rows = 2,
                items = state.secureCaseItems,
                accent = WarmMarigold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MissionDebriefDialog(
  state: GrayboxUiState,
  onBankAndRedeploy: () -> Unit,
  onRetry: () -> Unit,
) {
  val obj = state.world.objectives
  val aliveCount = state.world.units.count { !it.isEnemy && it.isAlive }
  val lootedCount = state.world.lootContainers.count { it.status == ContainerStatus.LOOTED }
  val stars =
    (if (obj.isExtracted) 1 else 0) +
      (if (aliveCount == 6) 1 else 0) +
      (if (lootedCount > 0) 1 else 0)

  Box(
    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = Color.White),
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(0.76f),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = if (obj.isExtracted) "EXTRACTION COMPLETE" else "SQUAD WIPED",
          style = MaterialTheme.typography.headlineSmall,
          color = if (obj.isExtracted) MintTeal else CoralRose,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          for (i in 1..3) {
            Icon(
              Icons.Filled.Star,
              contentDescription = null,
              tint = if (i <= stars) WarmMarigoldBright else Color(0xFFE2E8F0),
              modifier = Modifier.size(28.dp),
            )
          }
        }
        Text(
          text = "Survivors: $aliveCount/6  •  Hostiles Down: ${obj.enemiesEliminated}/${obj.totalEnemies}  •  Crates Looted: $lootedCount",
          style = MaterialTheme.typography.labelMedium,
          color = TacticalMuted,
        )
        Text(
          text =
            if (obj.isExtracted) {
              "Securing ${state.backpackItems.size + state.secureCaseItems.size} extracted items to Base Stash."
            } else {
              "2x2 Secure Case retained ${state.secureCaseItems.size} items."
            },
          style = MaterialTheme.typography.bodyMedium,
          color = TacticalInk,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
            Text("Retry Raid")
          }
          Button(
            onClick = onBankAndRedeploy,
            colors = ButtonDefaults.buttonColors(containerColor = MintTeal),
            modifier = Modifier.weight(1f).testTag("bank_loot_button"),
          ) {
            Text("Bank Loot & Redeploy")
          }
        }
      }
    }
  }
}
