package com.example

import com.example.data.GrayboxCatalog
import com.example.domain.ComputeTDollStatsUseCase
import com.example.domain.GearSlot
import com.example.domain.GrayboxSimulationEngine
import com.example.domain.HexCoord
import com.example.domain.LootGridPlacementUseCase
import com.example.domain.PlacedGridItem
import com.example.domain.TDollArchetype
import com.example.domain.WeaponModSlot
import com.example.presentation.GearAndWeapon128UvRegions
import com.example.presentation.GrayboxViewModel
import com.example.presentation.MinecraftSkin128UvRegions
import com.example.presentation.MinecraftSkinCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GrayboxDomainTest {
  @Test
  fun hexCoordRoundTripMatchesCenter() {
    val hex = HexCoord(2, -1)
    val (wx, wz) = HexCoord.hexToWorldXZ(hex, 1.0f)
    val recovered = HexCoord.worldXZToHex(wx, wz, 1.0f)
    assertEquals(hex, recovered)
    assertEquals(2, hex.distanceTo(HexCoord(0, 0)))
  }

  @Test
  fun equipmentAndWeaponModsModifyEffectiveStats() {
    val ar = GrayboxCatalog.squadProfiles.first { it.id == "doll_ar" }
    val base = ComputeTDollStatsUseCase.compute(ar.baseStats, ar.defaultLoadout)

    val heavyPlate = GrayboxCatalog.itemById("arm_hex4")
    val foregrip = GrayboxCatalog.itemById("mod_grip")
    val moddedLoadout =
      ar.defaultLoadout.copy(
        gear = ar.defaultLoadout.gear + (GearSlot.ARMOR to heavyPlate),
        mods = ar.defaultLoadout.mods + (WeaponModSlot.UNDERBARREL to foregrip),
      )
    val modded = ComputeTDollStatsUseCase.compute(ar.baseStats, moddedLoadout)

    assertTrue(modded.armor > base.armor)
    assertTrue(modded.moveFireScalar > base.moveFireScalar)
    assertTrue(modded.moveSpeed < base.moveSpeed)
  }

  @Test
  fun lootGridPlacementDetectsCollisionsIn2x2SecureCase() {
    val bigPlate = GrayboxCatalog.itemById("arm_hex4") // 2x2
    val smallHolo = GrayboxCatalog.itemById("mod_holo") // 1x1

    val fitPlate = LootGridPlacementUseCase.findFirstFit(emptyList(), 2, 2, bigPlate)
    assertNotNull(fitPlate)

    val occupied = listOf(PlacedGridItem("1", bigPlate, 0, 0))
    val fitSmall = LootGridPlacementUseCase.findFirstFit(occupied, 2, 2, smallHolo)
    assertNull(fitSmall)
  }

  @Test
  fun simulationStepAdvancesRealTimeUnitsAndCooldowns() {
    val initial = GrayboxCatalog.createGrayboxWorld()
    assertEquals(6, initial.units.count { !it.isEnemy })
    assertEquals(4, initial.units.count { it.isEnemy })

    val afterSkill = GrayboxSimulationEngine.triggerUnitSkill(initial, "doll_smg")
    val smg = afterSkill.units.first { it.id == "doll_smg" }
    assertTrue(smg.skillCooldownRemaining > 5f)

    val stepped = GrayboxSimulationEngine.step(afterSkill, 0.25f)
    val smgAfter = stepped.units.first { it.id == "doll_smg" }
    assertTrue(smgAfter.skillCooldownRemaining < smg.skillCooldownRemaining)
  }

  @Test
  fun minecraftSkin128AndGearAtlasHaveNonOverlappingUvRegions() {
    val skinSeen = HashSet<Int>()
    for (box in MinecraftSkin128UvRegions.allBaseAndOverlayBoxes()) {
      for (face in box.allFaces()) {
        assertTrue(face.u >= 0 && face.v >= 0)
        assertTrue(face.u + face.w <= 128 && face.v + face.h <= 128)
        for (y in face.v until face.v + face.h) {
          for (x in face.u until face.u + face.w) {
            assertTrue("Overlap at 128x128 skin ($x,$y)", skinSeen.add(y * 128 + x))
          }
        }
      }
    }

    // Verify jointed vertical UV splitting preserves exact total limb height (12 + 12 = 24)
    val (upperArm, lowerArm) = MinecraftSkin128UvRegions.RIGHT_ARM_SLIM_BASE.splitVertical()
    assertEquals(12, upperArm.front.h)
    assertEquals(12, lowerArm.front.h)
    assertEquals(upperArm.front.v + 12, lowerArm.front.v)

    val gearSeen = HashSet<Int>()
    for (box in GearAndWeapon128UvRegions.allBoxes()) {
      for (face in box.allFaces()) {
        assertTrue(face.u >= 0 && face.v >= 0)
        assertTrue(face.u + face.w <= 128 && face.v + face.h <= 128)
        for (y in face.v until face.v + face.h) {
          for (x in face.u until face.u + face.w) {
            assertTrue("Overlap at 128x128 gear atlas ($x,$y)", gearSeen.add(y * 128 + x))
          }
        }
      }
    }
  }

  @Test
  fun ump45Leva128SkinAndWeaponAtlasContainSignatureLayeredDetails() {
    val leva = GrayboxCatalog.squadProfiles.first { it.id == "doll_smg" }
    assertTrue(leva.codename.contains("UMP45"))
    assertTrue(MinecraftSkinCatalog.paletteFor(TDollArchetype.SMG, isEnemy = false).hasSidePonytail)
    assertFalse(MinecraftSkinCatalog.paletteFor(TDollArchetype.AR, isEnemy = false).hasSidePonytail)

    val skinPixels = MinecraftSkinCatalog.getSkinPixels(TDollArchetype.SMG, isEnemy = false)
    assertEquals(128 * 128, skinPixels.size)
    // Lowered left eye (fy+9..12): rich dark upper eyelash bar & wing, framed white catchlight, distinct dark pupil core, lower glint & golden iris
    val lashCenter = skinPixels[(16 + 9) * 128 + (16 + 3)]
    val lashWing = skinPixels[(16 + 9) * 128 + (16 + 2)]
    assertEquals(lashCenter, lashWing)
    assertTrue("Upper eyelash should be dark", ((lashCenter ushr 16) and 0xFF) < 0x38)
    assertEquals(0xFFFFFFFF.toInt(), skinPixels[(16 + 10) * 128 + (16 + 5)])
    val pupilPx = skinPixels[(16 + 11) * 128 + (16 + 4)]
    val midIrisPx = skinPixels[(16 + 11) * 128 + (16 + 5)]
    assertEquals(0xFFE58E0B.toInt(), midIrisPx)
    assertTrue("Pupil core should be noticeably darker than iris", ((pupilPx ushr 16) and 0xFF) < 0x60)
    val lowerGlintPx = skinPixels[(16 + 12) * 128 + (16 + 4)]
    assertTrue("Lower eye glint should be bright white-gold", ((lowerGlintPx ushr 8) and 0xFF) >= 0xE8)
    assertEquals(0xFFFCD34D.toInt(), skinPixels[(16 + 12) * 128 + (16 + 5)])
    // No mouth or eyebrow pixels: lower-center skin stays clean pastel ivory-peach (0xFFFFF0E4)
    assertEquals(0xFFFFF0E4.toInt(), skinPixels[(16 + 14) * 128 + (16 + 7)])
    // Vertical scar across left eye (viewer right, fx+11, fy+8 and fy+13)
    assertEquals(0xFFD28778.toInt(), skinPixels[(16 + 8) * 128 + (16 + 11)])
    assertEquals(0xFFD28778.toInt(), skinPixels[(16 + 13) * 128 + (16 + 11)])
    // Warm ash-brown hair on forehead base (fx+3, fy+1) and analogous crown shade without white highlight
    val smgPalette = MinecraftSkinCatalog.paletteFor(TDollArchetype.SMG, isEnemy = false)
    assertEquals(0xFFBA9F8C.toInt(), skinPixels[(16 + 1) * 128 + (16 + 3)])
    assertTrue("No white hair highlight", ((smgPalette.hairLight ushr 8) and 0xFF) < 0xD0)
    // Leva-exclusive ribbon bow center amber knot + ribbon tail on HEAD_OVERLAY.right
    val hoRight = MinecraftSkin128UvRegions.HEAD_OVERLAY.right
    assertEquals(0xFFF59E0B.toInt(), skinPixels[(hoRight.v + 2) * 128 + (hoRight.u + 5)])
    assertEquals(0xFFF59E0B.toInt(), skinPixels[(hoRight.v + 6) * 128 + (hoRight.u + 3)])
    // Non-SMG doll uses regular side hair (no UMP45 amber knot at hoRight+5, v+2)
    val arPixels = MinecraftSkinCatalog.getSkinPixels(TDollArchetype.AR, isEnemy = false)
    assertEquals(0xFFF498A5.toInt(), arPixels[(hoRight.v + 2) * 128 + (hoRight.u + 5)])
    // Head Overlay Layer 2 asymmetrical bang strands: 1px gap at (u+2,v+6), wisp tip at (u+3,v+9), and open eyelash window at (u+4,v+9)
    val hoFront = MinecraftSkin128UvRegions.HEAD_OVERLAY.front
    assertEquals(0, skinPixels[(hoFront.v + 6) * 128 + (hoFront.u + 2)] ushr 24)
    assertFalse((skinPixels[(hoFront.v + 9) * 128 + (hoFront.u + 3)] ushr 24) == 0)
    assertEquals(0, skinPixels[(hoFront.v + 9) * 128 + (hoFront.u + 4)] ushr 24)
    // Left arm overlay 404 amber armband (104, 108)
    val armOvFront = MinecraftSkin128UvRegions.LEFT_ARM_SLIM_OVERLAY.front
    assertEquals(0xFFF59E0B.toInt(), skinPixels[(armOvFront.v + 4) * 128 + armOvFront.u])

    val gearAtlas = MinecraftSkinCatalog.getGearAndWeaponAtlasPixels()
    assertEquals(128 * 128, gearAtlas.size)
    val umpFront = GearAndWeapon128UvRegions.UMP_RECEIVER.front
    assertFalse((gearAtlas[umpFront.v * 128 + umpFront.u] ushr 24) == 0)
  }

  @Test
  fun maximizeFullscreenAndDirectUnitTapOpenCharacterShowcase() {
    val vm = GrayboxViewModel()
    assertFalse(vm.uiState.value.isFullscreenMaximized)
    assertNull(vm.uiState.value.inspectedUnitId)

    vm.toggleFullscreenMaximized()
    assertTrue(vm.uiState.value.isFullscreenMaximized)

    // Default selected unit is doll_smg (UMP45 Leva): tapping her directly opens the 3D showcase
    vm.onUnitDirectTapped("doll_smg")
    assertEquals("doll_smg", vm.uiState.value.inspectedUnitId)

    vm.closeCharacterShowcase()
    assertNull(vm.uiState.value.inspectedUnitId)

    // Tapping a different friendly T-Doll selects first, then opens showcase on second tap
    vm.onUnitDirectTapped("doll_ar")
    assertEquals("doll_ar", vm.uiState.value.selectedUnitId)
    assertNull(vm.uiState.value.inspectedUnitId)
    vm.onUnitDirectTapped("doll_ar")
    assertEquals("doll_ar", vm.uiState.value.inspectedUnitId)
  }
}
