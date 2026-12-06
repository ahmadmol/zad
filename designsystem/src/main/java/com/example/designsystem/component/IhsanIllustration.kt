package com.example.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.example.designsystem.theme.IhsanTheme

enum class IhsanScene {
    WELCOME,
    PRAYER,
    QURAN,
    JOURNEY,
    AQSA,
    MADINAH_NABAWI,
    MAKKAH_KAABA
}

/**
 * Original vector artwork of the three holy sanctuaries, drawn for Ihsan.
 *
 * Every scene sits inside a pointed Islamic arch: a dawn sky (night sky in dark mode), a soft
 * distant skyline, the landmark drawn to its real proportions, and a fine gold frame. Vectors stay
 * sharp at any size and cost nothing to ship, unlike large bitmaps.
 */
@Composable
fun IhsanIllustration(scene: IhsanScene, modifier: Modifier = Modifier) {
    val accent = IhsanTheme.colors.accentContent
    val dark = IhsanTheme.isDark
    Canvas(modifier) {
        val unit = size.minDimension / 320f
        translate((size.width - 320 * unit) / 2, (size.height - 320 * unit) / 2) {
            scale(unit, unit, Offset.Zero) {
                val palette = ScenePalette(dark, accent)
                if (scene == IhsanScene.JOURNEY) {
                    drawJourney(palette)
                } else {
                    drawArchScene(palette) {
                        when (scene) {
                            IhsanScene.WELCOME, IhsanScene.PRAYER, IhsanScene.AQSA -> drawDomeOfTheRock(palette)
                            IhsanScene.MADINAH_NABAWI -> drawProphetsMosque(palette)
                            IhsanScene.MAKKAH_KAABA -> drawKaaba(palette)
                            IhsanScene.QURAN -> drawOpenMushaf(palette)
                            IhsanScene.JOURNEY -> Unit
                        }
                    }
                    if (scene == IhsanScene.PRAYER) drawClockBadge(palette)
                }
            }
        }
    }
}

private class ScenePalette(val dark: Boolean, val accent: Color) {
    val gold = Color(0xFFD4AF5A)
    val goldLight = Color(0xFFF6E2A6)
    val goldDeep = Color(0xFFA77A2C)
    val skyTop = if (dark) Color(0xFF0C1E2B) else Color(0xFFCFE4E8)
    val skyMid = if (dark) Color(0xFF17394A) else Color(0xFFF2E6CC)
    val skyLow = if (dark) Color(0xFF2B4A47) else Color(0xFFFBF3E3)
    val glow = if (dark) Color(0x55F6E2A6) else Color(0x66FFD27A)
    val distant = if (dark) Color(0x33A9C4C0) else Color(0x2E1E4D4A)
    val stone = if (dark) Color(0xFFD8D0BE) else Color(0xFFF2ECDF)
    val stoneShade = if (dark) Color(0xFFB9B09C) else Color(0xFFDCD2BD)
    val plinth = if (dark) Color(0xFF4A5A52) else Color(0xFFE3D8C2)
    val ink = Color(0xFF173E36)
}

/** Pointed (two-centred) arch used as the window every scene is seen through. */
private fun archPath(): Path = Path().apply {
    moveTo(44f, 296f)
    lineTo(44f, 150f)
    cubicTo(44f, 92f, 96f, 50f, 160f, 26f)
    cubicTo(224f, 50f, 276f, 92f, 276f, 150f)
    lineTo(276f, 296f)
    close()
}

private fun DrawScope.drawArchScene(p: ScenePalette, landmark: DrawScope.() -> Unit) {
    val arch = archPath()
    // Soft shadow under the whole composition.
    drawOval(Color.Black.copy(alpha = if (p.dark) .30f else .08f), Offset(52f, 288f), Size(216f, 16f))

    clipPath(arch) {
        drawRect(Brush.verticalGradient(listOf(p.skyTop, p.skyMid, p.skyLow), 26f, 296f), Offset(44f, 20f), Size(232f, 280f))
        // Sun at dawn, or a moon and a few stars at night.
        if (p.dark) {
            listOf(Offset(82f, 96f), Offset(118f, 70f), Offset(214f, 84f), Offset(246f, 122f), Offset(196f, 58f), Offset(96f, 136f))
                .forEachIndexed { i, s -> drawCircle(Color.White.copy(alpha = if (i % 2 == 0) .75f else .45f), if (i % 3 == 0) 1.6f else 1.1f, s) }
            drawCircle(Color(0xFFF6E2A6), 11f, Offset(222f, 96f))
            drawCircle(p.skyTop, 9.5f, Offset(227f, 92f))
        }
        drawCircle(Brush.radialGradient(listOf(p.glow, Color.Transparent), Offset(160f, 176f), 120f), 120f, Offset(160f, 176f))
        drawDistantSkyline(p)
        landmark()
        // Ground line and foreground floor.
        drawRect(Brush.verticalGradient(listOf(p.plinth, p.plinth.copy(alpha = .0f)), 262f, 300f), Offset(44f, 262f), Size(232f, 40f))
    }

    // Gold frame: a broad soft stroke under a crisp hairline, then the keystone ornament.
    drawPath(arch, p.gold.copy(alpha = .28f), style = Stroke(7f, join = StrokeJoin.Round))
    drawPath(arch, Brush.verticalGradient(listOf(p.goldLight, p.gold, p.goldDeep), 26f, 296f), style = Stroke(2.2f, join = StrokeJoin.Round))
    drawEightPointedStar(this, Offset(160f, 24f), 9f, p.gold)
    drawEightPointedStar(this, Offset(160f, 24f), 5.5f, if (p.dark) Color(0xFF1B2F2B) else Color(0xFFFFF8E7))
}

private fun DrawScope.drawDistantSkyline(p: ScenePalette) {
    val y = 238f
    val s = Path().apply {
        moveTo(44f, y)
        lineTo(58f, y); lineTo(58f, 214f); lineTo(61f, 206f); lineTo(64f, 214f); lineTo(64f, y)
        lineTo(76f, y); cubicTo(76f, 220f, 98f, 220f, 98f, y)
        lineTo(232f, y); cubicTo(232f, 222f, 250f, 222f, 250f, y)
        lineTo(256f, y); lineTo(256f, 210f); lineTo(259f, 202f); lineTo(262f, 210f); lineTo(262f, y)
        lineTo(276f, y); lineTo(276f, 262f); lineTo(44f, 262f); close()
    }
    drawPath(s, p.distant)
}

// ---------------------------------------------------------------- Dome of the Rock (Al-Quds)

private fun DrawScope.drawDomeOfTheRock(p: ScenePalette) {
    val tileDeep = Color(0xFF1C4F73)
    val tile = Color(0xFF2C6E98)
    val tileLight = Color(0xFF9CC6E2)
    // Platform.
    drawRoundRect(Brush.verticalGradient(listOf(p.stone, p.stoneShade), 250f, 266f), Offset(66f, 250f), Size(188f, 14f), CornerRadius(4f))
    // Octagon seen front-on: a central face and two receding faces.
    drawPath(Path().apply { moveTo(82f, 252f); lineTo(82f, 200f); lineTo(104f, 194f); lineTo(104f, 252f); close() }, Brush.verticalGradient(listOf(tileDeep, p.stoneShade), 194f, 252f))
    drawPath(Path().apply { moveTo(238f, 252f); lineTo(238f, 200f); lineTo(216f, 194f); lineTo(216f, 252f); close() }, Brush.verticalGradient(listOf(tileDeep, p.stoneShade), 194f, 252f))
    // Lower marble and upper tiled band of the central face.
    drawRect(p.stone, Offset(104f, 222f), Size(112f, 30f))
    drawRect(Brush.horizontalGradient(listOf(tileDeep, tile, tileDeep), 104f, 216f), Offset(104f, 194f), Size(112f, 28f))
    // Tile arcade on the upper band and tall windows below — the building's real rhythm.
    repeat(7) { i ->
        val x = 108f + i * 15.5f
        drawPath(pointedArch(x, 199f, 9f, 18f), tileLight.copy(alpha = .55f), style = Stroke(1f))
        drawPath(pointedArch(x + 1.5f, 228f, 6f, 18f), Color(0xFF34505E))
    }
    drawRect(p.goldLight.copy(alpha = .8f), Offset(82f, 192f), Size(156f, 2.5f))
    // Drum with slim windows.
    drawRect(Brush.horizontalGradient(listOf(tileDeep, tile, tileDeep), 122f, 198f), Offset(122f, 170f), Size(76f, 24f))
    repeat(6) { i -> drawPath(pointedArch(128f + i * 11.5f, 174f, 5f, 16f), tileLight.copy(alpha = .85f)) }
    // Golden dome with a soft specular highlight.
    val dome = Path().apply {
        moveTo(118f, 172f)
        cubicTo(115f, 136f, 134f, 112f, 160f, 104f)
        cubicTo(186f, 112f, 205f, 136f, 202f, 172f)
        close()
    }
    drawPath(dome, Brush.linearGradient(listOf(p.goldLight, p.gold, p.goldDeep), Offset(124f, 112f), Offset(204f, 172f)))
    drawPath(Path().apply { moveTo(128f, 166f); cubicTo(127f, 138f, 140f, 120f, 156f, 112f); cubicTo(146f, 126f, 138f, 144f, 138f, 166f); close() }, Color.White.copy(alpha = .35f))
    drawRect(p.goldDeep, Offset(116f, 170f), Size(88f, 2.5f))
    // Finial and crescent.
    drawLine(p.goldDeep, Offset(160f, 104f), Offset(160f, 86f), 2f, StrokeCap.Round)
    drawCircle(p.gold, 3f, Offset(160f, 96f))
    drawArc(p.gold, 200f, 220f, false, Offset(155f, 74f), Size(10f, 10f), style = Stroke(2f, cap = StrokeCap.Round))
    // Main door.
    drawPath(pointedArch(152f, 230f, 16f, 22f), Color(0xFF3A2A16))
    drawPath(pointedArch(152f, 230f, 16f, 22f), p.gold, style = Stroke(1.4f))
}

// ---------------------------------------------------------------- The Prophet's Mosque (Madinah)

private fun DrawScope.drawProphetsMosque(p: ScenePalette) {
    val green = Color(0xFF2F8A57)
    val greenDeep = Color(0xFF1B5E3B)
    // Minarets behind the prayer hall.
    listOf(92f, 228f).forEach { x -> drawMinaret(p, x, 252f, 116f) }
    // Prayer hall with an arcade.
    drawRect(Brush.verticalGradient(listOf(p.stone, p.stoneShade), 206f, 254f), Offset(66f, 206f), Size(188f, 48f))
    drawRect(p.stoneShade, Offset(62f, 202f), Size(196f, 5f))
    repeat(9) { i -> drawPath(pointedArch(72f + i * 20.4f, 220f, 12f, 30f), Color(0xFF6E6352).copy(alpha = .75f)) }
    // The Green Dome on its drum.
    drawRect(Brush.horizontalGradient(listOf(greenDeep, green, greenDeep), 132f, 188f), Offset(132f, 180f), Size(56f, 24f))
    repeat(4) { i -> drawPath(pointedArch(138f + i * 12f, 185f, 6f, 14f), Color(0xFFA5D6B5).copy(alpha = .7f)) }
    val dome = Path().apply {
        moveTo(128f, 182f)
        cubicTo(126f, 152f, 142f, 132f, 160f, 124f)
        cubicTo(178f, 132f, 194f, 152f, 192f, 182f)
        close()
    }
    drawPath(dome, Brush.linearGradient(listOf(Color(0xFF63C08A), green, greenDeep), Offset(132f, 130f), Offset(194f, 182f)))
    drawPath(Path().apply { moveTo(136f, 176f); cubicTo(136f, 154f, 145f, 140f, 156f, 132f); cubicTo(149f, 146f, 145f, 160f, 145f, 176f); close() }, Color.White.copy(alpha = .28f))
    drawLine(p.goldDeep, Offset(160f, 124f), Offset(160f, 108f), 2f, StrokeCap.Round)
    drawArc(p.gold, 200f, 220f, false, Offset(155f, 96f), Size(10f, 10f), style = Stroke(2f, cap = StrokeCap.Round))
    // Gate.
    drawPath(pointedArch(150f, 226f, 20f, 28f), Color(0xFF3A2A16))
    drawPath(pointedArch(150f, 226f, 20f, 28f), p.gold, style = Stroke(1.4f))
}

private fun DrawScope.drawMinaret(p: ScenePalette, x: Float, baseY: Float, topY: Float, cap: Color = Color(0xFF2F8A57)) {
    val w = 11f
    drawRect(Brush.horizontalGradient(listOf(p.stone, p.stoneShade), x - w / 2, x + w / 2), Offset(x - w / 2, topY + 14f), Size(w, baseY - topY - 14f))
    // Two balconies.
    listOf(topY + 46f, topY + 86f).forEach { y -> drawRoundRect(p.stoneShade, Offset(x - w / 2 - 3f, y), Size(w + 6f, 4f), CornerRadius(1.5f)) }
    // Pointed cap and finial.
    drawPath(Path().apply { moveTo(x - w / 2 - 1f, topY + 15f); lineTo(x, topY - 4f); lineTo(x + w / 2 + 1f, topY + 15f); close() }, cap)
    drawLine(p.gold, Offset(x, topY - 4f), Offset(x, topY - 12f), 1.6f, StrokeCap.Round)
    drawCircle(p.gold, 1.8f, Offset(x, topY - 13f))
}

// ---------------------------------------------------------------- The Kaaba (Makkah)

private fun DrawScope.drawKaaba(p: ScenePalette) {
    // Arcade of the Grand Mosque and its minarets in the background.
    listOf(70f, 104f, 216f, 250f).forEachIndexed { i, x -> drawMinaret(p, x, 236f, if (i == 0 || i == 3) 128f else 112f, cap = p.stoneShade) }
    drawRect(Brush.verticalGradient(listOf(p.stone, p.stoneShade), 214f, 240f), Offset(52f, 214f), Size(216f, 26f))
    repeat(11) { i -> drawPath(pointedArch(56f + i * 19.4f, 222f, 11f, 18f), Color(0xFF6E6352).copy(alpha = .6f)) }
    // White marble mataf.
    drawOval(Brush.verticalGradient(listOf(Color(0xFFFBF9F4), Color(0xFFE3DED2)), 236f, 280f), Offset(54f, 238f), Size(212f, 40f))
    drawOval(Color(0x14000000), Offset(78f, 244f), Size(164f, 28f), style = Stroke(1f))
    // The Kaaba in two-point perspective.
    val front = Path().apply { moveTo(122f, 176f); lineTo(178f, 170f); lineTo(178f, 252f); lineTo(122f, 246f); close() }
    val side = Path().apply { moveTo(178f, 170f); lineTo(206f, 178f); lineTo(206f, 244f); lineTo(178f, 252f); close() }
    val top = Path().apply { moveTo(122f, 176f); lineTo(178f, 170f); lineTo(206f, 178f); lineTo(150f, 184f); close() }
    drawPath(front, Brush.verticalGradient(listOf(Color(0xFF26282C), Color(0xFF111215)), 170f, 252f))
    drawPath(side, Color(0xFF0A0B0D))
    drawPath(top, Color(0xFF3A3C41))
    // Gold band (hizam) with a faint calligraphic rhythm.
    val bandFront = Path().apply { moveTo(122f, 196f); lineTo(178f, 190f); lineTo(178f, 200f); lineTo(122f, 206f); close() }
    val bandSide = Path().apply { moveTo(178f, 190f); lineTo(206f, 197f); lineTo(206f, 206f); lineTo(178f, 200f); close() }
    drawPath(bandFront, Brush.horizontalGradient(listOf(p.goldDeep, p.goldLight, p.gold), 122f, 178f))
    drawPath(bandSide, Brush.horizontalGradient(listOf(p.gold, p.goldDeep), 178f, 206f))
    repeat(8) { i ->
        val x = 126f + i * 6.5f
        val y = 199f - i * 0.7f
        drawLine(p.goldDeep.copy(alpha = .7f), Offset(x, y), Offset(x + 3.5f, y - 1.2f), 1f, StrokeCap.Round)
    }
    // Golden door (Multazam side) and the black-stone corner mark.
    drawRoundRect(Brush.verticalGradient(listOf(p.goldLight, p.goldDeep), 216f, 240f), Offset(160f, 214f), Size(12f, 24f), CornerRadius(2f))
    drawRect(Color(0xFF3A2A16), Offset(165.4f, 216f), Size(1.2f, 20f))
    drawCircle(p.gold.copy(alpha = .9f), 2.2f, Offset(124f, 232f))
    // Maqam Ibrahim.
    drawRoundRect(p.gold, Offset(94f, 246f), Size(10f, 12f), CornerRadius(5f, 5f))
}

// ---------------------------------------------------------------- Open mushaf on a rahl

private fun DrawScope.drawOpenMushaf(p: ScenePalette) {
    val wood = Color(0xFF7A4E2A)
    val woodDark = Color(0xFF55331A)
    // Rahl (folding stand).
    drawPath(Path().apply { moveTo(96f, 262f); lineTo(214f, 200f); lineTo(224f, 210f); lineTo(108f, 270f); close() }, woodDark)
    drawPath(Path().apply { moveTo(224f, 262f); lineTo(106f, 200f); lineTo(96f, 210f); lineTo(212f, 270f); close() }, wood)
    // Light rising from the pages.
    drawCircle(Brush.radialGradient(listOf(p.goldLight.copy(alpha = .7f), Color.Transparent), Offset(160f, 150f), 90f), 90f, Offset(160f, 150f))
    // Pages.
    val left = Path().apply { moveTo(84f, 168f); quadraticTo(122f, 152f, 160f, 172f); lineTo(160f, 224f); quadraticTo(122f, 206f, 84f, 220f); close() }
    val right = Path().apply { moveTo(160f, 172f); quadraticTo(198f, 152f, 236f, 168f); lineTo(236f, 220f); quadraticTo(198f, 206f, 160f, 224f); close() }
    drawPath(left, Color(0xFF1F5B47), style = Stroke(7f, join = StrokeJoin.Round))
    drawPath(right, Color(0xFF1F5B47), style = Stroke(7f, join = StrokeJoin.Round))
    drawPath(left, Brush.horizontalGradient(listOf(Color(0xFFFFFBF0), Color(0xFFEDE3CB)), 84f, 160f))
    drawPath(right, Brush.horizontalGradient(listOf(Color(0xFFEDE3CB), Color(0xFFFFFBF0)), 160f, 236f))
    repeat(5) { i ->
        val y = 182f + i * 7.5f
        drawLine(p.ink.copy(alpha = .45f), Offset(96f, y - 3f + i * .2f), Offset(152f, y + 1f), 1.4f, StrokeCap.Round)
        drawLine(p.ink.copy(alpha = .45f), Offset(168f, y + 1f), Offset(224f, y - 3f + i * .2f), 1.4f, StrokeCap.Round)
    }
    drawLine(p.gold, Offset(160f, 172f), Offset(160f, 226f), 1.5f)
    // Ribbon bookmark.
    drawPath(Path().apply { moveTo(196f, 168f); lineTo(202f, 168f); lineTo(202f, 236f); lineTo(199f, 232f); lineTo(196f, 236f); close() }, p.gold)
}

private fun DrawScope.drawClockBadge(p: ScenePalette) {
    val c = Offset(246f, 82f)
    drawCircle(Color.Black.copy(alpha = .10f), 21f, c + Offset(0f, 2f))
    drawCircle(if (p.dark) Color(0xFF1E2D2A) else Color.White, 20f, c)
    drawCircle(p.gold, 20f, c, style = Stroke(1.6f))
    val hand = if (p.dark) Color(0xFFE8F1EC) else p.ink
    drawLine(hand, c, c + Offset(0f, -11f), 2.2f, StrokeCap.Round)
    drawLine(hand, c, c + Offset(8f, 4f), 2.2f, StrokeCap.Round)
    drawCircle(p.gold, 2.2f, c)
}

// ---------------------------------------------------------------- Journey (progress cards)

private fun DrawScope.drawJourney(p: ScenePalette) {
    val card = if (p.dark) Color(0xFF26312D) else Color.White
    listOf(Offset(72f, 84f), Offset(58f, 146f), Offset(78f, 208f)).forEachIndexed { i, o ->
        drawRoundRect(Color.Black.copy(alpha = .07f), Offset(o.x + 3, o.y + 6), Size(190f, 50f), CornerRadius(16f))
        drawRoundRect(card, o, Size(190f, 50f), CornerRadius(16f))
        val done = i < 2
        drawCircle(if (done) p.accent else p.gold.copy(alpha = .3f), 14f, Offset(o.x + 160f, o.y + 25f))
        if (done) drawPath(
            Path().apply { moveTo(o.x + 153, o.y + 25); lineTo(o.x + 158, o.y + 30); lineTo(o.x + 167, o.y + 19) },
            Color.White, style = Stroke(2.5f, cap = StrokeCap.Round)
        )
        drawRoundRect(p.accent.copy(alpha = .25f), Offset(o.x + 18, o.y + 15), Size(93f, 5f), CornerRadius(3f))
        drawRoundRect(p.accent.copy(alpha = .10f), Offset(o.x + 18, o.y + 30), Size(65f, 4f), CornerRadius(3f))
    }
    drawEightPointedStar(this, Offset(76f, 72f), 20f, p.gold)
    drawEightPointedStar(this, Offset(76f, 72f), 12f, if (p.dark) Color(0xFF1B2F2B) else Color(0xFFFFF8E7))
}

// ---------------------------------------------------------------- Shared shapes

/** A pointed arch opening of width [w] and height [h] whose top-left corner is ([x], [y]). */
private fun pointedArch(x: Float, y: Float, w: Float, h: Float): Path = Path().apply {
    val spring = y + w * .55f
    moveTo(x, y + h)
    lineTo(x, spring)
    quadraticTo(x, y + w * .1f, x + w / 2f, y)
    quadraticTo(x + w, y + w * .1f, x + w, spring)
    lineTo(x + w, y + h)
    close()
}

/**
 * An 8-pointed Islamic star (two squares rotated 45° apart).
 */
private fun drawEightPointedStar(
    drawScope: DrawScope,
    center: Offset,
    radius: Float,
    color: Color
) {
    val halfSide = radius * 0.7071f
    val rect = Rect(center.x - halfSide, center.y - halfSide, center.x + halfSide, center.y + halfSide)
    drawScope.drawPath(Path().apply { addRect(rect) }, color)
    drawScope.rotate(45f, center) {
        drawScope.drawPath(Path().apply { addRect(rect) }, color)
    }
}
