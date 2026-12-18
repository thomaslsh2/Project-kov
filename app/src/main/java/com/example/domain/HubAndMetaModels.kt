package com.example.domain

enum class AppScreen(val titleKo: String, val code: String) {
  MAIN_LOBBY("메인 로비", "UI-01"),
  MODE_SELECT("출격준비", "UI-02"),
  STAGE_BRIEFING("전역 브리핑", "UI-03"),
  LOADING_RAID("작전 동기화", "UI-04"),
  COMBAT_ARENA("작전 전장", "UI-05/06"),
  POST_OP_RESULTS("작전 정산", "UI-07"),
  ARMORY_REFITTING("정비실", "UI-08/09"),
  WEAPON_MODDING("무기 / 파츠", "UI-11"),
  TRADING_POST("교역소", "UI-12A"),
  REQUISITION("발주실", "UI-12B"),
  BASE_HIDEOUT("거점", "UI-12C"),
}

enum class SortieMode(
  val titleKo: String,
  val subtitle: String,
  val code: String,
  val gearLossOn: Boolean,
  val staminaCost: Int,
  val minLevel: Int,
  val rewardSummary: String,
) {
  STORY_CAMPAIGN("스토리 전역", "Story Campaign", "OP-STORY", false, 15, 1, "전술 데이터 · 루블 · 기본 파츠"),
  EXTRACTION_RAID("전술 탈출", "Extraction Raid", "OP-EXTRACT", true, 20, 1, "AP+ 탄창 · Class-4 방탄 · 2080 뉴럴 릴레이"),
  SUPPLY_OPS("보급 작전", "Supply Operations", "OP-SUPPLY", false, 20, 1, "대량 루블(₽) · 고밀도 셀 팩 · 정비 부품"),
  SIMULATION_LAB("모의 작전", "Graybox & Hex Lab", "OP-SIM", false, 0, 1, "무손실 전술 테스트 · 헥스 지형 브러시"),
}

enum class TimeOfDay(val labelKo: String, val warning: String?) {
  DAY("주간 작전 (14:00)", null),
  NIGHT("야간 작전 (23:30)", "야간 시야 제한: 조준기(OPTIC) 미장착 시 명중/사거리 저하 주의"),
}

enum class LobbyBackdrop(val labelKo: String, val envCode: String) {
  BLUE_SECTOR("2080 블루 섹터 야경", "//.SECTOR-04"),
  DAWN_DIORAMA("파스텔 디오라마 주간", "//.AEGIS-DAY"),
  HANGAR_BAY("404 정비 격납고", "//.HANGAR-01"),
}

enum class ShowcasePoseOption(val labelKo: String) {
  IDLE("대기 (Idle)"),
  RUN("기동 (Run)"),
  CROUCH("엄폐 (Crouch)"),
}

data class StageNode(
  val id: String,
  val code: String,
  val titleKo: String,
  val chapterId: String,
  val isElite: Boolean = false,
  val recommendedPower: Int,
  val raidDurationSec: Int,
  val objectives: List<String>,
  val enemySummary: List<String>,
  val lootPreview: List<String>,
  val starsEarned: Int = 3,
)

data class OperationChapter(
  val id: String,
  val indexCode: String,
  val titleKo: String,
  val loreBlurb: String,
  val completedNodes: Int,
  val totalNodes: Int,
  val nodes: List<StageNode>,
)

data class LoadoutPreset(
  val id: String,
  val name: String,
  val dollId: String,
  val gearIds: Map<GearSlot, String>,
  val modIds: Map<WeaponModSlot, String>,
)

data class TraderProfile(
  val id: String,
  val nameKo: String,
  val role: String,
  val loyaltyLevel: Int,
  val focusCategories: List<ItemCategory>,
)

data class MarketListing(
  val id: String,
  val item: EquipmentItem,
  val sellerName: String,
  val priceRubles: Int,
  val isBarterOnly: Boolean = false,
  val stock: Int = 1,
)

data class ClaimItem(
  val id: String,
  val sourceLabel: String,
  val rublesAmount: Int = 0,
  val item: EquipmentItem? = null,
)

data class HideoutFacility(
  val id: String,
  val nameKo: String,
  val level: Int,
  val isPowered: Boolean,
  val craftTitle: String,
  val progress: Float,
  val readyToClaim: Boolean,
  val rewardRubles: Int = 0,
  val rewardItemId: String? = null,
)

data class RequisitionBanner(
  val id: String,
  val titleKo: String,
  val subtitle: String,
  val costRubles: Int,
  val rateSummary: String,
  val featuredDollId: String,
)
