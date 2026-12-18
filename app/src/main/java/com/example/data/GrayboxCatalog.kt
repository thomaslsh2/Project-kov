package com.example.data

import com.example.domain.CoverType
import com.example.domain.ElevationTier
import com.example.domain.EquipmentItem
import com.example.domain.GearSlot
import com.example.domain.GrayboxSimWorld
import com.example.domain.HexCellData
import com.example.domain.HexCoord
import com.example.domain.HexTag
import com.example.domain.ItemCategory
import com.example.domain.LootContainerNode
import com.example.domain.MissionObjectiveState
import com.example.domain.PlacedGridItem
import com.example.domain.TDollArchetype
import com.example.domain.TDollLoadout
import com.example.domain.TDollProfile
import com.example.domain.TDollStats
import com.example.domain.UnitRuntimeState
import com.example.domain.WeaponModSlot
import com.example.domain.ComputeTDollStatsUseCase
import com.example.domain.GrayboxSimulationEngine

/**
 * Pure data catalog for the Graybox Test Environment:
 * - 6 baseline 2080s Tactical Doll profiles
 * - Tarkov-style tactical gear & 4-socket weapon attachments
 * - Handcrafted multi-tier Graybox hex battlefield with cover walls, crates, and extraction zone
 */
object GrayboxCatalog {
  val gearAndModCatalog: List<EquipmentItem> =
    listOf(
      // Helmets
      EquipmentItem(
        id = "helm_light",
        name = "Fast-Lite Recon Helmet",
        shortTag = "FAST",
        category = ItemCategory.GEAR,
        gearSlot = GearSlot.HELMET,
        gridW = 1,
        gridH = 1,
        hpBonus = 40,
        armorBonus = 2,
        rangeBonus = 0.25f,
        barterValue = 180,
      ),
      EquipmentItem(
        id = "helm_visor",
        name = "Altyn-80 Ballistic Visor",
        shortTag = "AL80",
        category = ItemCategory.GEAR,
        gearSlot = GearSlot.HELMET,
        gridW = 2,
        gridH = 2,
        hpBonus = 90,
        armorBonus = 6,
        moveSpeedBonus = -0.20f,
        barterValue = 420,
      ),
      // Plate Carriers
      EquipmentItem(
        id = "arm_slick",
        name = "Pastel Slick Plate (Class 3)",
        shortTag = "C3-S",
        category = ItemCategory.GEAR,
        gearSlot = GearSlot.ARMOR,
        gridW = 2,
        gridH = 2,
        hpBonus = 110,
        armorBonus = 7,
        evaBonus = 0.03f,
        barterValue = 320,
      ),
      EquipmentItem(
        id = "arm_hex4",
        name = "Aegis Class-4 Heavy Plate",
        shortTag = "C4-H",
        category = ItemCategory.GEAR,
        gearSlot = GearSlot.ARMOR,
        gridW = 2,
        gridH = 2,
        hpBonus = 220,
        armorBonus = 15,
        evaBonus = -0.05f,
        moveSpeedBonus = -0.45f,
        barterValue = 680,
      ),
      // Chest Rigs
      EquipmentItem(
        id = "rig_tactical",
        name = "Mk3 Quick-Draw Rig",
        shortTag = "MK3",
        category = ItemCategory.GEAR,
        gearSlot = GearSlot.RIG,
        gridW = 2,
        gridH = 1,
        cooldownMultiplier = 0.88f,
        rofMultiplier = 1.06f,
        barterValue = 260,
      ),
      // Backpacks
      EquipmentItem(
        id = "pack_scav",
        name = "Compact Courier Pack",
        shortTag = "4x4",
        category = ItemCategory.GEAR,
        gearSlot = GearSlot.BACKPACK,
        gridW = 2,
        gridH = 2,
        extraBagCols = 0,
        barterValue = 150,
      ),
      EquipmentItem(
        id = "pack_raid",
        name = "Raid-80 Expandable Pack",
        shortTag = "5x4",
        category = ItemCategory.GEAR,
        gearSlot = GearSlot.BACKPACK,
        gridW = 2,
        gridH = 2,
        extraBagCols = 1,
        moveSpeedBonus = -0.18f,
        barterValue = 450,
      ),
      // Weapon Optics
      EquipmentItem(
        id = "mod_holo",
        name = "EXPS-80 Pastel Holo Sight",
        shortTag = "HOLO",
        category = ItemCategory.WEAPON_MOD,
        modSlot = WeaponModSlot.OPTIC,
        gridW = 1,
        gridH = 1,
        moveFireBonus = 0.06f,
        rangeBonus = 0.30f,
        barterValue = 210,
      ),
      EquipmentItem(
        id = "mod_acog",
        name = "Prism 4x Marksman Optic",
        shortTag = "4X",
        category = ItemCategory.WEAPON_MOD,
        modSlot = WeaponModSlot.OPTIC,
        gridW = 2,
        gridH = 1,
        rangeBonus = 1.15f,
        moveFireBonus = -0.06f,
        barterValue = 390,
      ),
      // Muzzles
      EquipmentItem(
        id = "mod_supp",
        name = "Wave-80 Tactical Suppressor",
        shortTag = "SUPP",
        category = ItemCategory.WEAPON_MOD,
        modSlot = WeaponModSlot.MUZZLE,
        gridW = 2,
        gridH = 1,
        fpMultiplier = 1.05f,
        evaBonus = 0.04f,
        barterValue = 340,
      ),
      EquipmentItem(
        id = "mod_comp",
        name = "Dual-Port Muzzle Brake",
        shortTag = "COMP",
        category = ItemCategory.WEAPON_MOD,
        modSlot = WeaponModSlot.MUZZLE,
        gridW = 1,
        gridH = 1,
        rofMultiplier = 1.15f,
        moveFireBonus = 0.08f,
        barterValue = 280,
      ),
      // Underbarrel
      EquipmentItem(
        id = "mod_grip",
        name = "SE-80 Angled Foregrip",
        shortTag = "GRIP",
        category = ItemCategory.WEAPON_MOD,
        modSlot = WeaponModSlot.UNDERBARREL,
        gridW = 1,
        gridH = 1,
        moveFireBonus = 0.14f,
        barterValue = 250,
      ),
      // Magazines
      EquipmentItem(
        id = "mod_ap_mag",
        name = "Tungsten AP-80 Magazine",
        shortTag = "AP+",
        category = ItemCategory.WEAPON_MOD,
        modSlot = WeaponModSlot.MAGAZINE,
        gridW = 1,
        gridH = 2,
        apBonus = 12,
        fpMultiplier = 0.92f,
        barterValue = 410,
      ),
      EquipmentItem(
        id = "mod_hp_mag",
        name = "Hollow-Point Overpressure Mag",
        shortTag = "HP+",
        category = ItemCategory.WEAPON_MOD,
        modSlot = WeaponModSlot.MAGAZINE,
        gridW = 1,
        gridH = 2,
        fpMultiplier = 1.22f,
        apBonus = -3,
        barterValue = 360,
      ),
      // Barter Tech
      EquipmentItem(
        id = "barter_core",
        name = "2080 Neural Relay Module",
        shortTag = "CORE",
        category = ItemCategory.BARTER_TECH,
        gridW = 1,
        gridH = 1,
        barterValue = 550,
      ),
      EquipmentItem(
        id = "barter_battery",
        name = "High-Density Cell Pack",
        shortTag = "CELL",
        category = ItemCategory.BARTER_TECH,
        gridW = 2,
        gridH = 1,
        barterValue = 320,
      ),
    )

  fun itemById(id: String): EquipmentItem = gearAndModCatalog.first { it.id == id }

  val squadProfiles: List<TDollProfile> =
    listOf(
      TDollProfile(
        id = "doll_smg",
        codename = "UMP45 'Leva'",
        archetype = TDollArchetype.SMG,
        baseStats = TDollStats(720, 4, 0.38f, 22, 5.5f, 3, 3.0f, 4.6f, 0.90f, 10f),
        skillName = "Holo-Decoy Dash",
        skillDesc = "Dash 2.1m forward and boost Evasion +25% for 4s.",
        defaultLoadout =
          TDollLoadout(
            gear =
              mapOf(
                GearSlot.HELMET to itemById("helm_light"),
                GearSlot.ARMOR to itemById("arm_slick"),
                GearSlot.RIG to itemById("rig_tactical"),
              ),
            mods =
              mapOf(
                WeaponModSlot.OPTIC to itemById("mod_holo"),
                WeaponModSlot.MUZZLE to itemById("mod_supp"),
                WeaponModSlot.UNDERBARREL to itemById("mod_grip"),
              ),
          ),
      ),
      TDollProfile(
        id = "doll_sg",
        codename = "S-404 'Bastion'",
        archetype = TDollArchetype.SG,
        baseStats = TDollStats(980, 18, 0.10f, 68, 1.1f, 8, 2.2f, 3.4f, 0.80f, 12f),
        skillName = "Shockwave Buckshot",
        skillDesc = "Gain +220 Shield and blast all nearby hostiles.",
        defaultLoadout =
          TDollLoadout(
            gear = mapOf(GearSlot.HELMET to itemById("helm_visor"), GearSlot.ARMOR to itemById("arm_hex4")),
            mods = mapOf(WeaponModSlot.MUZZLE to itemById("mod_comp")),
          ),
      ),
      TDollProfile(
        id = "doll_ar",
        codename = "A-115 'Sora'",
        archetype = TDollArchetype.AR,
        baseStats = TDollStats(640, 6, 0.22f, 36, 3.6f, 10, 4.2f, 4.0f, 0.75f, 11f),
        skillName = "Tactical Frag Volley",
        skillDesc = "Lobbed grenade cluster ignoring cover mitigation.",
        defaultLoadout =
          TDollLoadout(
            gear = mapOf(GearSlot.RIG to itemById("rig_tactical"), GearSlot.BACKPACK to itemById("pack_scav")),
            mods = mapOf(WeaponModSlot.OPTIC to itemById("mod_holo"), WeaponModSlot.MAGAZINE to itemById("mod_ap_mag")),
          ),
      ),
      TDollProfile(
        id = "doll_rf",
        codename = "R-702 'Vesper'",
        archetype = TDollArchetype.RF,
        baseStats = TDollStats(480, 2, 0.16f, 145, 0.7f, 28, 6.5f, 3.5f, 0.45f, 14f),
        skillName = "Rail-Pierce Shot",
        skillDesc = "2.4x high-velocity rail round piercing Full Cover.",
        defaultLoadout =
          TDollLoadout(
            gear = mapOf(GearSlot.HELMET to itemById("helm_light")),
            mods = mapOf(WeaponModSlot.OPTIC to itemById("mod_acog"), WeaponModSlot.MUZZLE to itemById("mod_supp")),
          ),
      ),
      TDollProfile(
        id = "doll_mg",
        codename = "M-880 'Aegis-L'",
        archetype = TDollArchetype.MG,
        baseStats = TDollStats(610, 10, 0.08f, 34, 6.2f, 16, 4.8f, 2.9f, 0.40f, 15f),
        skillName = "Suppressive Barrage",
        skillDesc = "Multi-target burst hammering up to 3 visible hostiles.",
        defaultLoadout =
          TDollLoadout(
            gear = mapOf(GearSlot.ARMOR to itemById("arm_slick")),
            mods = mapOf(WeaponModSlot.MAGAZINE to itemById("mod_ap_mag")),
          ),
      ),
      TDollProfile(
        id = "doll_hg",
        codename = "H-204 'Lumen'",
        archetype = TDollArchetype.HG,
        baseStats = TDollStats(520, 3, 0.30f, 28, 2.4f, 6, 3.8f, 4.4f, 0.88f, 13f),
        skillName = "Aegis Recon Pulse",
        skillDesc = "Shave 2.5s off all ally cooldowns + +60 micro-shield.",
        defaultLoadout =
          TDollLoadout(
            gear = mapOf(GearSlot.RIG to itemById("rig_tactical"), GearSlot.BACKPACK to itemById("pack_raid")),
            mods = mapOf(WeaponModSlot.MUZZLE to itemById("mod_supp"), WeaponModSlot.UNDERBARREL to itemById("mod_grip")),
          ),
      ),
    )

  fun initialStash(): List<EquipmentItem> =
    listOf(
      itemById("arm_hex4"),
      itemById("mod_acog"),
      itemById("mod_grip"),
      itemById("mod_ap_mag"),
      itemById("mod_hp_mag"),
      itemById("mod_supp"),
      itemById("rig_tactical"),
      itemById("pack_raid"),
    )

  fun initialBackpack(): List<PlacedGridItem> =
    listOf(
      PlacedGridItem("bp_init_1", itemById("barter_core"), 0, 0),
    )

  /** Handcrafted Graybox Battlefield: Radius 4 axial hex grid with tiered ridges, cover walls, crates, and extraction. */
  fun createGrayboxWorld(customProfiles: List<TDollProfile> = squadProfiles): GrayboxSimWorld {
    val cells = mutableMapOf<HexCoord, HexCellData>()
    val radius = 4
    for (q in -radius..radius) {
      val r1 = maxOf(-radius, -q - radius)
      val r2 = minOf(radius, -q + radius)
      for (r in r1..r2) {
        val coord = HexCoord(q, r)
        val elev =
          when {
            (q == -2 && r in 0..2) || (q == 2 && r in -2..0) -> ElevationTier.TIER_2
            (q == 0 && r == 3) || (q == 1 && r == 2) || (q == -1 && r == -2) -> ElevationTier.TIER_0
            else -> ElevationTier.TIER_1
          }
        val edges = MutableList(6) { CoverType.NONE }
        // Add directional Half & Full Cover ridges facing center & flanks
        if (coord == HexCoord(-1, 1) || coord == HexCoord(0, 1)) {
          edges[1] = CoverType.HALF
          edges[2] = CoverType.FULL
        }
        if (coord == HexCoord(1, -1) || coord == HexCoord(0, -1)) {
          edges[4] = CoverType.HALF
          edges[5] = CoverType.FULL
        }
        if (coord == HexCoord(-2, 1) || coord == HexCoord(2, -1)) {
          edges[0] = CoverType.HALF
          edges[3] = CoverType.HALF
        }
        if (coord == HexCoord(0, 0)) {
          edges[1] = CoverType.HALF
          edges[4] = CoverType.HALF
        }

        val tag =
          when (coord) {
            HexCoord(0, 0) -> HexTag.CAPTURE_ZONE
            HexCoord(-3, 3) -> HexTag.EXTRACTION
            HexCoord(-3, 1), HexCoord(-2, 2), HexCoord(-1, 2), HexCoord(-2, 3), HexCoord(-1, 3), HexCoord(-3, 2) ->
              HexTag.PLAYER_SPAWN
            HexCoord(2, -2), HexCoord(3, -2), HexCoord(3, -1), HexCoord(1, -2) -> HexTag.ENEMY_SPAWN
            else -> HexTag.NONE
          }
        cells[coord] = HexCellData(coord = coord, elevation = elev, edges = edges, tag = tag)
      }
    }

    val playerSpawns =
      listOf(
        HexCoord(-2, 2),
        HexCoord(-1, 2),
        HexCoord(-3, 2),
        HexCoord(-2, 1),
        HexCoord(-2, 3),
        HexCoord(-3, 1),
      )

    val playerUnits =
      customProfiles.mapIndexed { idx, p ->
        val spawn = playerSpawns[idx % playerSpawns.size]
        val (wx, wz) = HexCoord.hexToWorldXZ(spawn, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
        val effective = ComputeTDollStatsUseCase.compute(p.baseStats, p.defaultLoadout)
        UnitRuntimeState(
          id = p.id,
          codename = p.codename,
          archetype = p.archetype,
          isEnemy = false,
          worldX = wx,
          worldZ = wz,
          targetX = wx,
          targetZ = wz,
          facingAngleRad = -0.8f,
          aimAngleRad = -0.8f,
          hp = effective.maxHp,
          effectiveStats = effective,
          loadout = p.defaultLoadout,
          skillName = p.skillName,
          skillDesc = p.skillDesc,
          currentHex = spawn,
          currentElevation = cells[spawn]?.elevation ?: ElevationTier.TIER_1,
        )
      }

    val enemyConfigs =
      listOf(
        Triple("enemy_1", "AE-Scout 01", TDollArchetype.SMG) to HexCoord(1, -1),
        Triple("enemy_2", "AE-Trooper 02", TDollArchetype.AR) to HexCoord(2, -1),
        Triple("enemy_3", "AE-Sniper 03", TDollArchetype.RF) to HexCoord(2, -2),
        Triple("enemy_4", "AE-Heavy 04", TDollArchetype.MG) to HexCoord(1, -2),
      )

    val enemyUnits =
      enemyConfigs.map { (meta, spawn) ->
        val (id, name, arch) = meta
        val (wx, wz) = HexCoord.hexToWorldXZ(spawn, GrayboxSimulationEngine.HEX_OUTER_RADIUS)
        val stats =
          when (arch) {
            TDollArchetype.RF -> TDollStats(340, 2, 0.12f, 88, 0.65f, 20, 6.0f, 3.0f, 0.45f, 15f)
            TDollArchetype.MG -> TDollStats(480, 8, 0.06f, 24, 4.2f, 12, 4.4f, 2.5f, 0.40f, 15f)
            TDollArchetype.AR -> TDollStats(460, 5, 0.16f, 26, 2.8f, 8, 4.0f, 3.5f, 0.72f, 12f)
            else -> TDollStats(420, 3, 0.25f, 18, 4.2f, 3, 2.9f, 4.0f, 0.85f, 12f)
          }
        UnitRuntimeState(
          id = id,
          codename = name,
          archetype = arch,
          isEnemy = true,
          worldX = wx,
          worldZ = wz,
          targetX = wx,
          targetZ = wz,
          facingAngleRad = 2.3f,
          aimAngleRad = 2.3f,
          hp = stats.maxHp,
          effectiveStats = stats,
          loadout = TDollLoadout(),
          skillName = "Hostile Fire",
          skillDesc = "",
          currentHex = spawn,
          currentElevation = cells[spawn]?.elevation ?: ElevationTier.TIER_1,
        )
      }

    val crates =
      listOf(
        LootContainerNode(
          id = "crate_west",
          coord = HexCoord(-1, -1),
          label = "Armory Supply Case",
          items = listOf(itemById("mod_ap_mag"), itemById("barter_core")),
        ),
        LootContainerNode(
          id = "crate_east",
          coord = HexCoord(2, 1),
          label = "Tactical Gear Drop",
          items = listOf(itemById("arm_hex4"), itemById("mod_grip"), itemById("barter_battery")),
        ),
      )

    return GrayboxSimWorld(
      hexCells = cells,
      units = playerUnits + enemyUnits,
      lootContainers = crates,
      tracers = emptyList(),
      callouts = emptyList(),
      objectives = MissionObjectiveState(totalEnemies = enemyUnits.size),
    )
  }
}
