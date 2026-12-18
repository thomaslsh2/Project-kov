package com.example.domain

enum class ElevationTier(val level: Int, val worldHeight: Float, val label: String) {
  TIER_0(0, 0.0f, "Basin"),
  TIER_1(1, 0.45f, "Floor"),
  TIER_2(2, 0.95f, "High Ground"),
}

enum class CoverType(val mitigation: Float, val label: String) {
  NONE(0.0f, "Open"),
  HALF(0.40f, "Half Cover"),
  FULL(0.65f, "Full Cover"),
}

enum class HexTag {
  NONE,
  PLAYER_SPAWN,
  ENEMY_SPAWN,
  CAPTURE_ZONE,
  EXTRACTION,
}

data class HexCellData(
  val coord: HexCoord,
  val elevation: ElevationTier = ElevationTier.TIER_1,
  val edges: List<CoverType> = List(6) { CoverType.NONE },
  val tag: HexTag = HexTag.NONE,
  val walkable: Boolean = true,
)

enum class TDollArchetype(
  val code: String,
  val roleTitle: String,
  val accentHex: Long,
  val weaponLabel: String,
) {
  SMG("SMG", "404 Lead", 0xFFF59E0B, "UMP45 .45 ACP"),
  SG("SG", "Breacher", 0xFF2DD4BF, "Heavy Breacher SG"),
  AR("AR", "Assault", 0xFF60A5FA, "Tactical Carbine AR"),
  RF("RF", "Marksman", 0xFFC084FC, "Anti-Materiel Rail RF"),
  MG("MG", "Suppressor", 0xFF94A3B8, "Squad Support MG"),
  HG("HG", "Officer", 0xFF34D399, "Recon Pistol + Drone"),
}

data class TDollStats(
  val maxHp: Int,
  val armor: Int,
  val evasion: Float,
  val firepower: Int,
  val rof: Float,
  val ap: Int,
  val rangeHex: Float,
  val moveSpeed: Float,
  val moveFireScalar: Float,
  val skillCooldown: Float,
)

enum class GearSlot(val label: String) {
  HELMET("Helmet"),
  ARMOR("Plate Carrier"),
  RIG("Chest Rig"),
  BACKPACK("Backpack"),
}

enum class WeaponModSlot(val label: String) {
  OPTIC("Optic"),
  MUZZLE("Muzzle"),
  UNDERBARREL("Underbarrel"),
  MAGAZINE("Magazine"),
}

enum class ItemCategory {
  GEAR,
  WEAPON_MOD,
  BARTER_TECH,
}

data class EquipmentItem(
  val id: String,
  val name: String,
  val shortTag: String,
  val category: ItemCategory,
  val gearSlot: GearSlot? = null,
  val modSlot: WeaponModSlot? = null,
  val gridW: Int = 1,
  val gridH: Int = 1,
  val hpBonus: Int = 0,
  val armorBonus: Int = 0,
  val evaBonus: Float = 0f,
  val fpMultiplier: Float = 1.0f,
  val rofMultiplier: Float = 1.0f,
  val apBonus: Int = 0,
  val rangeBonus: Float = 0f,
  val moveSpeedBonus: Float = 0f,
  val moveFireBonus: Float = 0f,
  val cooldownMultiplier: Float = 1.0f,
  val extraBagCols: Int = 0,
  val barterValue: Int = 100,
)

data class TDollLoadout(
  val gear: Map<GearSlot, EquipmentItem> = emptyMap(),
  val mods: Map<WeaponModSlot, EquipmentItem> = emptyMap(),
)

data class TDollProfile(
  val id: String,
  val codename: String,
  val archetype: TDollArchetype,
  val baseStats: TDollStats,
  val skillName: String,
  val skillDesc: String,
  val defaultLoadout: TDollLoadout,
)

enum class ContainerStatus {
  UNSEARCHED,
  CHANNELING,
  LOOTED,
}

data class LootContainerNode(
  val id: String,
  val coord: HexCoord,
  val label: String,
  val status: ContainerStatus = ContainerStatus.UNSEARCHED,
  val searchProgress: Float = 0f,
  val searchDuration: Float = 2.5f,
  val items: List<EquipmentItem> = emptyList(),
)

data class PlacedGridItem(
  val instanceId: String,
  val item: EquipmentItem,
  val gridX: Int,
  val gridY: Int,
)

data class UnitRuntimeState(
  val id: String,
  val codename: String,
  val archetype: TDollArchetype,
  val isEnemy: Boolean,
  val worldX: Float,
  val worldZ: Float,
  val targetX: Float,
  val targetZ: Float,
  val facingAngleRad: Float,
  val aimAngleRad: Float,
  val hp: Int,
  val effectiveStats: TDollStats,
  val loadout: TDollLoadout,
  val skillName: String,
  val skillDesc: String,
  val skillCooldownRemaining: Float = 0f,
  val skillBuffTimer: Float = 0f,
  val shieldHp: Int = 0,
  val fireTimer: Float = 0f,
  val isMoving: Boolean = false,
  val isCrouchedInCover: Boolean = false,
  val activeCoverType: CoverType = CoverType.NONE,
  val activeCoverDirIndex: Int = -1,
  val currentHex: HexCoord = HexCoord(0, 0),
  val currentElevation: ElevationTier = ElevationTier.TIER_1,
  val activeLootContainerId: String? = null,
  val activeTargetId: String? = null,
) {
  val isAlive: Boolean
    get() = hp > 0
}

data class TracerEffect(
  val id: Long,
  val fromX: Float,
  val fromZ: Float,
  val fromHeight: Float,
  val toX: Float,
  val toZ: Float,
  val toHeight: Float,
  val isEnemy: Boolean,
  val isSkillShot: Boolean,
  val ttl: Float,
  val maxTtl: Float,
)

data class FloatingCallout(
  val id: Long,
  val worldX: Float,
  val worldZ: Float,
  val elevationHeight: Float,
  val text: String,
  val kind: CalloutKind,
  val ttl: Float,
)

enum class CalloutKind {
  NORMAL,
  CRIT,
  GRAZE,
  COVER_BLOCK,
  SKILL,
  LOOT,
}

data class MissionObjectiveState(
  val captureProgress: Float = 0f,
  val captureTargetSeconds: Float = 8.0f,
  val enemiesEliminated: Int = 0,
  val totalEnemies: Int = 0,
  val extractedCount: Int = 0,
  val isExtracted: Boolean = false,
  val isMissionFailed: Boolean = false,
  val missionBanner: String = "Secure the Capture Hex or Loot & Extract",
)
