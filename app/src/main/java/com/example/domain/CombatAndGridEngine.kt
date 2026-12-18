package com.example.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin domain engine: Stat computation, Tarkov grid inventory bitmask checks,
 * directional cover evaluation, Move-and-Shoot combat solver, and real-time graybox step.
 * Zero Android/Unity dependencies.
 */
object ComputeTDollStatsUseCase {
  fun compute(base: TDollStats, loadout: TDollLoadout): TDollStats {
    var hpBonus = 0
    var armorBonus = 0
    var evaBonus = 0f
    var fpMult = 1.0f
    var rofMult = 1.0f
    var apBonus = 0
    var rangeBonus = 0f
    var moveBonus = 0f
    var moveFireBonus = 0f
    var cdMult = 1.0f

    val allEquipped = loadout.gear.values + loadout.mods.values
    for (item in allEquipped) {
      hpBonus += item.hpBonus
      armorBonus += item.armorBonus
      evaBonus += item.evaBonus
      fpMult *= item.fpMultiplier
      rofMult *= item.rofMultiplier
      apBonus += item.apBonus
      rangeBonus += item.rangeBonus
      moveBonus += item.moveSpeedBonus
      moveFireBonus += item.moveFireBonus
      cdMult *= item.cooldownMultiplier
    }

    return TDollStats(
      maxHp = (base.maxHp + hpBonus).coerceAtLeast(100),
      armor = (base.armor + armorBonus).coerceAtLeast(0),
      evasion = (base.evasion + evaBonus).coerceIn(0.02f, 0.78f),
      firepower = (base.firepower * fpMult).toInt().coerceAtLeast(5),
      rof = (base.rof * rofMult).coerceIn(0.3f, 12.0f),
      ap = (base.ap + apBonus).coerceAtLeast(0),
      rangeHex = (base.rangeHex + rangeBonus).coerceIn(1.5f, 9.0f),
      moveSpeed = (base.moveSpeed + moveBonus).coerceIn(1.6f, 6.8f),
      moveFireScalar = (base.moveFireScalar + moveFireBonus).coerceIn(0.25f, 0.98f),
      skillCooldown = (base.skillCooldown * cdMult).coerceIn(4.0f, 30.0f),
    )
  }
}

object LootGridPlacementUseCase {
  fun canPlace(
    existing: List<PlacedGridItem>,
    cols: Int,
    rows: Int,
    item: EquipmentItem,
    gx: Int,
    gy: Int,
  ): Boolean {
    if (gx < 0 || gy < 0 || gx + item.gridW > cols || gy + item.gridH > rows) return false
    for (placed in existing) {
      val overlapX = gx < placed.gridX + placed.item.gridW && gx + item.gridW > placed.gridX
      val overlapY = gy < placed.gridY + placed.item.gridH && gy + item.gridH > placed.gridY
      if (overlapX && overlapY) return false
    }
    return true
  }

  fun findFirstFit(
    existing: List<PlacedGridItem>,
    cols: Int,
    rows: Int,
    item: EquipmentItem,
  ): Pair<Int, Int>? {
    for (y in 0..rows - item.gridH) {
      for (x in 0..cols - item.gridW) {
        if (canPlace(existing, cols, rows, item, x, y)) {
          return x to y
        }
      }
    }
    return null
  }
}

data class GrayboxSimWorld(
  val hexCells: Map<HexCoord, HexCellData>,
  val units: List<UnitRuntimeState>,
  val lootContainers: List<LootContainerNode>,
  val tracers: List<TracerEffect>,
  val callouts: List<FloatingCallout>,
  val objectives: MissionObjectiveState,
  val nextEffectId: Long = 1L,
  val newlyOpenedContainerId: String? = null,
)

object GrayboxSimulationEngine {
  const val HEX_OUTER_RADIUS = 1.0f

  fun step(
    world: GrayboxSimWorld,
    dt: Float,
    rng: Random = Random,
  ): GrayboxSimWorld {
    if (dt <= 0f || world.objectives.isMissionFailed || world.objectives.isExtracted) {
      return world
    }

    val mutableUnits = world.units.map { it.copy() }.toMutableList()
    val mutableContainers = world.lootContainers.map { it.copy() }.toMutableList()
    val newTracers =
      world.tracers.mapNotNull { t ->
        val nextTtl = t.ttl - dt
        if (nextTtl > 0f) t.copy(ttl = nextTtl) else null
      }.toMutableList()
    val newCallouts =
      world.callouts.mapNotNull { c ->
        val nextTtl = c.ttl - dt
        if (nextTtl > 0f) c.copy(worldZ = c.worldZ, ttl = nextTtl) else null
      }.toMutableList()

    var nextEffectId = world.nextEffectId
    var newlyOpenedId: String? = null

    // 1. Utility AI targeting & repositioning for alive enemy units
    for (i in mutableUnits.indices) {
      val unit = mutableUnits[i]
      if (!unit.isAlive || !unit.isEnemy) continue

      val alivePlayers = mutableUnits.filter { !it.isEnemy && it.isAlive }
      if (alivePlayers.isEmpty()) continue
      val nearestPlayer =
        alivePlayers.minByOrNull { distXZ(unit.worldX, unit.worldZ, it.worldX, it.worldZ) } ?: continue

      val distToTarget = distXZ(unit.worldX, unit.worldZ, nearestPlayer.worldX, nearestPlayer.worldZ)
      val effectiveRangeWorld = effectiveRangeWorld(unit)

      // Move toward cover or optimal firing range if out of range
      if (distToTarget > effectiveRangeWorld * 0.92f) {
        val stepToward = findBestAiHex(unit, nearestPlayer, world.hexCells, mutableUnits)
        if (stepToward != null) {
          val (tx, tz) = HexCoord.hexToWorldXZ(stepToward, HEX_OUTER_RADIUS)
          mutableUnits[i] = unit.copy(targetX = tx, targetZ = tz)
        }
      }
    }

    // 2. Movement, local separation steering, hex anchor & auto-crouch evaluation
    for (i in mutableUnits.indices) {
      var u = mutableUnits[i]
      if (!u.isAlive) continue

      val newCd = max(0f, u.skillCooldownRemaining - dt)
      val newBuff = max(0f, u.skillBuffTimer - dt)
      u = u.copy(skillCooldownRemaining = newCd, skillBuffTimer = newBuff)

      val dx = u.targetX - u.worldX
      val dz = u.targetZ - u.worldZ
      val dist = sqrt(dx * dx + dz * dz)

      var nx = u.worldX
      var nz = u.worldZ
      var moving = false
      var facing = u.facingAngleRad

      if (dist > 0.08f) {
        moving = true
        val stepLen = min(dist, u.effectiveStats.moveSpeed * dt)
        val dirX = dx / dist
        val dirZ = dz / dist
        val candidateX = u.worldX + dirX * stepLen
        val candidateZ = u.worldZ + dirZ * stepLen
        val candidateHex = HexCoord.worldXZToHex(candidateX, candidateZ, HEX_OUTER_RADIUS)
        val hexInfo = world.hexCells[candidateHex]
        if (hexInfo != null && hexInfo.walkable) {
          nx = candidateX
          nz = candidateZ
        } else {
          // Stop cleanly at boundary of walkable hex map
          moving = false
          mutableUnits[i] = u.copy(targetX = u.worldX, targetZ = u.worldZ)
        }
        facing = atan2(dirZ, dirX)
      }

      // Soft RVO-lite separation between living units so squads don't stack on 1 pixel
      for (j in mutableUnits.indices) {
        if (i == j || !mutableUnits[j].isAlive) continue
        val other = mutableUnits[j]
        val sx = nx - other.worldX
        val sz = nz - other.worldZ
        val sDist = sqrt(sx * sx + sz * sz)
        val minSep = 0.58f
        if (sDist in 0.001f..minSep) {
          val push = (minSep - sDist) * 0.45f * dt * 6f
          val px = nx + (sx / sDist) * push
          val pz = nz + (sz / sDist) * push
          val pHex = HexCoord.worldXZToHex(px, pz, HEX_OUTER_RADIUS)
          if (world.hexCells[pHex]?.walkable == true) {
            nx = px
            nz = pz
          }
        }
      }

      val anchorHex = HexCoord.worldXZToHex(nx, nz, HEX_OUTER_RADIUS)
      val cell = world.hexCells[anchorHex]
      val elev = cell?.elevation ?: ElevationTier.TIER_1

      // Evaluate directional auto-crouch cover against nearest hostile
      val hostiles = mutableUnits.filter { it.isAlive && it.isEnemy != u.isEnemy }
      val nearestHostile = hostiles.minByOrNull { distXZ(nx, nz, it.worldX, it.worldZ) }
      var bestCover = CoverType.NONE
      var bestCoverDir = -1
      if (cell != null) {
        if (nearestHostile != null) {
          val tx = nearestHostile.worldX - nx
          val tz = nearestHostile.worldZ - nz
          val tLen = sqrt(tx * tx + tz * tz).coerceAtLeast(0.001f)
          val tdx = tx / tLen
          val tdz = tz / tLen
          for (dir in 0 until 6) {
            val edgeCover = cell.edges.getOrElse(dir) { CoverType.NONE }
            if (edgeCover != CoverType.NONE) {
              val (enx, enz) = HexCoord.edgeNormalXZ(dir)
              val dot = enx * tdx + enz * tdz
              if (dot > 0.35f && edgeCover.mitigation > bestCover.mitigation) {
                bestCover = edgeCover
                bestCoverDir = dir
              }
            }
          }
        }
        // Fallback: if stationary on a hex with cover and no aligned enemy, still crouch behind best edge
        if (bestCover == CoverType.NONE && !moving) {
          for (dir in 0 until 6) {
            val edgeCover = cell.edges.getOrElse(dir) { CoverType.NONE }
            if (edgeCover.mitigation > bestCover.mitigation) {
              bestCover = edgeCover
              bestCoverDir = dir
            }
          }
        }
      }

      val crouched = !moving && bestCover != CoverType.NONE
      mutableUnits[i] =
        u.copy(
          worldX = nx,
          worldZ = nz,
          facingAngleRad = facing,
          isMoving = moving,
          isCrouchedInCover = crouched,
          activeCoverType = if (crouched) bestCover else CoverType.NONE,
          activeCoverDirIndex = if (crouched) bestCoverDir else -1,
          currentHex = anchorHex,
          currentElevation = elev,
        )
    }

    // 3. Move-and-Shoot real-time combat resolution
    for (i in mutableUnits.indices) {
      val attacker = mutableUnits[i]
      if (!attacker.isAlive) continue

      val hostiles = mutableUnits.withIndex().filter { (_, other) -> other.isAlive && other.isEnemy != attacker.isEnemy }
      if (hostiles.isEmpty()) continue

      val maxRange = effectiveRangeWorld(attacker)
      val inRange =
        hostiles
          .filter { (_, h) -> distXZ(attacker.worldX, attacker.worldZ, h.worldX, h.worldZ) <= maxRange }
          .minByOrNull { (_, h) -> distXZ(attacker.worldX, attacker.worldZ, h.worldX, h.worldZ) }

      if (inRange == null) {
        mutableUnits[i] = attacker.copy(activeTargetId = null, fireTimer = max(0f, attacker.fireTimer - dt))
        continue
      }

      val targetIdx = inRange.index
      var target = mutableUnits[targetIdx]
      val aimAngle = atan2(target.worldZ - attacker.worldZ, target.worldX - attacker.worldX)

      val rofScalar =
        if (attacker.isMoving) 0.75f + 0.25f * attacker.effectiveStats.moveFireScalar else 1.0f
      val shotInterval = 1.0f / (attacker.effectiveStats.rof * rofScalar).coerceAtLeast(0.3f)
      var nextFireTimer = attacker.fireTimer - dt

      if (nextFireTimer <= 0f) {
        nextFireTimer += shotInterval
        val hitResult = resolveShot(attacker, target, world.hexCells, rng)

        var newShield = target.shieldHp
        var newHp = target.hp
        if (hitResult.damage > 0) {
          if (newShield > 0) {
            val absorbed = min(newShield, hitResult.damage)
            newShield -= absorbed
            newHp = max(0, newHp - (hitResult.damage - absorbed))
          } else {
            newHp = max(0, newHp - hitResult.damage)
          }
        }
        target = target.copy(hp = newHp, shieldHp = newShield)
        mutableUnits[targetIdx] = target

        newTracers.add(
          TracerEffect(
            id = nextEffectId++,
            fromX = attacker.worldX,
            fromZ = attacker.worldZ,
            fromHeight = attacker.currentElevation.worldHeight + if (attacker.isCrouchedInCover) 0.35f else 0.58f,
            toX = target.worldX,
            toZ = target.worldZ,
            toHeight = target.currentElevation.worldHeight + if (target.isCrouchedInCover) 0.30f else 0.55f,
            isEnemy = attacker.isEnemy,
            isSkillShot = false,
            ttl = 0.14f,
            maxTtl = 0.14f,
          )
        )

        if (hitResult.calloutText != null) {
          newCallouts.add(
            FloatingCallout(
              id = nextEffectId++,
              worldX = target.worldX,
              worldZ = target.worldZ,
              elevationHeight = target.currentElevation.worldHeight + 0.9f,
              text = hitResult.calloutText,
              kind = hitResult.calloutKind,
              ttl = 0.65f,
            )
          )
        }
      }

      mutableUnits[i] =
        attacker.copy(
          aimAngleRad = aimAngle,
          fireTimer = nextFireTimer,
          activeTargetId = target.id,
        )
    }

    // 4. Real-Time Loot Search Channeling (2.5s channel while stationary on an unsearched loot hex)
    for (cIdx in mutableContainers.indices) {
      val container = mutableContainers[cIdx]
      if (container.status == ContainerStatus.LOOTED) continue

      val looter =
        mutableUnits.firstOrNull {
          it.isAlive && !it.isEnemy && !it.isMoving && it.currentHex == container.coord
        }
      if (looter != null) {
        val nextProg = container.searchProgress + dt
        if (nextProg >= container.searchDuration) {
          mutableContainers[cIdx] =
            container.copy(status = ContainerStatus.LOOTED, searchProgress = container.searchDuration)
          newlyOpenedId = container.id
          newCallouts.add(
            FloatingCallout(
              id = nextEffectId++,
              worldX = looter.worldX,
              worldZ = looter.worldZ,
              elevationHeight = looter.currentElevation.worldHeight + 1.1f,
              text = "LOOT READY!",
              kind = CalloutKind.LOOT,
              ttl = 1.1f,
            )
          )
        } else {
          mutableContainers[cIdx] =
            container.copy(status = ContainerStatus.CHANNELING, searchProgress = nextProg)
        }
      } else if (container.status == ContainerStatus.CHANNELING) {
        mutableContainers[cIdx] = container.copy(status = ContainerStatus.UNSEARCHED)
      }
    }

    // 5. Mission Objective Progression (Capture Zone + Extraction Hex + Elimination)
    val alivePlayers = mutableUnits.filter { !it.isEnemy && it.isAlive }
    val aliveEnemies = mutableUnits.filter { it.isEnemy && it.isAlive }
    val captureHolders =
      alivePlayers.count { world.hexCells[it.currentHex]?.tag == HexTag.CAPTURE_ZONE }
    val enemiesContesting =
      aliveEnemies.count { world.hexCells[it.currentHex]?.tag == HexTag.CAPTURE_ZONE }

    var captureProg = world.objectives.captureProgress
    if (captureHolders > 0 && enemiesContesting == 0) {
      captureProg = min(world.objectives.captureTargetSeconds, captureProg + dt * captureHolders * 0.85f)
    }

    val extractedCount =
      alivePlayers.count { world.hexCells[it.currentHex]?.tag == HexTag.EXTRACTION }
    val captureDone = captureProg >= world.objectives.captureTargetSeconds
    val allEnemiesDown = aliveEnemies.isEmpty() && world.objectives.totalEnemies > 0
    val extractedNow = extractedCount > 0 && (captureDone || allEnemiesDown)
    val failedNow = alivePlayers.isEmpty()

    val banner =
      when {
        failedNow -> "Squad Down — Secure Case Items Retained"
        extractedNow -> "Extraction Complete — Loot Secured to Base Stash!"
        captureDone || allEnemiesDown -> "Zone Clear! Move to Extraction Hex or Loot Crates"
        captureHolders > 0 -> "Capturing Relay Hex (${((captureProg / world.objectives.captureTargetSeconds) * 100).toInt()}%)"
        else -> "Advance, Use Cover & Secure Relay / Loot Crates"
      }

    return world.copy(
      units = mutableUnits,
      lootContainers = mutableContainers,
      tracers = newTracers.takeLast(32),
      callouts = newCallouts.takeLast(16),
      objectives =
        world.objectives.copy(
          captureProgress = captureProg,
          enemiesEliminated = (world.objectives.totalEnemies - aliveEnemies.size).coerceAtLeast(0),
          extractedCount = extractedCount,
          isExtracted = extractedNow,
          isMissionFailed = failedNow,
          missionBanner = banner,
        ),
      nextEffectId = nextEffectId,
      newlyOpenedContainerId = newlyOpenedId,
    )
  }

  /** Execute a selected T-Doll's individual cooldown signature skill in real time. */
  fun triggerUnitSkill(world: GrayboxSimWorld, unitId: String): GrayboxSimWorld {
    val units = world.units.map { it.copy() }.toMutableList()
    val idx = units.indexOfFirst { it.id == unitId && it.isAlive && !it.isEnemy }
    if (idx < 0) return world
    val caster = units[idx]
    if (caster.skillCooldownRemaining > 0.05f) return world

    val tracers = world.tracers.toMutableList()
    val callouts = world.callouts.toMutableList()
    var nextId = world.nextEffectId

    when (caster.archetype) {
      TDollArchetype.SMG -> {
        // Holo-Decoy Dash: surge forward + +0.25 EVA buff
        val dashX = caster.worldX + cos(caster.facingAngleRad) * 2.1f
        val dashZ = caster.worldZ + sin(caster.facingAngleRad) * 2.1f
        val destHex = HexCoord.worldXZToHex(dashX, dashZ, HEX_OUTER_RADIUS)
        val valid = world.hexCells[destHex]?.walkable == true
        units[idx] =
          caster.copy(
            worldX = if (valid) dashX else caster.worldX,
            worldZ = if (valid) dashZ else caster.worldZ,
            targetX = if (valid) dashX else caster.targetX,
            targetZ = if (valid) dashZ else caster.targetZ,
            skillCooldownRemaining = caster.effectiveStats.skillCooldown,
            skillBuffTimer = 4.0f,
          )
        callouts.add(FloatingCallout(nextId++, caster.worldX, caster.worldZ, caster.currentElevation.worldHeight + 1.0f, "HOLO DASH!", CalloutKind.SKILL, 0.9f))
      }
      TDollArchetype.SG -> {
        // Shockwave Buckshot: self shield + AoE damage to nearby enemies
        units[idx] =
          caster.copy(
            shieldHp = caster.shieldHp + 220,
            skillCooldownRemaining = caster.effectiveStats.skillCooldown,
          )
        for (j in units.indices) {
          val e = units[j]
          if (e.isEnemy && e.isAlive && distXZ(caster.worldX, caster.worldZ, e.worldX, e.worldZ) <= 4.2f) {
            val dmg = (caster.effectiveStats.firepower * 2.2f).toInt()
            units[j] = e.copy(hp = max(0, e.hp - dmg))
            tracers.add(TracerEffect(nextId++, caster.worldX, caster.worldZ, caster.currentElevation.worldHeight + 0.5f, e.worldX, e.worldZ, e.currentElevation.worldHeight + 0.5f, false, true, 0.25f, 0.25f))
            callouts.add(FloatingCallout(nextId++, e.worldX, e.worldZ, e.currentElevation.worldHeight + 0.9f, "-$dmg SHOCK", CalloutKind.CRIT, 0.8f))
          }
        }
      }
      TDollArchetype.AR -> {
        // Tactical Frag Volley: hit closest enemy + splash ignoring 50% cover
        val target = units.filter { it.isEnemy && it.isAlive }.minByOrNull { distXZ(caster.worldX, caster.worldZ, it.worldX, it.worldZ) }
        if (target != null) {
          for (j in units.indices) {
            val e = units[j]
            if (e.isEnemy && e.isAlive && distXZ(target.worldX, target.worldZ, e.worldX, e.worldZ) <= 2.4f) {
              val dmg = (caster.effectiveStats.firepower * 3.8f).toInt()
              units[j] = e.copy(hp = max(0, e.hp - dmg))
              callouts.add(FloatingCallout(nextId++, e.worldX, e.worldZ, e.currentElevation.worldHeight + 0.9f, "-$dmg FRAG", CalloutKind.SKILL, 0.85f))
            }
          }
          tracers.add(TracerEffect(nextId++, caster.worldX, caster.worldZ, caster.currentElevation.worldHeight + 0.7f, target.worldX, target.worldZ, target.currentElevation.worldHeight + 0.3f, false, true, 0.3f, 0.3f))
        }
        units[idx] = caster.copy(skillCooldownRemaining = caster.effectiveStats.skillCooldown)
      }
      TDollArchetype.RF -> {
        // Rail-Pierce Shot: pierces Full Cover with 2.2x FP
        val targetIdx = units.indices.filter { units[it].isEnemy && units[it].isAlive }.minByOrNull { distXZ(caster.worldX, caster.worldZ, units[it].worldX, units[it].worldZ) }
        if (targetIdx != null) {
          val e = units[targetIdx]
          val dmg = (caster.effectiveStats.firepower * 2.4f).toInt()
          units[targetIdx] = e.copy(hp = max(0, e.hp - dmg))
          tracers.add(TracerEffect(nextId++, caster.worldX, caster.worldZ, caster.currentElevation.worldHeight + 0.6f, e.worldX, e.worldZ, e.currentElevation.worldHeight + 0.6f, false, true, 0.32f, 0.32f))
          callouts.add(FloatingCallout(nextId++, e.worldX, e.worldZ, e.currentElevation.worldHeight + 1.0f, "-$dmg RAIL!", CalloutKind.CRIT, 0.9f))
        }
        units[idx] = caster.copy(skillCooldownRemaining = caster.effectiveStats.skillCooldown)
      }
      TDollArchetype.MG -> {
        // Suppressive Barrage: multi-tracer burst + damage on up to 3 enemies
        val targets = units.indices.filter { units[it].isEnemy && units[it].isAlive }.sortedBy { distXZ(caster.worldX, caster.worldZ, units[it].worldX, units[it].worldZ) }.take(3)
        for (tIdx in targets) {
          val e = units[tIdx]
          val dmg = (caster.effectiveStats.firepower * 2.6f).toInt()
          units[tIdx] = e.copy(hp = max(0, e.hp - dmg))
          tracers.add(TracerEffect(nextId++, caster.worldX, caster.worldZ, caster.currentElevation.worldHeight + 0.5f, e.worldX, e.worldZ, e.currentElevation.worldHeight + 0.5f, false, true, 0.25f, 0.25f))
          callouts.add(FloatingCallout(nextId++, e.worldX, e.worldZ, e.currentElevation.worldHeight + 0.9f, "-$dmg PIN", CalloutKind.SKILL, 0.8f))
        }
        units[idx] = caster.copy(skillCooldownRemaining = caster.effectiveStats.skillCooldown)
      }
      TDollArchetype.HG -> {
        // Aegis Recon Pulse: -2.5s CD to all allies + micro shield
        for (j in units.indices) {
          if (!units[j].isEnemy && units[j].isAlive) {
            units[j] =
              units[j].copy(
                skillCooldownRemaining = max(0f, units[j].skillCooldownRemaining - 2.5f),
                shieldHp = units[j].shieldHp + 60,
              )
          }
        }
        units[idx] = caster.copy(skillCooldownRemaining = caster.effectiveStats.skillCooldown)
        callouts.add(FloatingCallout(nextId++, caster.worldX, caster.worldZ, caster.currentElevation.worldHeight + 1.0f, "RECON -2.5s CD", CalloutKind.SKILL, 0.9f))
      }
    }

    return world.copy(units = units, tracers = tracers, callouts = callouts, nextEffectId = nextId)
  }

  private data class HitOutcome(
    val damage: Int,
    val calloutText: String?,
    val calloutKind: CalloutKind,
  )

  private fun resolveShot(
    attacker: UnitRuntimeState,
    target: UnitRuntimeState,
    hexCells: Map<HexCoord, HexCellData>,
    rng: Random,
  ): HitOutcome {
    var acc = 0.86f
    if (attacker.isMoving) {
      acc *= attacker.effectiveStats.moveFireScalar
    }
    val elevDelta = attacker.currentElevation.level - target.currentElevation.level
    if (elevDelta > 0) acc += 0.12f else if (elevDelta < 0) acc -= 0.10f

    if (rng.nextFloat() > acc.coerceIn(0.25f, 0.98f)) {
      return HitOutcome(0, null, CalloutKind.NORMAL)
    }

    val effectiveArmor = max(0, target.effectiveStats.armor - attacker.effectiveStats.ap)
    var dmg = max(4f, (attacker.effectiveStats.firepower - effectiveArmor).toFloat())

    // Directional auto-crouch cover check
    var coverApplied = false
    if (target.isCrouchedInCover && target.activeCoverDirIndex >= 0) {
      val (enx, enz) = HexCoord.edgeNormalXZ(target.activeCoverDirIndex)
      val sx = attacker.worldX - target.worldX
      val sz = attacker.worldZ - target.worldZ
      val sLen = sqrt(sx * sx + sz * sz).coerceAtLeast(0.001f)
      val dot = enx * (sx / sLen) + enz * (sz / sLen)
      if (dot > 0.35f) {
        dmg *= (1f - target.activeCoverType.mitigation)
        coverApplied = true
      }
    }

    // Evasion graze check
    val eva = target.effectiveStats.evasion + if (target.skillBuffTimer > 0f) 0.25f else 0f
    if (rng.nextFloat() < eva.coerceAtMost(0.80f)) {
      val grazed = max(2, (dmg * 0.40f).toInt())
      return HitOutcome(grazed, "GRAZE -$grazed", CalloutKind.GRAZE)
    }

    val finalDmg = max(3, dmg.toInt())
    return if (coverApplied) {
      HitOutcome(finalDmg, "COVER -$finalDmg", CalloutKind.COVER_BLOCK)
    } else {
      HitOutcome(finalDmg, "-$finalDmg", CalloutKind.NORMAL)
    }
  }

  private fun findBestAiHex(
    enemy: UnitRuntimeState,
    targetPlayer: UnitRuntimeState,
    hexCells: Map<HexCoord, HexCellData>,
    allUnits: List<UnitRuntimeState>,
  ): HexCoord? {
    val candidates = enemy.currentHex.neighbors() + enemy.currentHex
    return candidates
      .filter { coord ->
        val cell = hexCells[coord]
        cell != null && cell.walkable && allUnits.none { it.id != enemy.id && it.isAlive && it.currentHex == coord }
      }
      .maxByOrNull { coord ->
        val cell = hexCells[coord]!!
        val (wx, wz) = HexCoord.hexToWorldXZ(coord, HEX_OUTER_RADIUS)
        val dist = distXZ(wx, wz, targetPlayer.worldX, targetPlayer.worldZ)
        val coverScore = cell.edges.maxOf { it.mitigation } * 6.0f
        val elevScore = cell.elevation.level * 2.5f
        val idealRange = effectiveRangeWorld(enemy) * 0.78f
        val rangeScore = -kotlin.math.abs(dist - idealRange)
        coverScore + elevScore + rangeScore
      }
  }

  fun effectiveRangeWorld(unit: UnitRuntimeState): Float {
    val hexBonus = if (unit.currentElevation.level >= 2) 0.75f else 0f
    return (unit.effectiveStats.rangeHex + hexBonus) * (HEX_OUTER_RADIUS * 1.65f)
  }

  fun distXZ(x1: Float, z1: Float, x2: Float, z2: Float): Float {
    val dx = x2 - x1
    val dz = z2 - z1
    return sqrt(dx * dx + dz * dz)
  }
}
