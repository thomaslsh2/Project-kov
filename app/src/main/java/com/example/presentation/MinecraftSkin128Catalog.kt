package com.example.presentation

import com.example.domain.TDollArchetype

data class TDollSkinPalette(
  val skinBase: Int,
  val skinShade: Int,
  val blush: Int,
  val eyeIris: Int,
  val eyeIrisLight: Int,
  val lashColor: Int,
  val hairMain: Int,
  val hairShade: Int,
  val hairDeepShadow: Int,
  val hairLight: Int,
  val hairHighlightGlow: Int,
  val jacketMain: Int,
  val jacketTrim: Int,
  val shirtBase: Int,
  val accentColor: Int,
  val skirtOrPants: Int,
  val bootMain: Int,
  val bootMetal: Int,
  val hasEyeScar: Boolean = false,
  val has404Armband: Boolean = false,
  val hasSidePonytail: Boolean = false,
)

/**
 * Authors HD 128x128 Layered Anime-Minecraft Skins & 128x128 Gear/UMP45 Weapon Atlas.
 * Hair & Skin Workflow:
 * 1) Base fill with crown/side/back brightness variance
 * 2) Layer-2 Overlay for sculpted bangs, side-locks, hair wisps, and twin-tail/wave tips
 * 3) Shadow & translucent specular highlights along brow, hair partings, and nape
 * 4) 16x16 face details: multi-tone eyes, 1px eyelashes, cheek blush, and UMP45 scar
 */
object MinecraftSkinCatalog {
  private val skinCache = mutableMapOf<String, IntArray>()
  private var gearAtlasCache: IntArray? = null

  fun paletteFor(archetype: TDollArchetype, isEnemy: Boolean): TDollSkinPalette =
    if (isEnemy) {
      TDollSkinPalette(
        skinBase = 0xFFD5DBE3.toInt(),
        skinShade = 0xFFADB8C7.toInt(),
        blush = 0xFFBE123C.toInt(),
        eyeIris = 0xFFF43F5E.toInt(),
        eyeIrisLight = 0xFFFDA4AF.toInt(),
        lashColor = 0xFF1F1221.toInt(),
        hairMain = 0xFF3F1D38.toInt(),
        hairShade = 0xFF281024.toInt(),
        hairDeepShadow = 0xFF1A0918.toInt(),
        hairLight = 0xFF6B2D5C.toInt(),
        hairHighlightGlow = 0x99FBCFE8.toInt(),
        jacketMain = 0xFF271B2E.toInt(),
        jacketTrim = 0xFF4C1D3D.toInt(),
        shirtBase = 0xFF1A1421.toInt(),
        accentColor = 0xFFF43F5E.toInt(),
        skirtOrPants = 0xFF1E1926.toInt(),
        bootMain = 0xFF111827.toInt(),
        bootMetal = 0xFF64748B.toInt(),
      )
    } else {
      when (archetype) {
        // UMP45 "Leva": Pastel ivory-peach skin, red-shifted blush/shade, analogous warm ash-brown hair (no white highlight), golden eyes
        TDollArchetype.SMG ->
          TDollSkinPalette(
            skinBase = 0xFFFFF0E4.toInt(),
            skinShade = 0xFFF2C8B8.toInt(),
            blush = 0x99F38D88.toInt(),
            eyeIris = 0xFFE58E0B.toInt(),
            eyeIrisLight = 0xFFFCD34D.toInt(),
            lashColor = 0xFF2B2023.toInt(),
            hairMain = 0xFFBA9F8C.toInt(),
            hairShade = 0xFF967966.toInt(),
            hairDeepShadow = 0xFF6B5244.toInt(),
            hairLight = 0xFFC7AE9C.toInt(),
            hairHighlightGlow = 0xFFA88B78.toInt(),
            jacketMain = 0xFF1E222B.toInt(),
            jacketTrim = 0xFF323949.toInt(),
            shirtBase = 0xFFF4F6FA.toInt(),
            accentColor = 0xFFF59E0B.toInt(),
            skirtOrPants = 0xFF191D26.toInt(),
            bootMain = 0xFF14171F.toInt(),
            bootMetal = 0xFF94A3B8.toInt(),
            hasEyeScar = true,
            has404Armband = true,
            hasSidePonytail = true,
          )
        TDollArchetype.SG ->
          TDollSkinPalette(
            skinBase = 0xFFFFEFE3.toInt(),
            skinShade = 0xFFF1C6B6.toInt(),
            blush = 0x99F38D88.toInt(),
            eyeIris = 0xFF0D9488.toInt(),
            eyeIrisLight = 0xFF5EEAD4.toInt(),
            lashColor = 0xFF163836.toInt(),
            hairMain = 0xFF4FD1C5.toInt(),
            hairShade = 0xFF2C9C91.toInt(),
            hairDeepShadow = 0xFF1A6B63.toInt(),
            hairLight = 0xFF68DFD3.toInt(),
            hairHighlightGlow = 0xFF3AB8AC.toInt(),
            jacketMain = 0xFF334155.toInt(),
            jacketTrim = 0xFF475569.toInt(),
            shirtBase = 0xFFE2E8F0.toInt(),
            accentColor = 0xFF2DD4BF.toInt(),
            skirtOrPants = 0xFF1E293B.toInt(),
            bootMain = 0xFF1E293B.toInt(),
            bootMetal = 0xFFCBD5E1.toInt(),
          )
        TDollArchetype.AR ->
          TDollSkinPalette(
            skinBase = 0xFFFFF0E4.toInt(),
            skinShade = 0xFFF2C8B8.toInt(),
            blush = 0x99F79490.toInt(),
            eyeIris = 0xFF2563EB.toInt(),
            eyeIrisLight = 0xFF93C5FD.toInt(),
            lashColor = 0xFF431624.toInt(),
            hairMain = 0xFFF498A5.toInt(),
            hairShade = 0xFFD96F7E.toInt(),
            hairDeepShadow = 0xFFA34353.toInt(),
            hairLight = 0xFFFAACB7.toInt(),
            hairHighlightGlow = 0xFFE68392.toInt(),
            jacketMain = 0xFF2E3B56.toInt(),
            jacketTrim = 0xFF47597E.toInt(),
            shirtBase = 0xFFF8FAFC.toInt(),
            accentColor = 0xFF60A5FA.toInt(),
            skirtOrPants = 0xFF1E293B.toInt(),
            bootMain = 0xFF27272A.toInt(),
            bootMetal = 0xFF94A3B8.toInt(),
          )
        TDollArchetype.RF ->
          TDollSkinPalette(
            skinBase = 0xFFFFF1E6.toInt(),
            skinShade = 0xFFF2C9BA.toInt(),
            blush = 0x99F59690.toInt(),
            eyeIris = 0xFF9333EA.toInt(),
            eyeIrisLight = 0xFFD8B4FE.toInt(),
            lashColor = 0xFF2E174D.toInt(),
            hairMain = 0xFFB09FF2.toInt(),
            hairShade = 0xFF8872D8.toInt(),
            hairDeepShadow = 0xFF5D46A8.toInt(),
            hairLight = 0xFFC2B4F8.toInt(),
            hairHighlightGlow = 0xFF9B87E6.toInt(),
            jacketMain = 0xFF3B3654.toInt(),
            jacketTrim = 0xFF564E7A.toInt(),
            shirtBase = 0xFFF1F5F9.toInt(),
            accentColor = 0xFFC084FC.toInt(),
            skirtOrPants = 0xFF252236.toInt(),
            bootMain = 0xFF1E1B2E.toInt(),
            bootMetal = 0xFFD4AF37.toInt(),
          )
        TDollArchetype.MG ->
          TDollSkinPalette(
            skinBase = 0xFFFFEFE3.toInt(),
            skinShade = 0xFFF1C6B6.toInt(),
            blush = 0x99F49088.toInt(),
            eyeIris = 0xFF0284C7.toInt(),
            eyeIrisLight = 0xFF7DD3FC.toInt(),
            lashColor = 0xFF3B280D.toInt(),
            hairMain = 0xFFEAC54F.toInt(),
            hairShade = 0xFFC79B2A.toInt(),
            hairDeepShadow = 0xFF8F6A14.toInt(),
            hairLight = 0xFFF2D269.toInt(),
            hairHighlightGlow = 0xFFD9B03B.toInt(),
            jacketMain = 0xFF3F4B3B.toInt(),
            jacketTrim = 0xFF5B6B56.toInt(),
            shirtBase = 0xFFECFCCB.toInt(),
            accentColor = 0xFF94A3B8.toInt(),
            skirtOrPants = 0xFF273026.toInt(),
            bootMain = 0xFF1C211B.toInt(),
            bootMetal = 0xFF94A3B8.toInt(),
          )
        TDollArchetype.HG ->
          TDollSkinPalette(
            skinBase = 0xFFFFF0E4.toInt(),
            skinShade = 0xFFF2C8B8.toInt(),
            blush = 0x99F49088.toInt(),
            eyeIris = 0xFF059669.toInt(),
            eyeIrisLight = 0xFF6EE7B7.toInt(),
            lashColor = 0xFF12382C.toInt(),
            hairMain = 0xFF7EDCB2.toInt(),
            hairShade = 0xFF4BB88A.toInt(),
            hairDeepShadow = 0xFF28825D.toInt(),
            hairLight = 0xFF95E5C1.toInt(),
            hairHighlightGlow = 0xFF62CA9D.toInt(),
            jacketMain = 0xFF1E3A3A.toInt(),
            jacketTrim = 0xFF2D5555.toInt(),
            shirtBase = 0xFFF8FAFC.toInt(),
            accentColor = 0xFF34D399.toInt(),
            skirtOrPants = 0xFF162727.toInt(),
            bootMain = 0xFF182222.toInt(),
            bootMetal = 0xFFE2E8F0.toInt(),
          )
      }
    }

  fun getSkinPixels(archetype: TDollArchetype, isEnemy: Boolean): IntArray {
    val key = "${archetype.name}_$isEnemy"
    return skinCache.getOrPut(key) { buildSkin128(paletteFor(archetype, isEnemy), isEnemy) }
  }

  private fun buildSkin128(p: TDollSkinPalette, isEnemy: Boolean): IntArray {
    val c = PixelCanvas128()
    val uv = MinecraftSkin128UvRegions

    // =========================================================================
    // 1. HEAD INNER BASE (16x16x16 at 0,0): Full Rounded Hair Base + Low-Eye Cute Face
    // =========================================================================
    val hb = uv.HEAD_BASE
    // Step 1: Fill base hair skeleton with analogous same-family shading (no white highlights)
    c.fillRect(hb.top.u, hb.top.v, 16, 16, p.hairLight)
    c.fillRect(hb.top.u + 2, hb.top.v + 2, 12, 12, p.hairMain)
    c.fillRect(hb.bottom.u, hb.bottom.v, 16, 16, p.hairDeepShadow)

    c.fillRect(hb.back.u, hb.back.v, 16, 16, p.hairMain)
    c.fillRect(hb.back.u, hb.back.v + 10, 16, 6, p.hairShade)
    c.fillRect(hb.back.u + 2, hb.back.v + 13, 12, 3, p.hairDeepShadow)
    for (x in listOf(3, 6, 9, 12)) {
      c.fillRect(hb.back.u + x, hb.back.v + 4, 1, 8, p.hairShade)
      c.set(hb.back.u + x + 1, hb.back.v + 5, p.hairLight)
    }

    // Sides (Right & Left): full hair frame + analogous strand shading + smooth step into cheek skin
    c.fillRect(hb.right.u, hb.right.v, 16, 16, p.hairMain)
    c.fillRect(hb.right.u, hb.right.v + 12, 10, 4, p.hairShade)
    c.fillRect(hb.right.u + 11, hb.right.v + 7, 5, 9, p.skinBase)
    c.fillRect(hb.right.u + 10, hb.right.v + 6, 1, 10, p.hairDeepShadow)
    c.fillRect(hb.right.u + 11, hb.right.v + 15, 5, 1, p.skinShade)
    c.fillRect(hb.right.u + 3, hb.right.v + 3, 2, 8, p.hairShade)
    c.fillRect(hb.right.u + 7, hb.right.v + 2, 2, 9, p.hairHighlightGlow)

    c.fillRect(hb.left.u, hb.left.v, 16, 16, p.hairMain)
    c.fillRect(hb.left.u + 6, hb.left.v + 12, 10, 4, p.hairShade)
    c.fillRect(hb.left.u, hb.left.v + 7, 5, 9, p.skinBase)
    c.fillRect(hb.left.u + 5, hb.left.v + 6, 1, 10, p.hairDeepShadow)
    c.fillRect(hb.left.u, hb.left.v + 15, 5, 1, p.skinShade)
    c.fillRect(hb.left.u + 7, hb.left.v + 2, 2, 9, p.hairHighlightGlow)
    c.fillRect(hb.left.u + 11, hb.left.v + 3, 2, 8, p.hairShade)

    // Face Front (16,16,16,16): Lowered eye proportion, NO eyebrows/mouth, warm red-shifted shadow
    val fx = hb.front.u
    val fy = hb.front.v
    c.fillRect(fx, fy, 16, 16, p.skinBase)
    // Inner hairline base + pre-shaded forehead shadow underneath where outer bangs drape
    c.fillRect(fx, fy, 16, 5, p.hairMain)
    c.fillRect(fx, fy + 5, 2, 11, p.hairShade)
    c.fillRect(fx + 14, fy + 5, 2, 11, p.hairShade)
    // Irregular stepped forehead shadow matching 3-4-2-5 bang rhythm
    c.fillRect(fx + 2, fy + 5, 3, 2, p.skinShade)
    c.fillRect(fx + 5, fy + 5, 3, 3, p.skinShade)
    c.fillRect(fx + 8, fy + 5, 3, 1, p.skinShade)
    c.fillRect(fx + 11, fy + 5, 3, 3, p.skinShade)
    // Soft warm chin contour (red-shifted, no gray/black)
    c.fillRect(fx + 3, fy + 15, 10, 1, p.skinShade)
    c.set(fx + 2, fy + 15, p.hairDeepShadow)
    c.set(fx + 13, fy + 15, p.hairDeepShadow)

    // Lowered Crisp Eyes (y=9..12) — NO mouth or eyebrows, dark upper eyelash + distinct pupil/iris!
    paintEye128(c, fx + 3, fy + 9, isLeftOnFace = true, p = p)
    paintEye128(c, fx + 10, fy + 9, isLeftOnFace = false, p = p)

    // 1px soft cheek blush & translucent skin highlights (nose bridge + upper cheeks)
    c.blendPixel(fx + 2, fy + 13, p.blush)
    c.blendPixel(fx + 3, fy + 13, p.blush)
    c.blendPixel(fx + 12, fy + 13, p.blush)
    c.blendPixel(fx + 13, fy + 13, p.blush)
    c.blendPixel(fx + 7, fy + 12, 0x55FFFFFF) // nose highlight
    c.blendPixel(fx + 8, fy + 12, 0x44FFFFFF)
    c.blendPixel(fx + 2, fy + 12, 0x33FFFFFF) // cheek specular
    c.blendPixel(fx + 13, fy + 12, 0x33FFFFFF)

    if (p.hasEyeScar) {
      // Delicate vertical scar over left eye (viewer right, x=11)
      c.set(fx + 11, fy + 8, 0xFFD28778.toInt())
      c.set(fx + 11, fy + 13, 0xFFD28778.toInt())
      c.set(fx + 11, fy + 14, 0xFFE3A89A.toInt())
    }

    // =========================================================================
    // 2. HEAD OUTER OVERLAY (64,0): Analogous Hair Shading, Transparent Gaps & Leva Layer
    // =========================================================================
    val ho = uv.HEAD_OVERLAY
    // Rounded crown top with transparent corner pixels + analogous warm tone shading (zero white bands)
    c.fillRect(ho.top.u + 1, ho.top.v + 1, 14, 14, p.hairMain)
    c.fillRect(ho.top.u + 2, ho.top.v + 2, 12, 4, p.hairLight)
    for (x in listOf(3, 6, 9, 12)) {
      c.fillRect(ho.top.u + x, ho.top.v + 3, 1, 9, p.hairHighlightGlow)
    }
    c.set(ho.top.u + 7, ho.top.v + 8, p.hairDeepShadow)

    // Asymmetrical Front Bang Strands (irregular 3-4-2-5 stepped lengths, 1px gaps, crisp tips keeping y=9 eyelashes readable)
    c.fillRect(ho.front.u + 1, ho.front.v, 14, 4, p.hairMain)
    // Subtle analogous hair strand shading in upper bangs (no white streaks)
    for (x in listOf(2, 5, 8, 11, 13)) {
      c.fillRect(ho.front.u + x, ho.front.v + 1, 1, 3, p.hairHighlightGlow)
    }
    c.fillRect(ho.front.u + 3, ho.front.v + 2, 3, 1, p.hairLight)
    c.fillRect(ho.front.u + 9, ho.front.v + 2, 3, 1, p.hairLight)
    // Strand 1 (left side lock draping down side of face)
    c.fillRect(ho.front.u, ho.front.v + 2, 2, 11, p.hairMain)
    c.set(ho.front.u, ho.front.v + 13, p.hairDeepShadow)
    c.set(ho.front.u + 1, ho.front.v + 13, p.hairShade)
    // Strand 2 (x=3..4: x=3 wispy tip lightly grazes y=9 inner/outer edge, x=4 stops at y=8 so dark eyelash & pupil pop!)
    c.fillRect(ho.front.u + 3, ho.front.v + 4, 2, 4, p.hairMain)
    c.set(ho.front.u + 3, ho.front.v + 8, p.hairMain)
    c.set(ho.front.u + 3, ho.front.v + 9, p.hairShade)
    c.set(ho.front.u + 4, ho.front.v + 8, p.hairShade)
    // Strand 3 (center-left x=6..8, stepped nose bridge lock, gap at x=5 & x=9)
    c.fillRect(ho.front.u + 6, ho.front.v + 4, 3, 3, p.hairMain)
    c.fillRect(ho.front.u + 6, ho.front.v + 7, 2, 1, p.hairShade)
    c.set(ho.front.u + 7, ho.front.v + 8, p.hairDeepShadow)
    // Strand 4 (x=10..11: x=10 stops at y=8 leaving y=9 dark eyelash crisp, x=11 wispy tip grazes y=9)
    c.fillRect(ho.front.u + 10, ho.front.v + 4, 2, 4, p.hairMain)
    c.set(ho.front.u + 10, ho.front.v + 8, p.hairShade)
    c.set(ho.front.u + 11, ho.front.v + 8, p.hairMain)
    c.set(ho.front.u + 11, ho.front.v + 9, p.hairShade)
    // Strand 5 (right framing lock x=13..15, stepped tips + stray wisp, gap at x=12)
    c.fillRect(ho.front.u + 14, ho.front.v + 2, 2, 12, p.hairMain)
    c.set(ho.front.u + 13, ho.front.v + 6, p.hairMain)
    c.set(ho.front.u + 14, ho.front.v + 14, p.hairDeepShadow)
    c.set(ho.front.u + 15, ho.front.v + 13, p.hairDeepShadow)

    if (p.hasSidePonytail) {
      // UMP45 "Leva" Exclusive Outer Hair Layer (analogous ash-brown shading + side ponytail + ribbon)
      c.fillRect(ho.right.u + 1, ho.right.v + 1, 15, 11, p.hairMain)
      c.fillRect(ho.right.u + 11, ho.right.v + 6, 5, 9, p.hairMain)
      c.fillRect(ho.right.u + 12, ho.right.v + 13, 4, 2, p.hairShade)
      c.set(ho.right.u + 13, ho.right.v + 15, p.hairDeepShadow)
      // Side ponytail hair gather & analogous shaded strands on right side (u=2..8, v=6..15)
      c.fillRect(ho.right.u + 2, ho.right.v + 6, 7, 8, p.hairMain)
      c.fillRect(ho.right.u + 3, ho.right.v + 7, 2, 6, p.hairLight) // soft analogous strand depth
      c.fillRect(ho.right.u + 6, ho.right.v + 7, 2, 7, p.hairShade)
      c.set(ho.right.u + 2, ho.right.v + 14, p.hairDeepShadow)
      c.set(ho.right.u + 4, ho.right.v + 15, p.hairDeepShadow)
      c.set(ho.right.u + 6, ho.right.v + 15, p.hairDeepShadow)
      c.set(ho.right.u + 8, ho.right.v + 14, p.hairDeepShadow)
      // Signature black-and-amber tactical hair ribbon + trailing ribbon tails
      c.fillRect(ho.right.u + 3, ho.right.v + 2, 2, 3, p.jacketMain)
      c.fillRect(ho.right.u + 7, ho.right.v + 2, 2, 3, p.jacketMain)
      c.fillRect(ho.right.u + 5, ho.right.v + 2, 2, 2, p.accentColor)
      c.set(ho.right.u + 4, ho.right.v + 5, p.jacketMain)
      c.set(ho.right.u + 3, ho.right.v + 6, p.accentColor)
      c.set(ho.right.u + 7, ho.right.v + 5, p.jacketMain)
      c.set(ho.right.u + 8, ho.right.v + 6, p.accentColor)
      c.fillRect(ho.right.u + 9, ho.right.v + 3, 5, 1, p.hairHighlightGlow)

      // Left temple tucked cleanly behind ear + diagonal sweep lines toward right ponytail
      c.fillRect(ho.left.u, ho.left.v + 1, 15, 9, p.hairMain)
      c.fillRect(ho.left.u, ho.left.v + 6, 4, 9, p.hairMain)
      c.fillRect(ho.left.u, ho.left.v + 14, 3, 1, p.hairDeepShadow)
      c.fillRect(ho.left.u + 5, ho.left.v + 9, 9, 2, p.hairShade)
      c.set(ho.left.u + 6, ho.left.v + 11, p.hairDeepShadow)
      c.set(ho.left.u + 10, ho.left.v + 11, p.hairDeepShadow)
      c.fillRect(ho.left.u + 4, ho.left.v + 3, 8, 2, p.hairHighlightGlow)

      // Back hair: asymmetrical swept-right nape bob flowing into right side ponytail
      c.fillRect(ho.back.u + 1, ho.back.v, 14, 10, p.hairMain)
      c.fillRect(ho.back.u + 1, ho.back.v + 8, 9, 3, p.hairShade)
      c.fillRect(ho.back.u + 9, ho.back.v + 6, 6, 6, p.hairMain)
      c.fillRect(ho.back.u + 11, ho.back.v + 10, 4, 3, p.hairShade)
      c.set(ho.back.u + 3, ho.back.v + 11, p.hairDeepShadow)
      c.set(ho.back.u + 7, ho.back.v + 11, p.hairDeepShadow)
      c.set(ho.back.u + 12, ho.back.v + 13, p.hairDeepShadow)
      c.fillRect(ho.back.u + 4, ho.back.v + 3, 7, 2, p.hairHighlightGlow)
      c.fillRect(ho.back.u + 10, ho.back.v + 5, 4, 2, p.hairShade)
    } else {
      // Continuous Side Hair (Left/Right overlay connected seamlessly to front side locks, analogous shading)
      c.fillRect(ho.right.u + 1, ho.right.v + 1, 15, 11, p.hairMain)
      c.fillRect(ho.right.u + 11, ho.right.v + 6, 5, 8, p.hairMain)
      c.fillRect(ho.right.u + 2, ho.right.v + 12, 12, 2, p.hairShade)
      c.set(ho.right.u + 13, ho.right.v + 14, p.hairDeepShadow)
      c.fillRect(ho.right.u + 4, ho.right.v + 3, 3, 7, p.hairHighlightGlow)
      c.fillRect(ho.right.u + 9, ho.right.v + 2, 2, 8, p.hairLight)

      c.fillRect(ho.left.u, ho.left.v + 1, 15, 11, p.hairMain)
      c.fillRect(ho.left.u, ho.left.v + 6, 5, 8, p.hairMain)
      c.fillRect(ho.left.u + 2, ho.left.v + 12, 12, 2, p.hairShade)
      c.set(ho.left.u + 2, ho.left.v + 14, p.hairDeepShadow)
      c.fillRect(ho.left.u + 5, ho.left.v + 2, 2, 8, p.hairLight)
      c.fillRect(ho.left.u + 9, ho.left.v + 3, 3, 7, p.hairHighlightGlow)

      // Back wave tips & layered strands with analogous shading
      c.fillRect(ho.back.u + 1, ho.back.v, 14, 13, p.hairMain)
      c.fillRect(ho.back.u + 2, ho.back.v + 13, 4, 2, p.hairShade)
      c.fillRect(ho.back.u + 10, ho.back.v + 13, 4, 2, p.hairShade)
      c.fillRect(ho.back.u + 6, ho.back.v + 13, 4, 2, p.hairHighlightGlow)
      c.set(ho.back.u + 3, ho.back.v + 15, p.hairDeepShadow)
      c.set(ho.back.u + 12, ho.back.v + 15, p.hairDeepShadow)
      c.fillRect(ho.back.u + 4, ho.back.v + 3, 2, 8, p.hairHighlightGlow)
      c.fillRect(ho.back.u + 10, ho.back.v + 3, 2, 8, p.hairHighlightGlow)
    }

    if (isEnemy) {
      c.fillRect(ho.front.u + 2, ho.front.v + 9, 12, 3, 0xCCF43F5E.toInt())
    }

    // =========================================================================
    // 3. TORSO BASE + LAYER 2 JACKET, COLLAR, BUST CONTOUR & SKIRT (32,32 & 32,64)
    // =========================================================================
    val tb = uv.TORSO_BASE
    c.fillBoxAllFaces(tb, p.jacketMain)
    // Exposed V-neck collarbone + crisp white collared shirt + dark/gold necktie
    val tf = tb.front
    c.fillRect(tf.u + 4, tf.v, 8, 12, p.shirtBase)
    // Neck & collarbone V-shadow
    c.fillRect(tf.u + 6, tf.v, 4, 2, p.skinBase)
    c.fillRect(tf.u + 7, tf.v + 1, 2, 1, p.skinShade)
    // Pointed white shirt collar flaps
    c.set(tf.u + 5, tf.v + 1, p.shirtBase)
    c.set(tf.u + 10, tf.v + 1, p.shirtBase)
    c.fillRect(tf.u + 5, tf.v + 2, 2, 1, 0xFFDCE3EE.toInt())
    c.fillRect(tf.u + 9, tf.v + 2, 2, 1, 0xFFDCE3EE.toInt())
    // Dark charcoal tie with amber clip & stripe
    c.fillRect(tf.u + 7, tf.v + 2, 2, 9, p.jacketMain)
    c.fillRect(tf.u + 7, tf.v + 4, 2, 1, p.accentColor)
    c.fillRect(tf.u + 7, tf.v + 9, 2, 1, p.accentColor)
    // Contoured bust shading on shirt front (creates depth on 3D chest volume)
    c.fillRect(tf.u + 3, tf.v + 5, 4, 3, p.shirtBase)
    c.fillRect(tf.u + 9, tf.v + 5, 4, 3, p.shirtBase)
    c.fillRect(tf.u + 3, tf.v + 8, 4, 1, 0xFFCBD5E1.toInt()) // under-bust shadow
    c.fillRect(tf.u + 9, tf.v + 8, 4, 1, 0xFFCBD5E1.toInt())

    // Waist belt, metal buckle, and pleated skirt hem
    c.fillRect(tf.u, tf.v + 15, 16, 2, p.bootMetal)
    c.fillRect(tf.u + 6, tf.v + 15, 4, 2, p.accentColor)
    c.fillRect(tf.u, tf.v + 17, 16, 7, p.skirtOrPants)
    c.fillRect(tb.back.u, tb.back.v + 17, 16, 7, p.skirtOrPants)
    c.fillRect(tb.right.u, tb.right.v + 17, 8, 7, p.skirtOrPants)
    c.fillRect(tb.left.u, tb.left.v + 17, 8, 7, p.skirtOrPants)
    c.drawVerticalLines(FaceUv(tf.u, tf.v + 17, 16, 7), stride = 4, color = p.jacketTrim, startOffset = 2)
    c.drawVerticalLines(FaceUv(tb.back.u, tb.back.v + 17, 16, 7), stride = 4, color = p.jacketTrim, startOffset = 2)
    c.fillRect(tf.u, tf.v + 23, 16, 1, p.accentColor) // subtle UMP45 yellow skirt stripe
    c.fillRect(tb.back.u, tb.back.v + 23, 16, 1, p.accentColor)

    // Layer 2 Open Jacket Panels, Lapels, Collar & Back 404 Emblem
    val to = uv.TORSO_OVERLAY
    c.fillRect(to.front.u, to.front.v + 1, 4, 14, p.jacketMain)
    c.fillRect(to.front.u + 12, to.front.v + 1, 4, 14, p.jacketMain)
    c.fillRect(to.front.u + 3, to.front.v + 1, 1, 13, p.jacketTrim) // crisp inner lapel edge
    c.fillRect(to.front.u + 12, to.front.v + 1, 1, 13, p.jacketTrim)
    c.fillRect(to.front.u + 4, to.front.v + 12, 8, 2, p.jacketMain) // cropped jacket lower hem
    c.fillRect(to.front.u + 2, to.front.v + 3, 1, 10, p.accentColor) // gold tactical zipper/piping
    c.fillRect(to.front.u + 13, to.front.v + 3, 1, 10, p.accentColor)
    c.fillRect(to.back.u, to.back.v, 16, 15, p.jacketMain)
    c.fillRect(to.back.u + 4, to.back.v + 4, 8, 2, p.accentColor) // 404 back stripe
    c.fillRect(to.right.u, to.right.v + 1, 8, 14, p.jacketTrim)
    c.fillRect(to.left.u, to.left.v + 1, 8, 14, p.jacketTrim)

    // =========================================================================
    // 4. ARMS & LEGS (128x128 Slim Arms 6x24x8, Legs 8x24x8 with Upper/Lower Joint Detail)
    // =========================================================================
    paintSlimArm128(uv.RIGHT_ARM_SLIM_BASE, uv.RIGHT_ARM_SLIM_OVERLAY, c, p, isLeftArm = false)
    paintSlimArm128(uv.LEFT_ARM_SLIM_BASE, uv.LEFT_ARM_SLIM_OVERLAY, c, p, isLeftArm = true)
    paintLeg128(uv.RIGHT_LEG_BASE, uv.RIGHT_LEG_OVERLAY, c, p, isRightLeg = true)
    paintLeg128(uv.LEFT_LEG_BASE, uv.LEFT_LEG_OVERLAY, c, p, isRightLeg = false)

    return c.pixels
  }

  private fun lerpArgb(a: Int, b: Int, t: Float): Int {
    val clamped = t.coerceIn(0f, 1f)
    val aA = (a ushr 24) and 0xFF
    val aR = (a ushr 16) and 0xFF
    val aG = (a ushr 8) and 0xFF
    val aB = a and 0xFF
    val bA = (b ushr 24) and 0xFF
    val bR = (b ushr 16) and 0xFF
    val bG = (b ushr 8) and 0xFF
    val bB = b and 0xFF
    val rA = (aA + (bA - aA) * clamped).toInt()
    val rR = (aR + (bR - aR) * clamped).toInt()
    val rG = (aG + (bG - aG) * clamped).toInt()
    val rB = (aB + (bB - aB) * clamped).toInt()
    return (rA shl 24) or (rR shl 16) or (rG shl 8) or rB
  }

  private fun paintEye128(
    c: PixelCanvas128,
    ex: Int,
    ey: Int,
    isLeftOnFace: Boolean,
    p: TDollSkinPalette,
  ) {
    val scleraWhite = 0xFFFFFFFF.toInt()
    val scleraShade = 0xFFEAE3DE.toInt()
    val upperLashDark = lerpArgb(p.lashColor, 0xFF1A1417.toInt(), 0.45f)
    val irisTopDark = lerpArgb(p.eyeIris, upperLashDark, 0.42f)
    val pupilCore = lerpArgb(p.eyeIris, 0xFF18141C.toInt(), 0.72f)
    val irisMidBright = lerpArgb(p.eyeIris, p.eyeIrisLight, 0.50f)

    // Crisp dark upper eyelash bar across the eye + 1px curved outer eyelash wing
    c.fillRect(ex, ey, 3, 1, upperLashDark)
    if (isLeftOnFace) {
      c.set(ex - 1, ey, upperLashDark)
      c.set(ex - 1, ey + 1, p.lashColor)
    } else {
      c.set(ex + 3, ey, upperLashDark)
      c.set(ex + 3, ey + 1, p.lashColor)
    }

    // Crisp outer sclera column + distinct 2x3 iris with dark pupil core, crisp white catchlights & bright lower gradient
    val lowerGlint = lerpArgb(p.eyeIrisLight, scleraWhite, 0.72f)
    if (isLeftOnFace) {
      c.set(ex, ey + 1, scleraShade)
      c.set(ex, ey + 2, scleraWhite)
      c.set(ex, ey + 3, scleraWhite)

      // Upper iris + crisp white catchlight framed inside upper-right iris (separated from sclera)
      c.set(ex + 1, ey + 1, irisTopDark)
      c.set(ex + 2, ey + 1, scleraWhite)
      // Mid iris + unmistakable dark pupil core
      c.set(ex + 1, ey + 2, pupilCore)
      c.set(ex + 2, ey + 2, p.eyeIris)
      // Luminous lower iris crescent + secondary white highlight glint
      c.set(ex + 1, ey + 3, lowerGlint)
      c.set(ex + 2, ey + 3, p.eyeIrisLight)
    } else {
      c.set(ex + 2, ey + 1, scleraShade)
      c.set(ex + 2, ey + 2, scleraWhite)
      c.set(ex + 2, ey + 3, scleraWhite)

      // Upper iris + crisp white catchlight framed inside upper-left iris (separated from sclera)
      c.set(ex, ey + 1, scleraWhite)
      c.set(ex + 1, ey + 1, irisTopDark)
      // Mid iris + unmistakable dark pupil core
      c.set(ex, ey + 2, p.eyeIris)
      c.set(ex + 1, ey + 2, pupilCore)
      // Luminous lower iris crescent + secondary white highlight glint
      c.set(ex, ey + 3, p.eyeIrisLight)
      c.set(ex + 1, ey + 3, lowerGlint)
    }
  }

  private fun paintSlimArm128(
    base: BoxUvMap,
    overlay: BoxUvMap,
    c: PixelCanvas128,
    p: TDollSkinPalette,
    isLeftArm: Boolean,
  ) {
    c.fillBoxAllFaces(base, p.jacketMain)
    for (f in listOf(base.front, base.back, base.left, base.right)) {
      // Elbow seam shading at y=11..12
      c.fillRect(f.u, f.v + 11, f.w, 2, p.jacketTrim)
      // Forearm skin + black fingerless tactical glove + fingertips
      c.fillRect(f.u, f.v + 14, f.w, 4, p.skinBase)
      c.fillRect(f.u, f.v + 18, f.w, 4, p.bootMain)
      c.fillRect(f.u, f.v + 22, f.w, 2, p.skinBase)
    }
    c.fillRect(base.bottom.u, base.bottom.v, base.bottom.w, base.bottom.h, p.skinBase)

    // Layer 2 Jacket Sleeves & Folded Cuffs + UMP45 404 Armband
    for (f in listOf(overlay.front, overlay.back, overlay.left, overlay.right)) {
      c.fillRect(f.u, f.v, f.w, 13, p.jacketTrim)
      c.fillRect(f.u, f.v + 13, f.w, 2, p.bootMetal)
      if (isLeftArm && p.has404Armband) {
        c.fillRect(f.u, f.v + 4, f.w, 4, p.accentColor)
        c.set(f.u + 1, f.v + 5, 0xFF1E293B.toInt())
        c.set(f.u + f.w - 2, f.v + 5, 0xFF1E293B.toInt())
      }
    }
  }

  private fun paintLeg128(
    base: BoxUvMap,
    overlay: BoxUvMap,
    c: PixelCanvas128,
    p: TDollSkinPalette,
    isRightLeg: Boolean,
  ) {
    for (f in listOf(base.front, base.back, base.left, base.right)) {
      // Upper thigh skin (y=0..5), thigh-high dark stocking (y=6..15), combat boot (y=16..23)
      c.fillRect(f.u, f.v, f.w, 6, p.skinBase)
      c.fillRect(f.u, f.v + 6, f.w, 1, p.skinShade) // stocking garter rim shadow
      c.fillRect(f.u, f.v + 7, f.w, 9, p.skirtOrPants)
      c.fillRect(f.u, f.v + 16, f.w, 6, p.bootMain)
      c.fillRect(f.u, f.v + 22, f.w, 2, 0xFF0F172A.toInt())
    }
    c.fillRect(base.top.u, base.top.v, base.top.w, base.top.h, p.skinBase)
    c.fillRect(base.bottom.u, base.bottom.v, base.bottom.w, base.bottom.h, 0xFF0F172A.toInt())

    // Layer 2: Boot buckles, knee-pad trim & right-thigh tactical holster
    for (f in listOf(overlay.front, overlay.left, overlay.right)) {
      c.fillRect(f.u + 2, f.v + 16, 4, 2, p.bootMetal)
      c.fillRect(f.u + 2, f.v + 19, 4, 1, p.bootMetal)
      if (isRightLeg) {
        c.fillRect(f.u, f.v + 4, f.w, 2, p.accentColor)
        c.fillRect(f.u, f.v + 8, f.w, 4, p.jacketTrim)
      }
    }
  }

  /**
   * Builds and caches the HD 128x128 Gear & UMP45 Weapon Texture Atlas.
   */
  fun getGearAndWeaponAtlasPixels(): IntArray {
    gearAtlasCache?.let { return it }
    val c = PixelCanvas128()
    val uv = GearAndWeapon128UvRegions

    // 1. FAST-Lite Recon Helmet
    c.fillBoxAllFaces(uv.HELM_FAST, 0xFF566376.toInt())
    c.drawCheckerBorder(uv.HELM_FAST.front, 0xFF64748B.toInt(), 0xFF3E4A5C.toInt())
    c.fillRect(uv.HELM_FAST.front.u + 6, uv.HELM_FAST.front.v + 2, 6, 4, 0xFF94A3B8.toInt()) // NVG shroud
    c.fillRect(uv.HELM_FAST.right.u + 4, uv.HELM_FAST.right.v + 3, 10, 2, 0xFFCBD5E1.toInt()) // ARC rails
    c.fillRect(uv.HELM_FAST.left.u + 4, uv.HELM_FAST.left.v + 3, 10, 2, 0xFFCBD5E1.toInt())

    // 2. Altyn-80 Helmet & Visor
    c.fillBoxAllFaces(uv.HELM_ALTYN, 0xFF384252.toInt())
    c.drawCheckerBorder(uv.HELM_ALTYN.top, 0xFF475569.toInt(), 0xFF28303D.toInt())
    c.fillBoxAllFaces(uv.ALTYN_VISOR, 0xFF475569.toInt())
    c.fillRect(uv.ALTYN_VISOR.front.u + 2, uv.ALTYN_VISOR.front.v + 2, 10, 2, 0xFF38BDF8.toInt())

    // 3. Class-3 Slick Plate Carrier (MOLLE stitching + 404 patch)
    c.fillBoxAllFaces(uv.ARMOR_SLICK, 0xFF4B5563.toInt())
    c.drawCheckerBorder(uv.ARMOR_SLICK.front, 0xFF64748B.toInt(), 0xFF334155.toInt())
    for (row in listOf(4, 7, 10)) {
      c.fillRect(uv.ARMOR_SLICK.front.u + 2, uv.ARMOR_SLICK.front.v + row, 14, 1, 0xFF334155.toInt())
    }
    c.fillRect(uv.ARMOR_SLICK.front.u + 6, uv.ARMOR_SLICK.front.v + 2, 6, 2, 0xFFF59E0B.toInt())

    // 4. Class-4 Heavy Plate + Pauldrons
    c.fillBoxAllFaces(uv.ARMOR_HEAVY, 0xFF334155.toInt())
    c.drawCheckerBorder(uv.ARMOR_HEAVY.front, 0xFF475569.toInt(), 0xFF1E293B.toInt())
    c.fillRect(uv.ARMOR_HEAVY.front.u + 4, uv.ARMOR_HEAVY.front.v + 4, 10, 6, 0xFF64748B.toInt())
    c.fillBoxAllFaces(uv.PAULDRON, 0xFF475569.toInt())
    c.drawCheckerBorder(uv.PAULDRON.front, 0xFF64748B.toInt(), 0xFF1E293B.toInt())

    // 5. Mk3 Chest Rig (3 HD UMP45 Mag Pouches + Retention Tabs)
    c.fillBoxAllFaces(uv.CHEST_RIG, 0xFF2B3442.toInt())
    for (px in listOf(2, 6, 10)) {
      c.fillRect(uv.CHEST_RIG.front.u + px, uv.CHEST_RIG.front.v + 2, 3, 6, 0xFF475569.toInt())
      c.fillRect(uv.CHEST_RIG.front.u + px, uv.CHEST_RIG.front.v + 2, 3, 1, 0xFFF59E0B.toInt())
    }

    // 6. Backpacks
    c.fillBoxAllFaces(uv.PACK_COURIER, 0xFF526071.toInt())
    c.drawCheckerBorder(uv.PACK_COURIER.back, 0xFF64748B.toInt(), 0xFF334155.toInt())
    c.fillRect(uv.PACK_COURIER.back.u + 2, uv.PACK_COURIER.back.v + 4, 8, 2, 0xFFCBD5E1.toInt())

    c.fillBoxAllFaces(uv.PACK_RAID, 0xFF0F766E.toInt())
    c.drawCheckerBorder(uv.PACK_RAID.back, 0xFF14B8A6.toInt(), 0xFF115E59.toInt())
    c.fillRect(uv.PACK_RAID.back.u + 2, uv.PACK_RAID.back.v + 2, 10, 4, 0xFF134E4A.toInt())
    c.fillRect(uv.PACK_RAID.back.u + 4, uv.PACK_RAID.back.v + 10, 6, 4, 0xFFFBBF24.toInt())

    // 7. HD UMP45 Receiver, Folding Stock, Pistol Grip & .45 ACP Stick Mags
    c.fillBoxAllFaces(uv.UMP_RECEIVER, 0xFF252A34.toInt())
    c.fillRect(uv.UMP_RECEIVER.top.u, uv.UMP_RECEIVER.top.v, 20, 4, 0xFF334155.toInt())
    c.drawVerticalLines(uv.UMP_RECEIVER.top, stride = 2, color = 0xFF475569.toInt()) // Picatinny rail teeth!
    c.fillRect(uv.UMP_RECEIVER.right.u + 4, uv.UMP_RECEIVER.right.v + 2, 6, 2, 0xFF94A3B8.toInt()) // Ejection port
    c.fillRect(uv.UMP_RECEIVER.right.u + 13, uv.UMP_RECEIVER.right.v + 2, 4, 2, 0xFF3E4658.toInt()) // Forend vents
    c.fillRect(uv.UMP_RECEIVER.right.u + 10, uv.UMP_RECEIVER.right.v + 4, 2, 1, 0xFFF59E0B.toInt()) // 404 UMP stamp
    c.fillRect(uv.UMP_RECEIVER.left.u + 13, uv.UMP_RECEIVER.left.v + 2, 4, 2, 0xFF3E4658.toInt())

    c.fillBoxAllFaces(uv.UMP_STOCK, 0xFF1E242E.toInt())
    c.fillRect(uv.UMP_STOCK.right.u + 2, uv.UMP_STOCK.right.v + 2, 7, 2, 0x00000000) // skeletal cutout
    c.fillRect(uv.UMP_STOCK.left.u + 2, uv.UMP_STOCK.left.v + 2, 7, 2, 0x00000000)

    c.fillBoxAllFaces(uv.UMP_GRIP, 0xFF1C212A.toInt())

    c.fillBoxAllFaces(uv.UMP_MAG_STD, 0xFF334155.toInt())
    c.fillRect(uv.UMP_MAG_STD.right.u + 1, uv.UMP_MAG_STD.right.v + 3, 2, 7, 0xFFFBBF24.toInt()) // .45 ACP ammo window
    c.fillRect(uv.UMP_MAG_STD.left.u + 1, uv.UMP_MAG_STD.left.v + 3, 2, 7, 0xFFFBBF24.toInt())

    c.fillBoxAllFaces(uv.UMP_MAG_AP, 0xFF1E293B.toInt())
    c.fillRect(uv.UMP_MAG_AP.right.u, uv.UMP_MAG_AP.right.v + 2, 4, 2, 0xFF38BDF8.toInt())
    c.fillRect(uv.UMP_MAG_AP.left.u, uv.UMP_MAG_AP.left.v + 2, 4, 2, 0xFF38BDF8.toInt())

    // 8. Weapon Mods
    c.fillBoxAllFaces(uv.MOD_OPTIC_HOLO, 0xFF334155.toInt())
    c.fillRect(uv.MOD_OPTIC_HOLO.front.u + 1, uv.MOD_OPTIC_HOLO.front.v + 1, 4, 2, 0xFF38BDF8.toInt())
    c.fillBoxAllFaces(uv.MOD_OPTIC_ACOG, 0xFF1E293B.toInt())
    c.fillRect(uv.MOD_OPTIC_ACOG.front.u + 1, uv.MOD_OPTIC_ACOG.front.v + 1, 2, 2, 0xFF38BDF8.toInt())
    c.fillBoxAllFaces(uv.MOD_SUPPRESSOR, 0xFF1E293B.toInt())
    c.fillRect(uv.MOD_SUPPRESSOR.right.u + 2, uv.MOD_SUPPRESSOR.right.v + 1, 8, 1, 0xFF475569.toInt())
    c.fillBoxAllFaces(uv.MOD_COMPENSATOR, 0xFFF59E0B.toInt())
    c.fillBoxAllFaces(uv.MOD_FOREGRIP, 0xFF2DD4BF.toInt())

    gearAtlasCache = c.pixels
    return c.pixels
  }
}
