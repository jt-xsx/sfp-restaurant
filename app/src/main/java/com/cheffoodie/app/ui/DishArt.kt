package com.cheffoodie.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 内置菜品插画：代码绘制的俯视餐盘构图，35 种菜式 + 1 个空盘占位。
 * 后 20 种是四川家常菜（红油 / 干煸 / 泡椒 / 蒸碗几个路子），
 * 不引用任何外部图片，离线可用，风格统一。
 */
object DishArtName {
    val names = listOf(
        "番茄意面", "蛋炒饭", "红烧肉", "清蒸鱼", "豚骨拉面",
        "牛油果沙拉", "香煎锅贴", "冰镇奶茶", "家常小炒",
        "土豆丝", "黄焖土豆", "红烧牛腩", "土豆牛腩", "泡面", "炒青菜",
        "麻婆豆腐", "回锅肉", "宫保鸡丁", "水煮肉片", "鱼香肉丝",
        "夫妻肺片", "口水鸡", "酸菜鱼", "毛血旺", "干煸四季豆",
        "蒜泥白肉", "粉蒸肉", "辣子鸡", "藤椒鸡", "豆花",
        "担担面", "红油抄手", "泡椒凤爪", "咸烧白", "四川泡菜"
    )
}

@Composable
fun DishArt(art: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 100f
        val ox = (size.width - 100f * u) / 2f
        val oy = (size.height - 100f * u) / 2f
        translate(ox, oy) {
            fun p(x: Float, y: Float) = Offset(x * u, y * u)

            // —— 盘子 ——
            drawCircle(Color(0x0D2B1D16), radius = 44f * u, center = p(51f, 53f))
            drawCircle(Color(0xFFFFFDF9), radius = 42f * u, center = p(50f, 50f))
            drawCircle(Color(0xFFEBD8C6), radius = 42f * u, center = p(50f, 50f), style = Stroke(1.2f * u))
            drawCircle(Color(0xFFFBF1E7), radius = 36.5f * u, center = p(50f, 50f), style = Stroke(0.9f * u))

            if (art < 0) {
                // 空盘：中间放一个淡色相机提示
                drawCircle(Color(0xFFF8EEE2), radius = 14f * u, center = Offset(50f * u, 50f * u))
                drawRoundRect(
                    Color(0xFFD3B79C),
                    topLeft = Offset(41f * u, 45f * u),
                    size = Size(18f * u, 13f * u),
                    cornerRadius = CornerRadius(3.2f * u)
                )
                drawCircle(Color(0xFFF8EEE2), radius = 3.6f * u, center = Offset(50f * u, 51.5f * u))
                drawRoundRect(
                    Color(0xFFD3B79C),
                    topLeft = Offset(46f * u, 42f * u),
                    size = Size(8f * u, 3.4f * u),
                    cornerRadius = CornerRadius(1.6f * u)
                )
                return@translate
            }
            when (art % 35) {
                0 -> pasta(u)
                1 -> friedRice(u)
                2 -> pork(u)
                3 -> fish(u)
                4 -> ramen(u)
                5 -> salad(u)
                6 -> dumplings(u)
                7 -> milkTea(u)
                8 -> stirFry(u)
                9 -> potatoShreds(u)
                10 -> braisedPotato(u)
                11 -> beefBrisket(u)
                12 -> potatoBeef(u)
                13 -> instantNoodle(u)
                14 -> greens(u)
                // —— 四川家常 ——
                15 -> mapoTofu(u)
                16 -> twiceCookedPork(u)
                17 -> kungPaoChicken(u)
                18 -> boiledPorkSlices(u)
                19 -> yuXiangPork(u)
                20 -> fuqiFeipian(u)
                21 -> kouShuiChicken(u)
                22 -> sourFish(u)
                23 -> maoXueWang(u)
                24 -> dryFriedBeans(u)
                25 -> garlicPork(u)
                26 -> steamedPorkRice(u)
                27 -> spicyChicken(u)
                28 -> pepperChicken(u)
                29 -> douhua(u)
                30 -> danDanNoodle(u)
                31 -> redOilWonton(u)
                32 -> pickledChickenFeet(u)
                33 -> saltedSteamedPork(u)
                else -> sichuanPickle(u)
            }
        }
    }
}

private fun DrawScope.pasta(u: Float) {
    // 面条：几束弧形
    repeat(7) { i ->
        val y = 40f + i * 3.4f
        val path = Path().apply {
            moveTo(24f * u, y * u)
            cubicTo(34f * u, (y - 6f) * u, 66f * u, (y + 7f) * u, 76f * u, (y - 1f) * u)
        }
        drawPath(path, Color(0xFFF5CB74), style = Stroke(3.2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    repeat(4) { i ->
        val y = 45f + i * 5f
        val path = Path().apply {
            moveTo(28f * u, y * u)
            cubicTo(40f * u, (y - 5f) * u, 62f * u, (y + 5f) * u, 74f * u, y * u)
        }
        drawPath(path, Color(0xFFEFBE62), style = Stroke(1.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    // 番茄酱
    drawCircle(Color(0xFFD94A2A), radius = 9f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFE96742), radius = 5.5f * u, center = Offset(47f * u, 47.5f * u))
    // 罗勒叶
    rotate(-25f, Offset(60f * u, 42f * u)) {
        drawOval(Color(0xFF4E8B4A), Offset(56f * u, 39f * u), Size(9f * u, 5f * u))
    }
    rotate(20f, Offset(40f * u, 60f * u)) {
        drawOval(Color(0xFF5C9B55), Offset(36f * u, 57f * u), Size(8f * u, 4.5f * u))
    }
}

private fun DrawScope.friedRice(u: Float) {
    drawCircle(Color(0xFFF7E7BE), radius = 26f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFF2D694), radius = 21f * u, center = Offset(48f * u, 48f * u))
    val grains = listOf(
        Triple(38f, 42f, 3.4f), Triple(46f, 38f, 3.0f), Triple(56f, 41f, 3.6f), Triple(62f, 48f, 3.0f),
        Triple(58f, 58f, 3.4f), Triple(48f, 60f, 3.2f), Triple(39f, 54f, 3.0f), Triple(52f, 49f, 3.8f),
        Triple(44f, 52f, 2.6f), Triple(54f, 34f, 2.4f)
    )
    grains.forEachIndexed { i, (x, y, r) ->
        drawOval(
            if (i % 3 == 0) Color(0xFFF6D77F) else Color(0xFFFFF3CE),
            Offset((x - r / 2) * u, (y - r / 4) * u),
            Size(r * u, r * 0.72f * u)
        )
    }
    // 青豆
    listOf(42f to 46f, 55f to 52f, 47f to 57f, 60f to 43f).forEach { (x, y) ->
        drawCircle(Color(0xFF6FA85A), radius = 2.4f * u, center = Offset(x * u, y * u))
    }
    // 蛋块
    drawRoundRect(
        Color(0xFFF7C64B),
        topLeft = Offset(40f * u, 62f * u),
        size = Size(10f * u, 7f * u),
        cornerRadius = CornerRadius(3f * u)
    )
    // 葱花
    listOf(45f to 40f, 58f to 56f).forEach { (x, y) ->
        drawCircle(Color(0xFF8CBF6E), radius = 1.6f * u, center = Offset(x * u, y * u))
    }
}

private fun DrawScope.pork(u: Float) {
    // 青菜垫底
    rotate(-18f, Offset(38f * u, 62f * u)) {
        drawOval(Color(0xFF6E9E5C), Offset(31f * u, 58f * u), Size(16f * u, 8f * u))
    }
    rotate(14f, Offset(64f * u, 40f * u)) {
        drawOval(Color(0xFF7FAF68), Offset(57f * u, 36f * u), Size(15f * u, 8f * u))
    }
    // 肉块
    val blocks = listOf(
        Triple(36f, 42f, 13f), Triple(54f, 39f, 12f), Triple(45f, 54f, 13f),
        Triple(61f, 55f, 11f), Triple(33f, 56f, 10f)
    )
    blocks.forEachIndexed { i, (x, y, w) ->
        val base = if (i % 2 == 0) Color(0xFF9A4224) else Color(0xFFB04E2A)
        drawRoundRect(
            base,
            topLeft = Offset((x - w / 2) * u, (y - w / 2) * u),
            size = Size(w * u, w * 0.86f * u),
            cornerRadius = CornerRadius(3.4f * u)
        )
        // 肥肉层
        drawRoundRect(
            Color(0xFFEBC49B),
            topLeft = Offset((x - w / 2 + 1f) * u, (y - w / 2 + w * 0.42f) * u),
            size = Size((w - 2f) * u, w * 0.24f * u),
            cornerRadius = CornerRadius(2f * u)
        )
        // 油亮高光
        drawRoundRect(
            Color(0x59FFFFFF),
            topLeft = Offset((x - w / 2 + 1.4f) * u, (y - w / 2 + 1.2f) * u),
            size = Size(w * 0.42f * u, w * 0.14f * u),
            cornerRadius = CornerRadius(1.4f * u)
        )
    }
    // 白芝麻
    listOf(48f to 46f, 58f to 62f, 40f to 36f).forEach { (x, y) ->
        drawCircle(Color(0xFFFFF6E4), radius = 1.3f * u, center = Offset(x * u, y * u))
    }
}

private fun DrawScope.fish(u: Float) {
    // 鱼身
    val body = Path().apply {
        moveTo(24f * u, 50f * u)
        cubicTo(34f * u, 32f * u, 62f * u, 30f * u, 74f * u, 46f * u)
        cubicTo(78f * u, 52f * u, 72f * u, 62f * u, 60f * u, 64f * u)
        cubicTo(44f * u, 66f * u, 30f * u, 62f * u, 24f * u, 50f * u)
        close()
    }
    drawPath(body, Color(0xFFE9D3B6))
    drawPath(body, Color(0xFFC4AB8C), style = Stroke(1.2f * u))
    // 尾巴
    val tail = Path().apply {
        moveTo(24f * u, 50f * u)
        lineTo(15f * u, 41f * u); lineTo(18f * u, 50f * u); lineTo(15f * u, 59f * u)
        close()
    }
    drawPath(tail, Color(0xFFE4D2B8))
    // 鱼鳞纹
    repeat(3) { i ->
        val x = 40f + i * 11f
        drawArc(
            Color(0x33805F3E), startAngle = 300f, sweepAngle = 120f, useCenter = false,
            topLeft = Offset(x * u, 43f * u), size = Size(9f * u, 14f * u),
            style = Stroke(0.9f * u)
        )
    }
    // 眼睛
    drawCircle(Color(0xFF4C3A2A), radius = 1.5f * u, center = Offset(66f * u, 48f * u))
    // 姜丝
    repeat(4) { i ->
        val y = 40f + i * 5f
        drawLine(
            Color(0xFFF2D06B), Offset((44f + i) * u, y * u), Offset((58f + i) * u, (y + 3f) * u),
            1.1f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
    // 葱丝
    repeat(3) { i ->
        val y = 56f + i * 3f
        drawLine(Color(0xFF6E9E5C), Offset(36f * u, y * u), Offset(52f * u, (y - 2f) * u), 1.2f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

private fun DrawScope.ramen(u: Float) {
    // 碗
    drawCircle(Color(0xFFF7F3EC), radius = 31f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFC94F2E), radius = 31f * u, center = Offset(50f * u, 50f * u), style = Stroke(2f * u))
    // 汤
    drawCircle(Color(0xFFC8874B), radius = 26f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFD79A5D), radius = 21f * u, center = Offset(48f * u, 47f * u))
    // 面
    repeat(5) { i ->
        val y = 40f + i * 4f
        val path = Path().apply {
            moveTo(32f * u, y * u)
            cubicTo(42f * u, (y - 4f) * u, 60f * u, (y + 4f) * u, 68f * u, (y - 1f) * u)
        }
        drawPath(path, Color(0xFFF8E3B0), style = Stroke(2.2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    // 溏心蛋
    drawCircle(Color(0xFFFFFFFF), radius = 7.2f * u, center = Offset(60f * u, 44f * u))
    drawCircle(Color(0xFFF2A93B), radius = 4.2f * u, center = Offset(60f * u, 44f * u))
    // 海苔
    drawRoundRect(
        Color(0xFF2F4F3E),
        topLeft = Offset(36f * u, 40f * u),
        size = Size(4.5f * u, 12f * u),
        cornerRadius = CornerRadius(1f * u)
    )
    // 叉烧
    drawRoundRect(
        Color(0xFFC96A50),
        topLeft = Offset(42f * u, 56f * u),
        size = Size(11f * u, 7f * u),
        cornerRadius = CornerRadius(2.6f * u)
    )
    // 葱花
    listOf(52f to 58f, 46f to 50f, 64f to 56f).forEach { (x, y) ->
        drawCircle(Color(0xFF7BAE5E), radius = 1.5f * u, center = Offset(x * u, y * u))
    }
}

private fun DrawScope.salad(u: Float) {
    // 叶子铺底
    val leaves = listOf(
        Triple(36f, 42f, -30f), Triple(60f, 40f, 25f), Triple(44f, 58f, 12f),
        Triple(64f, 56f, -18f), Triple(50f, 46f, 68f)
    )
    leaves.forEachIndexed { i, (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawOval(
                if (i % 2 == 0) Color(0xFF6FA85A) else Color(0xFF4F8C4A),
                Offset((x - 9f) * u, (y - 4.5f) * u),
                Size(18f * u, 9f * u)
            )
        }
    }
    // 樱桃番茄
    listOf(40f to 55f, 58f to 48f, 52f to 60f).forEach { (x, y) ->
        drawCircle(Color(0xFFD9452A), radius = 3.6f * u, center = Offset(x * u, y * u))
        drawCircle(Color(0x66FFFFFF), radius = 1.2f * u, center = Offset((x - 1f) * u, (y - 1.2f) * u))
    }
    // 紫甘蓝丝
    repeat(3) { i ->
        drawLine(
            Color(0xFF8E5C9E), Offset((42f + i * 3f) * u, 50f * u), Offset((50f + i * 3f) * u, 47f * u),
            1.3f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
}

private fun DrawScope.dumplings(u: Float) {
    repeat(3) { i ->
        val cx = 36f + i * 14f
        val cy = 50f + if (i == 1) -6f else 3f
        val deg = -10f + i * 9f
        rotate(deg, Offset(cx * u, cy * u)) {
            val body = Path().apply {
                moveTo((cx - 12f) * u, (cy + 3f) * u)
                cubicTo((cx - 11f) * u, (cy - 13f) * u, (cx + 11f) * u, (cy - 13f) * u, (cx + 12f) * u, (cy + 3f) * u)
                cubicTo((cx + 6f) * u, (cy + 9f) * u, (cx - 6f) * u, (cy + 9f) * u, (cx - 12f) * u, (cy + 3f) * u)
                close()
            }
            drawPath(body, Color(0xFFEFC276))
            drawPath(body, Color(0xFFB07C2A), style = Stroke(1f * u))
            // 焦脆的底边
            val base = Path().apply {
                moveTo((cx - 11f) * u, (cy + 4f) * u)
                cubicTo((cx - 5f) * u, (cy + 10f) * u, (cx + 5f) * u, (cy + 10f) * u, (cx + 11f) * u, (cy + 4f) * u)
            }
            drawPath(base, Color(0xFF9A5F16), style = Stroke(2.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            // 褶子
            repeat(3) { k ->
                val x = cx - 5f + k * 5f
                drawLine(
                    Color(0x66A9701F), Offset(x * u, (cy - 8f) * u), Offset(x * u, (cy + 1f) * u), 0.9f * u,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
    }
    // 醋碟
    drawCircle(Color(0xFF6B4A32), radius = 3.2f * u, center = Offset(70f * u, 66f * u))
}

private fun DrawScope.milkTea(u: Float) {
    // 杯子
    val cup = Path().apply {
        moveTo(36f * u, 26f * u); lineTo(64f * u, 26f * u)
        lineTo(60f * u, 74f * u); lineTo(40f * u, 74f * u); close()
    }
    drawPath(cup, Color(0xFFC99A6B))
    val tea = Path().apply {
        moveTo(37.6f * u, 34f * u); lineTo(62.4f * u, 34f * u)
        lineTo(59.2f * u, 72f * u); lineTo(40.8f * u, 72f * u); close()
    }
    drawPath(tea, Color(0xFFB5773D))
    drawPath(cup, Color(0xFF8F6A45), style = Stroke(1.4f * u))
    // 杯盖
    drawRoundRect(
        Color(0xFFFFFDF8), topLeft = Offset(33f * u, 20f * u), size = Size(34f * u, 6f * u),
        cornerRadius = CornerRadius(3f * u)
    )
    // 吸管
    drawLine(Color(0xFFD9452A), Offset(58f * u, 10f * u), Offset(52f * u, 30f * u), 3.4f * u,
        cap = androidx.compose.ui.graphics.StrokeCap.Round)
    // 杯壁高光
    drawLine(Color(0x66FFFFFF), Offset(40f * u, 34f * u), Offset(42f * u, 68f * u), 2.4f * u,
        cap = androidx.compose.ui.graphics.StrokeCap.Round)
    // 珍珠
    val pearls = listOf(45f to 66f, 50f to 68f, 55f to 66f, 47f to 62f, 53f to 61f, 50f to 64f)
    pearls.forEach { (x, y) ->
        drawCircle(Color(0xFF3A2418), radius = 2.6f * u, center = Offset(x * u, y * u))
    }
}

private fun DrawScope.stirFry(u: Float) {
    // 炒菜：肉片 + 青椒 + 洋葱
    drawCircle(Color(0xFFE8D7C0), radius = 27f * u, center = Offset(50f * u, 50f * u))
    listOf(44f to 44f, 56f to 48f, 47f to 57f, 58f to 58f).forEachIndexed { i, (x, y) ->
        drawRoundRect(
            if (i % 2 == 0) Color(0xFF9E4522) else Color(0xFFB85A2E),
            topLeft = Offset((x - 6f) * u, (y - 4f) * u), size = Size(12f * u, 8f * u),
            cornerRadius = CornerRadius(3f * u)
        )
    }
    rotate(-20f, Offset(40f * u, 56f * u)) {
        drawRoundRect(Color(0xFF4E8C42), topLeft = Offset(34f * u, 54f * u), size = Size(13f * u, 4.5f * u),
            cornerRadius = CornerRadius(2f * u))
    }
    rotate(30f, Offset(60f * u, 42f * u)) {
        drawRoundRect(Color(0xFF5E9C4C), topLeft = Offset(54f * u, 40f * u), size = Size(12f * u, 4.5f * u),
            cornerRadius = CornerRadius(2f * u))
    }
    // 辣椒
    rotate(45f, Offset(52f * u, 52f * u)) {
        drawOval(Color(0xFFD9452A), Offset(48f * u, 51f * u), Size(9f * u, 4f * u))
    }
}

/** 9 · 炒土豆丝：一堆细长金黄丝，配辣椒丝与葱花 */
private fun DrawScope.potatoShreds(u: Float) {
    drawCircle(Color(0xFFF4E5CD), radius = 24f * u, center = Offset(50f * u, 50f * u))
    repeat(18) { i ->
        val y = 34f + i * 1.9f
        val x0 = 27f + (i % 3) * 2.4f
        val x1 = 73f - (i % 4) * 2.2f
        val bend = if (i % 2 == 0) -3.6f else 3.6f
        val path = Path().apply {
            moveTo(x0 * u, y * u)
            cubicTo(38f * u, (y + bend) * u, 60f * u, (y - bend) * u, x1 * u, (y + 1f) * u)
        }
        drawPath(
            path,
            when (i % 3) {
                0 -> Color(0xFFE8B94F)
                1 -> Color(0xFFF6D98D)
                else -> Color(0xFFF3CD70)
            },
            style = Stroke(0.95f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )
    }
    // 干辣椒丝
    listOf(Triple(42f, 39f, -18f), Triple(57f, 58f, 14f), Triple(64f, 43f, -8f)).forEach { (x, y, d) ->
        rotate(d, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFD9452A),
                topLeft = Offset((x - 5f) * u, (y - 1.1f) * u),
                size = Size(10f * u, 2.2f * u),
                cornerRadius = CornerRadius(1.1f * u)
            )
        }
    }
    // 葱花
    listOf(46f to 57f, 60f to 47f, 52f to 64f).forEach { (x, y) ->
        drawCircle(Color(0xFF6E9E4C), radius = 1.5f * u, center = Offset(x * u, y * u))
    }
}

/** 10 · 黄焖土豆：大块土豆裹着浓酱，边角焦黄 */
private fun DrawScope.braisedPotato(u: Float) {
    drawCircle(Color(0xFFDFB57F), radius = 25f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFC9954F), radius = 19f * u, center = Offset(48f * u, 48f * u), style = Stroke(1.2f * u))
    val blocks = listOf(
        Triple(38f, 41f, 16f), Triple(59f, 42f, 14f),
        Triple(45f, 58f, 16f), Triple(63f, 59f, 12f)
    )
    blocks.forEachIndexed { i, (x, y, w) ->
        val h = w * 0.88f
        drawRoundRect(
            if (i % 2 == 0) Color(0xFFDFA044) else Color(0xFFD18F31),
            topLeft = Offset((x - w / 2) * u, (y - h / 2) * u),
            size = Size(w * u, h * u),
            cornerRadius = CornerRadius(4.2f * u)
        )
        drawRoundRect(
            Color(0xFF9E6520),
            topLeft = Offset((x - w / 2) * u, (y - h / 2) * u),
            size = Size(w * u, h * u),
            cornerRadius = CornerRadius(4.2f * u),
            style = Stroke(1f * u)
        )
        // 油亮高光
        drawRoundRect(
            Color(0x73FFF4D8),
            topLeft = Offset((x - w / 2 + 2.4f) * u, (y - h / 2 + 2.2f) * u),
            size = Size(w * 0.42f * u, h * 0.17f * u),
            cornerRadius = CornerRadius(1.4f * u)
        )
    }
    // 葱花
    listOf(51f to 49f, 38f to 60f, 68f to 50f).forEach { (x, y) ->
        drawCircle(Color(0xFF5E9440), radius = 1.7f * u, center = Offset(x * u, y * u))
    }
}

/** 11 · 红烧牛腩：深枣红肉块，带筋膜白纹与一颗八角 */
private fun DrawScope.beefBrisket(u: Float) {
    drawCircle(Color(0xFFB98055), radius = 25f * u, center = Offset(50f * u, 50f * u))
    val blocks = listOf(
        Triple(38f, 42f, 16f), Triple(59f, 40f, 14f),
        Triple(46f, 57f, 17f), Triple(65f, 58f, 12f)
    )
    blocks.forEachIndexed { i, (x, y, w) ->
        val h = w * 0.85f
        drawRoundRect(
            if (i % 2 == 0) Color(0xFF7C3420) else Color(0xFF8E4028),
            topLeft = Offset((x - w / 2) * u, (y - h / 2) * u),
            size = Size(w * u, h * u),
            cornerRadius = CornerRadius(3.6f * u)
        )
        // 筋膜
        drawLine(
            Color(0xFFD9B394),
            Offset((x - w * 0.32f) * u, (y - h * 0.1f) * u),
            Offset((x + w * 0.3f) * u, (y + h * 0.18f) * u),
            1.5f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawRoundRect(
            Color(0x4DFFD9B8),
            topLeft = Offset((x - w / 2 + 2.2f) * u, (y - h / 2 + 2f) * u),
            size = Size(w * 0.38f * u, h * 0.15f * u),
            cornerRadius = CornerRadius(1.2f * u)
        )
    }
    // 八角
    rotate(12f, Offset(53f * u, 33f * u)) {
        drawCircle(Color(0xFF43230F), radius = 3.4f * u, center = Offset(53f * u, 33f * u))
        repeat(8) { k ->
            val a = Math.toRadians((k * 45).toDouble())
            val cx = 53f + (kotlin.math.cos(a) * 3.2f).toFloat()
            val cy = 33f + (kotlin.math.sin(a) * 3.2f).toFloat()
            drawCircle(Color(0xFF5C321A), radius = 1.1f * u, center = Offset(cx * u, cy * u))
        }
    }
    // 姜片
    rotate(-25f, Offset(36f * u, 60f * u)) {
        drawOval(Color(0xFFE7C66B), Offset(32f * u, 57f * u), Size(9f * u, 4.6f * u))
    }
}

/** 12 · 土豆牛腩：深色牛肉与金黄土豆交错 */
private fun DrawScope.potatoBeef(u: Float) {
    drawCircle(Color(0xFFC08E5E), radius = 25f * u, center = Offset(50f * u, 50f * u))
    // 四块牛肉
    listOf(Triple(37f, 41f, 15f), Triple(60f, 44f, 14f)).forEachIndexed { i, (x, y, w) ->
        val h = w * 0.86f
        drawRoundRect(
            if (i == 0) Color(0xFF7C3420) else Color(0xFF8E4028),
            topLeft = Offset((x - w / 2) * u, (y - h / 2) * u),
            size = Size(w * u, h * u),
            cornerRadius = CornerRadius(3.4f * u)
        )
        drawLine(
            Color(0xFFD9B394),
            Offset((x - w * 0.3f) * u, (y - h * 0.05f) * u),
            Offset((x + w * 0.3f) * u, (y + h * 0.2f) * u),
            1.4f * u,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
    // 三块土豆
    listOf(Triple(48f, 57f, 16f), Triple(65f, 60f, 12f), Triple(40f, 60f, 11f)).forEachIndexed { i, (x, y, w) ->
        val h = w * 0.86f
        drawRoundRect(
            if (i % 2 == 0) Color(0xFFE3AC55) else Color(0xFFD79B3E),
            topLeft = Offset((x - w / 2) * u, (y - h / 2) * u),
            size = Size(w * u, h * u),
            cornerRadius = CornerRadius(4f * u)
        )
        drawRoundRect(
            Color(0x73FFF4D8),
            topLeft = Offset((x - w / 2 + 2f) * u, (y - h / 2 + 2f) * u),
            size = Size(w * 0.4f * u, h * 0.16f * u),
            cornerRadius = CornerRadius(1.2f * u)
        )
    }
    listOf(52f to 38f, 36f to 50f).forEach { (x, y) ->
        drawCircle(Color(0xFF5E9440), radius = 1.5f * u, center = Offset(x * u, y * u))
    }
}

/** 13 · 泡面：一碗汤面，波浪面饼配蛋与火腿 */
private fun DrawScope.instantNoodle(u: Float) {
    drawCircle(Color(0xFFF8F4EC), radius = 31f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFD9822B), radius = 31f * u, center = Offset(50f * u, 50f * u), style = Stroke(2f * u))
    drawCircle(Color(0xFFCE9A56), radius = 26f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFDCAB69), radius = 21f * u, center = Offset(48f * u, 47f * u))

    // 波浪面饼
    repeat(4) { i ->
        val y = 40f + i * 6f
        val path = Path().apply {
            moveTo(31f * u, y * u)
            var x = 31f
            while (x < 66f) {
                val nx = minOf(x + 5.6f, 66f)
                cubicTo((x + 1.4f) * u, (y - 2.4f) * u, (nx - 1.4f) * u, (y + 2.4f) * u, nx * u, y * u)
                x = nx
            }
        }
        drawPath(path, Color(0xFFF6D78F), style = Stroke(2.1f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        val path2 = Path().apply {
            moveTo(31f * u, (y + 2.4f) * u)
            var x = 31f
            while (x < 66f) {
                val nx = minOf(x + 5.6f, 66f)
                cubicTo((x + 1.4f) * u, (y + 2.4f - 2f) * u, (nx - 1.4f) * u, (y + 2.4f + 2f) * u, nx * u, (y + 2.4f) * u)
                x = nx
            }
        }
        drawPath(path2, Color(0xFFE9C471), style = Stroke(1.2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }

    // 半个溏心蛋
    drawCircle(Color(0xFFFFFFFF), radius = 7.4f * u, center = Offset(61f * u, 47f * u))
    drawCircle(Color(0xFFF0A93A), radius = 4.3f * u, center = Offset(61f * u, 47f * u))
    // 火腿片
    drawRoundRect(
        Color(0xFFCF6A57),
        topLeft = Offset(38f * u, 58f * u),
        size = Size(12f * u, 7f * u),
        cornerRadius = CornerRadius(2.6f * u)
    )
    drawRoundRect(
        Color(0xFFE08775),
        topLeft = Offset(39.5f * u, 59.5f * u),
        size = Size(9f * u, 2.2f * u),
        cornerRadius = CornerRadius(1.1f * u)
    )
    // 葱花
    listOf(46f to 52f, 55f to 60f, 68f to 55f).forEach { (x, y) ->
        drawCircle(Color(0xFF5E9440), radius = 1.6f * u, center = Offset(x * u, y * u))
    }
}

/** 14 · 炒青菜：几片翠绿叶，白梗，蒜末 */
private fun DrawScope.greens(u: Float) {
    drawCircle(Color(0xFFEDE7D2), radius = 24f * u, center = Offset(50f * u, 50f * u))
    repeat(5) { i ->
        val deg = -46f + i * 23f
        rotate(deg, Offset(50f * u, 58f * u)) {
            val leaf = Path().apply {
                moveTo(50f * u, 64f * u)
                cubicTo(38f * u, 54f * u, 39f * u, 32f * u, 50f * u, 27f * u)
                cubicTo(61f * u, 32f * u, 62f * u, 54f * u, 50f * u, 64f * u)
                close()
            }
            drawPath(leaf, if (i % 2 == 0) Color(0xFF4A8640) else Color(0xFF5C9E4A))
            drawPath(leaf, Color(0xFF356B2E), style = Stroke(0.9f * u))
            // 叶脉与菜梗
            drawLine(Color(0xFFE4EEDA), Offset(50f * u, 63f * u), Offset(50f * u, 36f * u), 1.8f * u,
                cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
    // 蒜末
    listOf(38f to 50f, 60f to 46f, 52f to 61f, 44f to 42f).forEach { (x, y) ->
        drawRoundRect(
            Color(0xFFF7EFD9),
            topLeft = Offset((x - 1.8f) * u, (y - 1.3f) * u),
            size = Size(3.6f * u, 2.6f * u),
            cornerRadius = CornerRadius(1f * u)
        )
    }
}

// ================== 四川家常菜 ==================
// 共同语言：红油（暗红底 + 亮红心）、干辣椒（深红短段）、青花椒（墨绿小点）、
// 葱花（黄绿点）。菜与菜之间靠「主料的形状」区分：块、片、丝、条、卷、汤。

/** 红油底：川菜里最常出现的盘子底板 */
private fun DrawScope.redOil(u: Float, dark: Long = 0xFFB0331C, light: Long = 0xFFCE4A26) {
    drawCircle(Color(dark), radius = 26.5f * u, center = Offset(50f * u, 51f * u))
    drawCircle(Color(light), radius = 20.5f * u, center = Offset(49f * u, 49f * u))
}

/** 撒一把小料：芝麻、花椒、葱末都走这里 */
private fun DrawScope.scatterDots(pts: List<Pair<Float, Float>>, color: Color, r: Float, u: Float) {
    pts.forEach { (x, y) -> drawCircle(color, radius = r * u, center = Offset(x * u, y * u)) }
}

/** 麻婆豆腐：白豆腐块泡在红油里，肉末花椒撒表面 */
private fun DrawScope.mapoTofu(u: Float) {
    redOil(u)
    val cells = listOf(
        Triple(35f, 37f, 11f), Triple(51f, 34f, 9f), Triple(66f, 41f, 10f),
        Triple(31f, 52f, 10f), Triple(48f, 49f, 12f), Triple(64f, 54f, 9f),
        Triple(38f, 66f, 9f), Triple(54f, 68f, 11f), Triple(67f, 64f, 8f)
    )
    cells.forEachIndexed { i, (x, y, s) ->
        // 每块歪一点点：正方正角排下来像九宫格，不像锅里铲出来的
        rotate(if (i % 2 == 0) 7f else -6f, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0x33000000),
                topLeft = Offset((x - s / 2 + 0.9f) * u, (y - s / 2 + 1.3f) * u),
                size = Size(s * u, s * 0.9f * u), cornerRadius = CornerRadius(2f * u)
            )
            drawRoundRect(
                Color(0xFFFFF7EB),
                topLeft = Offset((x - s / 2) * u, (y - s / 2) * u),
                size = Size(s * u, s * 0.9f * u), cornerRadius = CornerRadius(2f * u)
            )
            drawRoundRect(
                Color(0xFFFFFDF9),
                topLeft = Offset((x - s / 2 + 1f) * u, (y - s / 2 + 0.8f) * u),
                size = Size(s * 0.58f * u, s * 0.3f * u), cornerRadius = CornerRadius(1.2f * u)
            )
        }
    }
    // 牛肉末
    scatterDots(
        listOf(42f to 46f, 57f to 45f, 46f to 59f, 61f to 60f, 35f to 58f, 55f to 70f),
        Color(0xFF6B3A22), 1.3f, u
    )
    // 花椒 + 葱花
    scatterDots(listOf(52f to 43f, 39f to 49f, 66f to 47f), Color(0xFF7FA05A), 1.1f, u)
    scatterDots(listOf(44f to 40f, 58f to 55f, 50f to 63f), Color(0xFF76A85C), 1.2f, u)
}

/** 回锅肉：卷起来的灯盏窝肉片 + 青蒜段 */
private fun DrawScope.twiceCookedPork(u: Float) {
    redOil(u, 0xFFA83A20, 0xFFC95830)
    val slices = listOf(
        Triple(40f, 40f, -18f), Triple(58f, 42f, 22f), Triple(45f, 56f, 8f),
        Triple(62f, 60f, -12f), Triple(33f, 54f, 30f)
    )
    slices.forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF9C4526),
                topLeft = Offset((x - 8f) * u, (y - 5f) * u),
                size = Size(16f * u, 10f * u), cornerRadius = CornerRadius(4f * u)
            )
            drawRoundRect(
                Color(0xFFE7C49E),
                topLeft = Offset((x - 8f) * u, (y - 5f) * u),
                size = Size(16f * u, 3.2f * u), cornerRadius = CornerRadius(1.6f * u)
            )
            drawOval(
                Color(0x59FFFFFF),
                topLeft = Offset((x - 5f) * u, (y - 1f) * u), size = Size(7f * u, 2.4f * u)
            )
        }
    }
    // 青蒜段
    listOf(Triple(36f, 66f, -25f), Triple(54f, 34f, 15f), Triple(66f, 50f, 70f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF6E9E4E),
                topLeft = Offset((x - 7f) * u, (y - 1.8f) * u),
                size = Size(14f * u, 3.6f * u), cornerRadius = CornerRadius(1.8f * u)
            )
            drawRoundRect(
                Color(0xFF8FBF6A),
                topLeft = Offset((x - 6f) * u, (y - 1.4f) * u),
                size = Size(6f * u, 2f * u), cornerRadius = CornerRadius(1f * u)
            )
        }
    }
    scatterDots(listOf(48f to 47f, 57f to 53f, 42f to 60f), Color(0xFF8E2B12), 1.4f, u)
}

/** 宫保鸡丁：鸡丁方块 + 花生米 + 干辣椒段 */
private fun DrawScope.kungPaoChicken(u: Float) {
    drawCircle(Color(0xFFCB5A2C), radius = 25f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFDE7540), radius = 18f * u, center = Offset(49f * u, 49f * u))
    val diced = listOf(
        Triple(38f, 39f, 9f), Triple(53f, 37f, 9f), Triple(66f, 43f, 8f),
        Triple(35f, 55f, 8f), Triple(50f, 53f, 10f), Triple(64f, 58f, 8f),
        Triple(44f, 67f, 9f), Triple(60f, 68f, 8f)
    )
    diced.forEach { (x, y, s) ->
        drawRoundRect(
            Color(0xFFC08A44),
            topLeft = Offset((x - s / 2) * u, (y - s / 2) * u),
            size = Size(s * u, s * 0.92f * u), cornerRadius = CornerRadius(2.2f * u)
        )
        drawRoundRect(
            Color(0xFFDCAA63),
            topLeft = Offset((x - s / 2 + 0.8f) * u, (y - s / 2 + 0.8f) * u),
            size = Size(s * 0.55f * u, s * 0.35f * u), cornerRadius = CornerRadius(1.4f * u)
        )
    }
    // 花生米
    listOf(46f to 44f, 58f to 49f, 40f to 62f, 66f to 63f, 52f to 60f).forEach { (x, y) ->
        drawOval(
            Color(0xFFEFCB92),
            topLeft = Offset((x - 2.4f) * u, (y - 1.6f) * u), size = Size(4.8f * u, 3.2f * u)
        )
    }
    // 干辣椒段
    listOf(Triple(43f, 47f, -30f), Triple(59f, 42f, 35f), Triple(56f, 72f, 12f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF9E2314),
                topLeft = Offset((x - 4.5f) * u, (y - 1.6f) * u),
                size = Size(9f * u, 3.2f * u), cornerRadius = CornerRadius(1.6f * u)
            )
        }
    }
    scatterDots(listOf(48f to 56f, 54f to 47f), Color(0xFF6E8F4A), 1f, u)
}

/** 水煮肉片：满盘红油 + 大片肉 + 辣椒面，豆芽从边上探头 */
private fun DrawScope.boiledPorkSlices(u: Float) {
    redOil(u, 0xFF9E2812, 0xFFC14220)
    listOf(Triple(28f, 40f, 70f), Triple(30f, 58f, 100f), Triple(70f, 42f, 20f), Triple(68f, 64f, 60f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFF3E7C4),
                topLeft = Offset((x - 5f) * u, (y - 1.2f) * u),
                size = Size(10f * u, 2.4f * u), cornerRadius = CornerRadius(1.2f * u)
            )
        }
    }
    listOf(Triple(43f, 45f, -15f), Triple(58f, 50f, 12f), Triple(48f, 60f, -6f), Triple(60f, 66f, 20f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFD8A882),
                topLeft = Offset((x - 11f) * u, (y - 6f) * u),
                size = Size(22f * u, 12f * u), cornerRadius = CornerRadius(5f * u)
            )
            drawRoundRect(
                Color(0xFFEDCFAE),
                topLeft = Offset((x - 9f) * u, (y - 4.5f) * u),
                size = Size(18f * u, 4.5f * u), cornerRadius = CornerRadius(2.2f * u)
            )
        }
    }
    scatterDots(listOf(45f to 39f, 55f to 43f, 38f to 52f, 63f to 57f, 50f to 71f), Color(0xFFB32311), 1.4f, u)
    scatterDots(listOf(52f to 38f, 42f to 55f, 60f to 47f), Color(0xFF7A9B58), 1.1f, u)
}

/** 鱼香肉丝：一束一束的细丝（肉丝 / 木耳丝 / 笋丝） */
private fun DrawScope.yuXiangPork(u: Float) {
    drawCircle(Color(0xFFC85C2E), radius = 24f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFE28448), radius = 17f * u, center = Offset(49f * u, 49f * u))
    for (i in 0 until 9) {
        val yy = 36f + i * 3.6f
        val startX = 30f + (i % 3) * 2.5f
        val endX = 70f - (i % 4) * 3f
        val color = when (i % 4) {
            0 -> Color(0xFFB4622F)
            1 -> Color(0xFF3E3128)
            2 -> Color(0xFFE3C98C)
            else -> Color(0xFFC97B3C)
        }
        val path = Path().apply {
            moveTo(startX * u, yy * u)
            cubicTo((startX + 8f) * u, (yy - 2.6f) * u, (endX - 8f) * u, (yy + 2.8f) * u, endX * u, (yy - 0.6f) * u)
        }
        drawPath(path, color, style = Stroke(2.1f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    scatterDots(listOf(50f to 62f, 41f to 45f, 60f to 52f), Color(0x66FFFFFF), 1.6f, u)
    scatterDots(listOf(44f to 59f, 56f to 40f), Color(0xFF76A85C), 1.1f, u)
}

/** 夫妻肺片：牛肉片与牛肚叠成小丘，红油淋面 */
private fun DrawScope.fuqiFeipian(u: Float) {
    drawCircle(Color(0xFF9A2A16), radius = 24f * u, center = Offset(50f * u, 50f * u))
    listOf(Triple(44f, 44f, -12f), Triple(56f, 47f, 14f), Triple(48f, 56f, -4f), Triple(58f, 59f, 20f), Triple(39f, 53f, 26f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawOval(Color(0xFF7A3A22), topLeft = Offset((x - 9f) * u, (y - 4.5f) * u), size = Size(18f * u, 9f * u))
            drawCircle(Color(0x4DFFFFFF), radius = 2.4f * u, center = Offset((x - 3f) * u, (y - 1.4f) * u))
        }
    }
    // 牛肚条
    listOf(Triple(50f, 40f, 8f), Triple(62f, 52f, -20f), Triple(42f, 62f, 18f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFD9B48C),
                topLeft = Offset((x - 7f) * u, (y - 2f) * u),
                size = Size(14f * u, 4f * u), cornerRadius = CornerRadius(2f * u)
            )
        }
    }
    drawCircle(Color(0x55C0392B), radius = 12f * u, center = Offset(50f * u, 52f * u))
    scatterDots(listOf(47f to 49f, 54f to 45f, 51f to 58f, 43f to 46f), Color(0xFFF0DDB8), 1.2f, u)
    // 香菜叶
    drawOval(Color(0xFF4E8B4A), topLeft = Offset(57f * u, 62f * u), size = Size(6f * u, 3.4f * u))
    drawOval(Color(0xFF5C9B55), topLeft = Offset(40f * u, 40f * u), size = Size(5.5f * u, 3f * u))
}

/** 口水鸡：带皮鸡块泡在红油里，芝麻花生铺面 */
private fun DrawScope.kouShuiChicken(u: Float) {
    drawCircle(Color(0xFFB33A1E), radius = 24f * u, center = Offset(50f * u, 50f * u))
    listOf(Triple(41f, 42f, -14f), Triple(56f, 44f, 16f), Triple(47f, 55f, -6f), Triple(60f, 58f, 24f), Triple(38f, 56f, 22f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFF6E3C0),
                topLeft = Offset((x - 9f) * u, (y - 6f) * u),
                size = Size(18f * u, 12f * u), cornerRadius = CornerRadius(4f * u)
            )
            drawRoundRect(
                Color(0xFFE3B85F),
                topLeft = Offset((x - 9f) * u, (y + 3.4f) * u),
                size = Size(18f * u, 2.8f * u), cornerRadius = CornerRadius(1.4f * u)
            )
            drawRoundRect(
                Color(0x66FFF8E6),
                topLeft = Offset((x - 6f) * u, (y - 4.4f) * u),
                size = Size(8f * u, 2.6f * u), cornerRadius = CornerRadius(1.2f * u)
            )
        }
    }
    drawCircle(Color(0x66C0392B), radius = 11f * u, center = Offset(50f * u, 50f * u))
    scatterDots(listOf(45f to 47f, 55f to 51f, 49f to 60f, 59f to 43f), Color(0xFFFFF3DA), 1.1f, u)
    scatterDots(listOf(52f to 44f, 43f to 58f), Color(0xFFE8C892), 1.4f, u)
    scatterDots(listOf(48f to 39f, 57f to 63f), Color(0xFF76A85C), 1.2f, u)
}

/** 酸菜鱼：金汤 + 白鱼片卷 + 酸菜段 + 泡椒圈 */
private fun DrawScope.sourFish(u: Float) {
    drawCircle(Color(0xFFE3B24E), radius = 26f * u, center = Offset(50f * u, 51f * u))
    drawCircle(Color(0xFFF0C96C), radius = 20f * u, center = Offset(49f * u, 49f * u))
    listOf(Triple(43f, 42f, -20f), Triple(57f, 45f, 14f), Triple(48f, 55f, 0f), Triple(60f, 60f, 28f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawOval(Color(0xFFFFF7EC), topLeft = Offset((x - 9f) * u, (y - 5f) * u), size = Size(18f * u, 10f * u))
            val vein = Path().apply {
                moveTo((x - 8f) * u, (y - 0.5f) * u)
                cubicTo((x - 3f) * u, (y - 3f) * u, (x + 3f) * u, (y + 2.6f) * u, (x + 8f) * u, (y - 0.6f) * u)
            }
            drawPath(vein, Color(0xFFE7D3C0), style = Stroke(1f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
    listOf(Triple(36f, 60f, -28f), Triple(62f, 38f, 24f), Triple(52f, 68f, 8f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF9AA855),
                topLeft = Offset((x - 6f) * u, (y - 1.8f) * u),
                size = Size(12f * u, 3.6f * u), cornerRadius = CornerRadius(1.6f * u)
            )
        }
    }
    listOf(44f to 50f, 58f to 54f).forEach { (x, y) ->
        drawCircle(Color(0xFF7FA84C), radius = 2.6f * u, center = Offset(x * u, y * u), style = Stroke(1.5f * u))
    }
    scatterDots(listOf(50f to 37f, 41f to 65f), Color(0xFFEFE3B8), 1f, u)
}

/** 毛血旺：深红汤 + 鸭血块 + 毛肚 + 干辣椒 */
private fun DrawScope.maoXueWang(u: Float) {
    redOil(u, 0xFF8F1F0E, 0xFFB6341A)
    listOf(Triple(40f, 45f, 10f), Triple(56f, 49f, 9f), Triple(47f, 61f, 10f), Triple(34f, 58f, 8f), Triple(64f, 63f, 9f)).forEach { (x, y, s) ->
        drawRoundRect(
            Color(0xFF6E2018),
            topLeft = Offset((x - s / 2) * u, (y - s / 2) * u),
            size = Size(s * u, s * 0.9f * u), cornerRadius = CornerRadius(2f * u)
        )
        drawRoundRect(
            Color(0xFF8B2C22),
            topLeft = Offset((x - s / 2 + 1f) * u, (y - s / 2 + 1f) * u),
            size = Size(s * 0.6f * u, s * 0.4f * u), cornerRadius = CornerRadius(1.4f * u)
        )
    }
    // 毛肚：波浪条
    listOf(50f to 38f, 62f to 56f, 38f to 66f).forEach { (x, y) ->
        val wave = Path().apply {
            moveTo((x - 7f) * u, y * u)
            cubicTo((x - 3f) * u, (y - 3f) * u, (x + 2f) * u, (y + 3f) * u, (x + 7f) * u, y * u)
        }
        drawPath(wave, Color(0xFFD6C1A0), style = Stroke(2.2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    listOf(Triple(44f, 52f, -20f), Triple(58f, 42f, 30f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF7E1A0E),
                topLeft = Offset((x - 5f) * u, (y - 1.6f) * u),
                size = Size(10f * u, 3.2f * u), cornerRadius = CornerRadius(1.5f * u)
            )
        }
    }
    scatterDots(listOf(52f to 65f, 36f to 48f, 64f to 50f), Color(0xFF719252), 1.1f, u)
}

/** 干煸四季豆：深绿长豆角段，带焦边，撒肉末与干辣椒 */
private fun DrawScope.dryFriedBeans(u: Float) {
    drawCircle(Color(0xFFCBC08A), radius = 25f * u, center = Offset(50f * u, 51f * u))
    val beans = listOf(
        Triple(42f, 38f, -20f), Triple(56f, 41f, 18f), Triple(46f, 50f, -8f),
        Triple(60f, 54f, 24f), Triple(40f, 58f, 12f), Triple(52f, 63f, -16f), Triple(64f, 65f, 8f)
    )
    beans.forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF3F5A2A),
                topLeft = Offset((x - 11f) * u, (y - 2.4f) * u),
                size = Size(22f * u, 4.8f * u), cornerRadius = CornerRadius(2.4f * u)
            )
            drawRoundRect(
                Color(0xFF5C7A3A),
                topLeft = Offset((x - 10f) * u, (y - 1.8f) * u),
                size = Size(14f * u, 1.8f * u), cornerRadius = CornerRadius(0.9f * u)
            )
            drawRoundRect(
                Color(0xFF2E4020),
                topLeft = Offset((x - 11f) * u, (y + 1.2f) * u),
                size = Size(22f * u, 1.2f * u), cornerRadius = CornerRadius(0.6f * u)
            )
        }
    }
    scatterDots(listOf(48f to 45f, 57f to 48f, 43f to 54f, 61f to 60f, 51f to 57f), Color(0xFF6B3A22), 1.3f, u)
    listOf(Triple(36f, 47f, 40f), Triple(63f, 43f, -30f), Triple(48f, 68f, 15f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF9E2314),
                topLeft = Offset((x - 4.5f) * u, (y - 1.6f) * u),
                size = Size(9f * u, 3.2f * u), cornerRadius = CornerRadius(1.6f * u)
            )
        }
    }
}

/** 蒜泥白肉：白肉薄片卷 + 红油蒜泥淋面 + 黄瓜片 */
private fun DrawScope.garlicPork(u: Float) {
    drawCircle(Color(0xFFE7E1D2), radius = 25f * u, center = Offset(50f * u, 50f * u))
    listOf(Triple(43f, 44f, -16f), Triple(57f, 47f, 18f), Triple(49f, 58f, -4f), Triple(60f, 62f, 26f), Triple(37f, 57f, 10f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFFFFAF0),
                topLeft = Offset((x - 9f) * u, (y - 5.5f) * u),
                size = Size(18f * u, 11f * u), cornerRadius = CornerRadius(5.5f * u)
            )
            drawRoundRect(
                Color(0xFFF0E2CE),
                topLeft = Offset((x - 9f) * u, (y + 1.6f) * u),
                size = Size(18f * u, 2.6f * u), cornerRadius = CornerRadius(1.3f * u)
            )
        }
    }
    drawCircle(Color(0x88C0392B), radius = 10f * u, center = Offset(50f * u, 51f * u))
    scatterDots(listOf(47f to 49f, 53f to 52f, 50f to 56f), Color(0xFFEED9A8), 1.3f, u)
    // 黄瓜片
    listOf(36f to 40f, 64f to 44f).forEach { (x, y) ->
        drawCircle(Color(0xFFA8CF7E), radius = 4f * u, center = Offset(x * u, y * u))
        drawCircle(Color(0xFFDFF0C4), radius = 2.4f * u, center = Offset(x * u, y * u))
    }
    scatterDots(listOf(55f to 62f, 43f to 66f), Color(0xFF76A85C), 1.1f, u)
}

/** 粉蒸肉：米粉裹住的肉块，底下垫南瓜 */
private fun DrawScope.steamedPorkRice(u: Float) {
    drawCircle(Color(0xFFE09A3E), radius = 25f * u, center = Offset(50f * u, 51f * u))
    drawCircle(Color(0xFFEDB05A), radius = 19f * u, center = Offset(49f * u, 49f * u))
    val chunks = listOf(
        Triple(40f, 42f, 11f), Triple(55f, 44f, 12f), Triple(46f, 55f, 11f),
        Triple(60f, 58f, 10f), Triple(36f, 56f, 9f)
    )
    chunks.forEach { (x, y, s) ->
        drawRoundRect(
            Color(0xFFB98B4E),
            topLeft = Offset((x - s / 2) * u, (y - s / 2) * u),
            size = Size(s * u, s * 0.9f * u), cornerRadius = CornerRadius(2.6f * u)
        )
        drawRoundRect(
            Color(0xFFD2A76B),
            topLeft = Offset((x - s / 2 + 0.8f) * u, (y - s / 2 + 0.8f) * u),
            size = Size(s * 0.62f * u, s * 0.4f * u), cornerRadius = CornerRadius(1.6f * u)
        )
        // 米粉颗粒感
        scatterDots(listOf((x - 1f) to (y + 1.4f)), Color(0xFF8F6437), 0.9f, u)
    }
    scatterDots(listOf(50f to 40f, 63f to 50f, 44f to 63f), Color(0xFF76A85C), 1.2f, u)
}

/** 辣子鸡：满盘干辣椒里找鸡块 */
private fun DrawScope.spicyChicken(u: Float) {
    drawCircle(Color(0xFFA8261A), radius = 26f * u, center = Offset(50f * u, 50f * u))
    drawCircle(Color(0xFFC13824), radius = 20f * u, center = Offset(49f * u, 49f * u))
    listOf(Triple(44f, 44f, 6f), Triple(57f, 51f, 6f), Triple(47f, 60f, 6f), Triple(62f, 60f, 5f)).forEach { (x, y, s) ->
        drawRoundRect(
            Color(0xFFD79A48),
            topLeft = Offset((x - s / 2) * u, (y - s / 2) * u),
            size = Size(s * u, s * u), cornerRadius = CornerRadius(1.8f * u)
        )
    }
    val chilli = listOf(
        Triple(38f, 39f, -24f), Triple(52f, 37f, 16f), Triple(64f, 42f, -10f),
        Triple(34f, 50f, 8f), Triple(48f, 50f, 40f), Triple(60f, 55f, -30f),
        Triple(41f, 62f, 20f), Triple(56f, 68f, -6f), Triple(67f, 62f, 34f)
    )
    chilli.forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF8C1A10),
                topLeft = Offset((x - 6f) * u, (y - 1.8f) * u),
                size = Size(12f * u, 3.6f * u), cornerRadius = CornerRadius(1.7f * u)
            )
            drawRoundRect(
                Color(0xFFB0241A),
                topLeft = Offset((x - 5f) * u, (y - 1.2f) * u),
                size = Size(6f * u, 1.2f * u), cornerRadius = CornerRadius(0.6f * u)
            )
        }
    }
    scatterDots(listOf(45f to 55f, 58f to 44f, 50f to 70f), Color(0xFF7A9B58), 1.2f, u)
}

/** 藤椒鸡：清汤白肉片，上面是青花椒簇与青椒圈 */
private fun DrawScope.pepperChicken(u: Float) {
    drawCircle(Color(0xFFE9DFC4), radius = 25f * u, center = Offset(50f * u, 51f * u))
    drawCircle(Color(0xFFF4EDD9), radius = 19f * u, center = Offset(49f * u, 49f * u))
    listOf(Triple(42f, 43f, -12f), Triple(57f, 45f, 15f), Triple(48f, 56f, -4f), Triple(61f, 60f, 22f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFFFF8E8),
                topLeft = Offset((x - 10f) * u, (y - 5f) * u),
                size = Size(20f * u, 10f * u), cornerRadius = CornerRadius(4.5f * u)
            )
            drawRoundRect(
                Color(0xFFEAD9B8),
                topLeft = Offset((x - 10f) * u, (y + 2f) * u),
                size = Size(20f * u, 2.4f * u), cornerRadius = CornerRadius(1.2f * u)
            )
        }
    }
    // 藤椒簇
    listOf(44f to 40f, 56f to 52f, 47f to 63f, 63f to 45f).forEach { (x, y) ->
        scatterDots(
            listOf((x - 1.6f) to (y - 1f), (x + 1.6f) to (y - 0.6f), (x - 0.4f) to (y + 1.6f), (x + 1.2f) to (y + 1.4f)),
            Color(0xFF6E9150), 1.1f, u
        )
        drawCircle(Color(0xFF8FB56B), radius = 2.8f * u, center = Offset(x * u, y * u), style = Stroke(0.8f * u))
    }
    listOf(38f to 58f, 60f to 66f).forEach { (x, y) ->
        drawCircle(Color(0xFF5C8A46), radius = 3f * u, center = Offset(x * u, y * u), style = Stroke(1.6f * u))
    }
}

/** 豆花：几团嫩白豆花，配角上一碟红油 */
private fun DrawScope.douhua(u: Float) {
    drawCircle(Color(0xFFF0E8D4), radius = 25f * u, center = Offset(50f * u, 51f * u))
    listOf(Triple(44f, 45f, 11f), Triple(58f, 49f, 12f), Triple(48f, 59f, 11f), Triple(61f, 62f, 9f), Triple(37f, 55f, 10f)).forEach { (x, y, r) ->
        drawCircle(Color(0xFFFFFDF6), radius = r * u, center = Offset(x * u, y * u))
        drawCircle(Color(0xFFF3EAD6), radius = r * u, center = Offset(x * u, y * u), style = Stroke(0.9f * u))
    }
    // 红油蘸碟
    drawCircle(Color(0xFFEFE4D0), radius = 8f * u, center = Offset(74f * u, 28f * u))
    drawCircle(Color(0xFFC23B22), radius = 6.2f * u, center = Offset(74f * u, 28f * u))
    drawCircle(Color(0xFFD9552C), radius = 4f * u, center = Offset(73.4f * u, 27.4f * u))
    scatterDots(listOf(46f to 52f, 55f to 57f, 51f to 66f), Color(0xFFEBD3A6), 1.2f, u)
    scatterDots(listOf(52f to 44f, 42f to 60f), Color(0xFF76A85C), 1.1f, u)
}

/** 担担面：细面 + 肉臊 + 红油 + 花生碎 */
private fun DrawScope.danDanNoodle(u: Float) {
    drawCircle(Color(0xFFF2E4C8), radius = 25f * u, center = Offset(50f * u, 51f * u))
    repeat(8) { i ->
        val y = 38f + i * 3.2f
        val path = Path().apply {
            moveTo(28f * u, y * u)
            cubicTo(40f * u, (y - 5f) * u, 60f * u, (y + 5f) * u, 72f * u, (y - 1f) * u)
        }
        drawPath(
            path,
            if (i % 2 == 0) Color(0xFFF0D28A) else Color(0xFFE7C46F),
            style = Stroke(2.4f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )
    }
    drawCircle(Color(0x88C13A22), radius = 13f * u, center = Offset(50f * u, 52f * u))
    scatterDots(listOf(45f to 48f, 53f to 46f, 49f to 56f, 56f to 54f, 42f to 54f), Color(0xFF6E3A22), 1.5f, u)
    scatterDots(listOf(58f to 48f, 44f to 58f), Color(0xFFEBD3A6), 1.2f, u)
    scatterDots(listOf(52f to 60f, 46f to 43f), Color(0xFF76A85C), 1.1f, u)
}

/** 红油抄手：几只元宝形抄手泡在红油里 */
private fun DrawScope.redOilWonton(u: Float) {
    redOil(u, 0xFFA82914, 0xFFC74822)
    listOf(Triple(41f, 43f, -18f), Triple(57f, 44f, 16f), Triple(47f, 57f, -6f), Triple(60f, 60f, 22f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            val body = Path().apply {
                moveTo((x - 9f) * u, (y + 4f) * u)
                cubicTo((x - 9f) * u, (y - 5f) * u, (x - 2f) * u, (y - 6f) * u, x * u, (y - 1f) * u)
                cubicTo((x + 3f) * u, (y - 6f) * u, (x + 9f) * u, (y - 4f) * u, (x + 9f) * u, (y + 4f) * u)
                close()
            }
            drawPath(body, Color(0xFFF8EDD8))
            val fold = Path().apply {
                moveTo((x - 6f) * u, (y + 2.4f) * u)
                cubicTo((x - 4f) * u, (y - 2f) * u, (x + 4f) * u, (y - 2f) * u, (x + 6f) * u, (y + 2.4f) * u)
            }
            drawPath(fold, Color(0xFFE4D2B4), style = Stroke(1f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
    scatterDots(listOf(50f to 48f, 44f to 52f, 56f to 55f), Color(0xFFFFF3DA), 1.1f, u)
    scatterDots(listOf(38f to 62f, 62f to 38f), Color(0xFF76A85C), 1.2f, u)
}

/** 泡椒凤爪：弯钩形凤爪泡在清亮泡椒水里 */
private fun DrawScope.pickledChickenFeet(u: Float) {
    drawCircle(Color(0xFFE4E7C6), radius = 25f * u, center = Offset(50f * u, 51f * u))
    drawCircle(Color(0xFFF0F2DA), radius = 19f * u, center = Offset(49f * u, 49f * u))
    listOf(Triple(41f, 44f, -20f), Triple(58f, 48f, 25f), Triple(47f, 59f, 5f), Triple(61f, 63f, -15f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            val claw = Path().apply {
                moveTo((x - 8f) * u, (y - 3f) * u)
                cubicTo((x - 4f) * u, (y - 6f) * u, (x + 4f) * u, (y + 4f) * u, (x + 8f) * u, (y - 2f) * u)
            }
            drawPath(claw, Color(0xFFF5E3C4), style = Stroke(4.2f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            val toe = Path().apply {
                moveTo((x - 2f) * u, (y + 1f) * u)
                cubicTo((x + 1f) * u, (y + 4f) * u, (x + 4f) * u, (y + 5f) * u, (x + 6f) * u, (y + 5.4f) * u)
            }
            drawPath(toe, Color(0xFFF0DBB8), style = Stroke(2.4f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
    // 泡椒
    listOf(Triple(37f, 58f, 30f), Triple(62f, 40f, -35f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF7FA452),
                topLeft = Offset((x - 6f) * u, (y - 2f) * u),
                size = Size(12f * u, 4f * u), cornerRadius = CornerRadius(2f * u)
            )
            drawRoundRect(
                Color(0xFF9DBF6C),
                topLeft = Offset((x - 5f) * u, (y - 1.4f) * u),
                size = Size(7f * u, 1.6f * u), cornerRadius = CornerRadius(0.8f * u)
            )
        }
    }
    // 芹菜段
    listOf(Triple(50f, 38f, 10f), Triple(46f, 66f, -12f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFA9C97A),
                topLeft = Offset((x - 5f) * u, (y - 1.4f) * u),
                size = Size(10f * u, 2.8f * u), cornerRadius = CornerRadius(1.4f * u)
            )
        }
    }
}

/** 咸烧白：倒扣的层叠肉片，底是芽菜 */
private fun DrawScope.saltedSteamedPork(u: Float) {
    drawCircle(Color(0xFFE3D3B4), radius = 25f * u, center = Offset(50f * u, 51f * u))
    repeat(6) { i ->
        val y = 38f + i * 4.6f
        val x = 50f + (i % 2) * 1.6f
        drawRoundRect(
            Color(0xFF7E3A22),
            topLeft = Offset((x - 17f) * u, y * u),
            size = Size(34f * u, 4f * u), cornerRadius = CornerRadius(1.8f * u)
        )
        drawRoundRect(
            Color(0xFFF1DFC2),
            topLeft = Offset((x - 17f) * u, (y + 1.2f) * u),
            size = Size(34f * u, 1.4f * u), cornerRadius = CornerRadius(0.7f * u)
        )
    }
    scatterDots(
        listOf(43f to 45f, 57f to 48f, 47f to 55f, 61f to 58f, 39f to 60f, 53f to 64f),
        Color(0xFF4E3A24), 1.4f, u
    )
    scatterDots(listOf(50f to 41f, 44f to 62f), Color(0xFF6B5232), 1.1f, u)
    scatterDots(listOf(58f to 66f), Color(0xFF76A85C), 1.2f, u)
}

/** 四川泡菜：泡萝卜条、豇豆、红椒圈，泡在淡盐水里 */
private fun DrawScope.sichuanPickle(u: Float) {
    drawCircle(Color(0xFFEFE6CE), radius = 25f * u, center = Offset(50f * u, 51f * u))
    listOf(Triple(40f, 42f, -18f), Triple(54f, 44f, 12f), Triple(48f, 55f, -6f), Triple(62f, 56f, 26f), Triple(36f, 55f, 8f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFFF7EEDC),
                topLeft = Offset((x - 8f) * u, (y - 3f) * u),
                size = Size(16f * u, 6f * u), cornerRadius = CornerRadius(3f * u)
            )
            drawRoundRect(
                Color(0xFFF0C9C0),
                topLeft = Offset((x - 8f) * u, (y + 0.8f) * u),
                size = Size(16f * u, 1.6f * u), cornerRadius = CornerRadius(0.8f * u)
            )
        }
    }
    // 豇豆
    listOf(Triple(44f, 66f, -12f), Triple(60f, 38f, 20f)).forEach { (x, y, deg) ->
        rotate(deg, Offset(x * u, y * u)) {
            drawRoundRect(
                Color(0xFF5F7F3C),
                topLeft = Offset((x - 10f) * u, (y - 1.6f) * u),
                size = Size(20f * u, 3.2f * u), cornerRadius = CornerRadius(1.6f * u)
            )
        }
    }
    // 红椒圈
    listOf(52f to 62f, 38f to 46f).forEach { (x, y) ->
        drawCircle(Color(0xFFBE2A18), radius = 3.2f * u, center = Offset(x * u, y * u), style = Stroke(1.8f * u))
    }
    scatterDots(listOf(56f to 50f, 46f to 48f), Color(0xFFE8D89A), 1f, u)
}

/** 显示相册照片（本地路径）或云端照片（http 地址）；解码失败回退到插画 */
@Composable
fun PhotoOrArt(photo: String?, art: Int, modifier: Modifier = Modifier) {
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, photo) {
        value = null
        val p = photo ?: return@produceState
        if (p.startsWith("http")) {
            RemotePhotos.cache.get(p)?.let { value = it; return@produceState }
            value = withContext(Dispatchers.IO) { fetchRemote(p) }
            value?.let { RemotePhotos.cache.put(p, it) }
        } else {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    BitmapFactory.decodeFile(p, BitmapFactory.Options().apply { inSampleSize = 2 })
                        ?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    val image = bmp
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        Box(modifier.background(Color(0xFFFDF1E6))) {
            DishArt(art, Modifier.fillMaxSize())
        }
    }
}

/** 云端照片的小内存缓存：列表来回滚不用反复下载 */
private object RemotePhotos {
    val cache = object : android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: androidx.compose.ui.graphics.ImageBitmap): Int =
            value.width * value.height * 4 / 1024
    }
}

private fun fetchRemote(url: String): androidx.compose.ui.graphics.ImageBitmap? = runCatching {
    val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
    conn.connectTimeout = 6000
    conn.readTimeout = 8000
    conn.inputStream.use { input ->
        val bytes = input.readBytes()
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = 2 })
            ?.asImageBitmap()
    }
}.getOrNull()
