package com.example.data

import com.example.domain.ClaimItem
import com.example.domain.GearSlot
import com.example.domain.HideoutFacility
import com.example.domain.ItemCategory
import com.example.domain.LoadoutPreset
import com.example.domain.MarketListing
import com.example.domain.OperationChapter
import com.example.domain.RequisitionBanner
import com.example.domain.StageNode
import com.example.domain.TraderProfile
import com.example.domain.WeaponModSlot

object HubCatalog {
  val chapters: List<OperationChapter> =
    listOf(
      OperationChapter(
        id = "ch_1",
        indexCode = "1.0",
        titleKo = "쌍추연역",
        loreBlurb = "2080년 외곽 정화 구역. 중앙 릴레이 헥스를 확보하고 고가치 탄도 파츠를 회수해 탈출하십시오.",
        completedNodes = 15,
        totalNodes = 15,
        nodes =
          listOf(
            StageNode(
              id = "df_1_1",
              code = "DF-1-1",
              titleKo = "외곽 릴레이 정찰",
              chapterId = "ch_1",
              isElite = false,
              recommendedPower = 9800,
              raidDurationSec = 240,
              objectives = listOf("중앙 Relay Hex 점령 (100%)", "적 정찰 분대 4기 제압", "보급 상자 1개 이상 루팅 후 탈출"),
              enemySummary = listOf("AE-Scout 01 (SMG · ARM 3)", "AE-Trooper 02 (AR · ARM 5)", "AE-Sniper 03 (RF · Tier 2 고지대)"),
              lootPreview = listOf("AP+ 텅스텐 탄창", "2080 뉴럴 릴레이", "Aegis Class-4 방탄복"),
              starsEarned = 3,
            ),
            StageNode(
              id = "df_1_2",
              code = "DF-1-2",
              titleKo = "장갑 봉쇄선 돌파",
              chapterId = "ch_1",
              isElite = true,
              recommendedPower = 12400,
              raidDurationSec = 300,
              objectives = listOf("중장갑 방어선 돌파 및 Relay 확보", "아군 전원 생존 탈출", "고가치 전술 상자 2개 확보"),
              enemySummary = listOf("AE-Heavy 04 (MG · ARM 8)", "AE-Sniper 03 (RF · 엄폐)", "AE-Trooper 02 (AR)"),
              lootPreview = listOf("Aegis Class-4 중형 방탄판", "SE-80 앵글 포어그립", "고밀도 셀 팩"),
              starsEarned = 3,
            ),
            StageNode(
              id = "df_1_3",
              code = "DF-1-3",
              titleKo = "아에기스 탈출 회랑",
              chapterId = "ch_1",
              isElite = true,
              recommendedPower = 14800,
              raidDurationSec = 360,
              objectives = listOf("적 지휘 소대 전멸 또는 Relay 탈취", "탈출 헥스(-3, 3) 집결", "2x2 보안 케이스 고가치 이송"),
              enemySummary = listOf("AE-Heavy 04 (MG · 고지대)", "AE-Sniper 03 (RF)", "AE-Scout 01 (SMG)"),
              lootPreview = listOf("Prism 4x 마크스맨 조준경", "Wave-80 소음기", "2080 뉴럴 릴레이"),
              starsEarned = 2,
            ),
          ),
      ),
      OperationChapter(
        id = "ch_2",
        indexCode = "2.0",
        titleKo = "제2신호",
        loreBlurb = "구획 간 릴레이 교신이 재개된 고지대 분지. 적 저격수(RF)의 사선과 6면 엄폐를 활용한 기동이 필수입니다.",
        completedNodes = 12,
        totalNodes = 15,
        nodes =
          listOf(
            StageNode(
              id = "df_2_1",
              code = "DF-2-1",
              titleKo = "안개 분지 교전",
              chapterId = "ch_2",
              isElite = false,
              recommendedPower = 15200,
              raidDurationSec = 300,
              objectives = listOf("분지 내 릴레이 점령", "적 저격 분대 무력화", "탈출 성공"),
              enemySummary = listOf("AE-Sniper 03 (RF · Tier 2)", "AE-Trooper 02 (AR)"),
              lootPreview = listOf("Hollow-Point 과압 탄창", "Fast-Lite 정찰 헬멧"),
              starsEarned = 3,
            ),
          ),
      ),
      OperationChapter(
        id = "ch_3",
        indexCode = "3.0",
        titleKo = "오버피팅",
        loreBlurb = "404 소대의 잔존 물자가 매장된 산업 지구. 교역소 물물교환용 기술 부품을 대량 확보할 수 있습니다.",
        completedNodes = 9,
        totalNodes = 15,
        nodes =
          listOf(
            StageNode(
              id = "df_3_1",
              code = "DF-3-1",
              titleKo = "물류 창고 4구역",
              chapterId = "ch_3",
              isElite = true,
              recommendedPower = 17500,
              raidDurationSec = 360,
              objectives = listOf("보급 크레이트 2종 확보", "탈출 지점 생존 도달"),
              enemySummary = listOf("AE-Heavy 04 (MG · Full Cover)", "AE-Scout 01 (SMG)"),
              lootPreview = listOf("Raid-80 확장 배낭 (5x4)", "2080 뉴럴 릴레이"),
              starsEarned = 2,
            ),
          ),
      ),
    )

  val initialPresets: List<LoadoutPreset> =
    listOf(
      LoadoutPreset(
        id = "preset_leva_cqb",
        name = "정비실 기본 (404 기동)",
        dollId = "doll_smg",
        gearIds = mapOf(GearSlot.HELMET to "helm_light", GearSlot.ARMOR to "arm_slick", GearSlot.RIG to "rig_tactical"),
        modIds = mapOf(WeaponModSlot.OPTIC to "mod_holo", WeaponModSlot.MUZZLE to "mod_supp", WeaponModSlot.UNDERBARREL to "mod_grip"),
      ),
      LoadoutPreset(
        id = "preset_leva_ap",
        name = "중장갑 관통 (AP+ 세팅)",
        dollId = "doll_smg",
        gearIds = mapOf(GearSlot.HELMET to "helm_visor", GearSlot.ARMOR to "arm_hex4", GearSlot.BACKPACK to "pack_raid"),
        modIds = mapOf(WeaponModSlot.OPTIC to "mod_holo", WeaponModSlot.MUZZLE to "mod_comp", WeaponModSlot.MAGAZINE to "mod_ap_mag"),
      ),
    )

  val traders: List<TraderProfile> =
    listOf(
      TraderProfile("tr_kalina", "카리나 (보급관)", "일반 방탄복 · 배낭 · 기본 파츠", 3, listOf(ItemCategory.GEAR)),
      TraderProfile("tr_mechanic", "페르시카-80 (총기공)", "AP 탄창 · 조준경 · 소음기/보정기", 4, listOf(ItemCategory.WEAPON_MOD)),
      TraderProfile("tr_barter", "엘모 암시장 브로커", "뉴럴 릴레이 · 고밀도 셀 물물교환", 2, listOf(ItemCategory.BARTER_TECH)),
    )

  fun initialMarketListings(): List<MarketListing> =
    GrayboxCatalog.gearAndModCatalog.flatMapIndexed { idx, item ->
      listOf(
        MarketListing(
          id = "mkt_${item.id}_1",
          item = item,
          sellerName = if (idx % 2 == 0) "Commander_K" else "Sector404_Trade",
          priceRubles = (item.barterValue * 1.15f).toInt(),
          isBarterOnly = false,
          stock = 3,
        ),
        MarketListing(
          id = "mkt_${item.id}_barter",
          item = item,
          sellerName = "Barter_Spec",
          priceRubles = item.barterValue,
          isBarterOnly = true,
          stock = 1,
        ),
      )
    }.sortedBy { it.priceRubles }

  fun initialClaims(): List<ClaimItem> =
    listOf(
      ClaimItem("clm_1", "보험 회수 (DF-1-1)", item = GrayboxCatalog.itemById("mod_holo")),
      ClaimItem("clm_2", "교역소 판매 정산", rublesAmount = 1450),
    )

  fun initialHideoutFacilities(): List<HideoutFacility> =
    listOf(
      HideoutFacility("fac_gen", "주 발전기 (Generator)", 3, true, "전력 안정 공급 중 (시간당 -1 셀)", 1.0f, false),
      HideoutFacility("fac_bench", "총기 개조 작업대 (Workbench)", 2, true, "AP-80 텅스텐 탄창 제작 완료", 1.0f, true, rewardItemId = "mod_ap_mag"),
      HideoutFacility("fac_med", "수복실 (Medstation)", 2, true, "전술인형 외상 자동 수복 대기", 0.65f, false),
      HideoutFacility("fac_res", "자원 수집기 (Collector)", 3, true, "루블 부산물 정제 완료 (+1,200 ₽)", 1.0f, true, rewardRubles = 1200),
      HideoutFacility("fac_qtr", "숙소 (Living Quarters)", 2, true, "스태미나 회복 속도 +18%", 0.85f, false),
    )

  val requisitionBanners: List<RequisitionBanner> =
    listOf(
      RequisitionBanner(
        id = "req_leva",
        titleKo = "404 소대 정예 발주 — UMP45 'Leva'",
        subtitle = "SMG 기동 선봉 및 홀로그램 디코이 모듈 픽업",
        costRubles = 1200,
        rateSummary = "정예(SSR) 2.0% · 전술 파츠(SR) 18.0% · 보급품 80.0%",
        featuredDollId = "doll_smg",
      ),
      RequisitionBanner(
        id = "req_vesper",
        titleKo = "대물 저격 체계 발주 — R-702 'Vesper'",
        subtitle = "완전 엄폐 관통 레일 라이플 & 4배율 광학 스코프",
        costRubles = 1200,
        rateSummary = "정예(SSR) 2.0% · 전술 파츠(SR) 18.0% · 보급품 80.0%",
        featuredDollId = "doll_rf",
      ),
    )
}
