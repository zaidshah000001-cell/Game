package com.example.ui.screens

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.Ball
import com.example.game.BossState
import com.example.game.Brick
import com.example.game.BrickKind
import com.example.game.EnemyProjectile
import com.example.game.FloatingText
import com.example.game.GameSnapshot
import com.example.game.LaserBolt
import com.example.game.PADDLE_HEIGHT
import com.example.game.PADDLE_Y
import com.example.game.Particle
import com.example.game.PowerUpDrop
import com.example.game.Shockwave
import com.example.game.WORLD_H
import com.example.game.WORLD_W
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.renderPrismArena(
    state: GameSnapshot,
    accentColor: Color,
    accentDark: Color,
    gridColor: Color,
    mintColor: Color,
    magentaColor: Color,
    pulsePhase: Float
) {
    val scale = minOf(size.width / WORLD_W, size.height / WORLD_H)
    val offsetX = (size.width - WORLD_W * scale) / 2f + state.shakeX * scale
    val offsetY = (size.height - WORLD_H * scale) / 2f + state.shakeY * scale

    // Subtle crisp architectural grid
    val step = 100f * scale
    var gx = offsetX
    while (gx <= offsetX + WORLD_W * scale + 1f) {
        drawLine(
            color = gridColor,
            start = Offset(gx, offsetY),
            end = Offset(gx, offsetY + WORLD_H * scale),
            strokeWidth = 1f
        )
        gx += step
    }
    var gy = offsetY
    while (gy <= offsetY + WORLD_H * scale + 1f) {
        drawLine(
            color = gridColor,
            start = Offset(offsetX, gy),
            end = Offset(offsetX + WORLD_W * scale, gy),
            strokeWidth = 1f
        )
        gy += step
    }

    // Subtle danger/screen flash tint on bomb or boss shatter
    if (state.hitFlashScreen > 0.01f) {
        drawRect(
            color = magentaColor.copy(alpha = state.hitFlashScreen * 0.25f),
            topLeft = Offset(0f, 0f),
            size = size
        )
    }

    // Shield bottom energy barrier
    if (state.shieldActive) {
        val sy = offsetY + (PADDLE_Y + 52f) * scale
        drawLine(
            color = mintColor.copy(alpha = 0.28f),
            start = Offset(offsetX + 18f * scale, sy),
            end = Offset(offsetX + (WORLD_W - 18f) * scale, sy),
            strokeWidth = 18f * scale
        )
        drawLine(
            color = mintColor.copy(alpha = 0.85f + 0.15f * sin(pulsePhase * 4f)),
            start = Offset(offsetX + 18f * scale, sy),
            end = Offset(offsetX + (WORLD_W - 18f) * scale, sy),
            strokeWidth = 5f * scale
        )
    }

    // Shockwave rings
    state.shockwaves.forEach { sw ->
        drawShockwave(sw, offsetX, offsetY, scale)
    }

    // Bricks
    state.bricks.forEach { br ->
        drawBrick(br, offsetX, offsetY, scale, pulsePhase)
    }

    // Boss entity
    state.boss?.let { boss ->
        drawBoss(boss, offsetX, offsetY, scale, magentaColor, accentColor, pulsePhase)
    }

    // Laser bolts
    state.lasers.forEach { bolt ->
        drawLaser(bolt, offsetX, offsetY, scale)
    }

    // Enemy projectiles
    state.enemyProjectiles.forEach { proj ->
        drawEnemyProjectile(proj, offsetX, offsetY, scale)
    }

    // Power-up drops
    state.drops.forEach { drop ->
        drawPowerUpDrop(drop, offsetX, offsetY, scale)
    }

    // Paddle with sculpted bevel and optional laser turrets
    drawPaddle(
        paddleX = state.paddleX,
        paddleWidth = state.paddleWidth,
        recoil = state.paddleRecoil,
        laserActive = state.laserRemaining > 0f,
        accentColor = accentColor,
        accentDark = accentDark,
        magentaColor = magentaColor,
        offsetX = offsetX,
        offsetY = offsetY,
        scale = scale
    )

    // Balls + glowing trails
    state.balls.forEach { ball ->
        drawBall(ball, offsetX, offsetY, scale)
    }

    // Particles
    state.particles.forEach { p ->
        drawParticle(p, offsetX, offsetY, scale)
    }

    // Floating score popups
    state.popups.forEach { popup ->
        drawPopup(popup, offsetX, offsetY, scale)
    }
}

private fun DrawScope.drawBrick(
    br: Brick,
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    pulsePhase: Float
) {
    val left = offsetX + br.x * scale
    val top = offsetY + br.y * scale
    val w = br.width * scale
    val h = br.height * scale
    val radius = CornerRadius(12f * scale, 12f * scale)

    // Soft colored drop shadow on white arena
    drawRoundRect(
        color = br.tone.fill.copy(alpha = 0.18f),
        topLeft = Offset(left, top + 5f * scale),
        size = Size(w, h),
        cornerRadius = radius
    )

    // Solid bottom lip bevel
    drawRoundRect(
        color = br.tone.shadow,
        topLeft = Offset(left, top + 3f * scale),
        size = Size(w, h),
        cornerRadius = radius
    )

    // Main glossy fill
    val fillBrush = Brush.verticalGradient(
        colors = listOf(br.tone.highlight, br.tone.fill),
        startY = top,
        endY = top + h
    )
    drawRoundRect(
        brush = fillBrush,
        topLeft = Offset(left, top),
        size = Size(w, h - 3f * scale),
        cornerRadius = radius
    )

    // Specular glass highlight strip
    drawRoundRect(
        color = Color.White.copy(alpha = 0.36f),
        topLeft = Offset(left + 8f * scale, top + 5f * scale),
        size = Size((w - 16f * scale).coerceAtLeast(2f), 8f * scale),
        cornerRadius = CornerRadius(6f * scale, 6f * scale)
    )

    // Bomb pulse core
    if (br.kind == BrickKind.BOMB) {
        val cx = left + w / 2f
        val cy = top + (h - 3f * scale) / 2f
        val pulse = 0.72f + 0.28f * sin(pulsePhase * 6f)
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = 9f * scale * pulse,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFFFF2E7E),
            radius = 5f * scale * pulse,
            center = Offset(cx, cy)
        )
    }

    // Armored HP indicator pips
    if (br.kind == BrickKind.ARMORED && br.maxHp > 1) {
        val pipSize = 5f * scale
        val gap = 7f * scale
        val totalW = br.maxHp * pipSize + (br.maxHp - 1) * gap
        val startX = left + (w - totalW) / 2f
        val py = top + (h - 3f * scale) / 2f
        for (i in 0 until br.maxHp) {
            drawCircle(
                color = if (i < br.hp) Color.White else Color.White.copy(alpha = 0.28f),
                radius = pipSize / 2f,
                center = Offset(startX + i * (pipSize + gap) + pipSize / 2f, py)
            )
        }
    }

    // Indestructible metallic X hatch
    if (br.kind == BrickKind.INDESTRUCTIBLE) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(left + 2f * scale, top + 2f * scale),
            size = Size(w - 4f * scale, h - 7f * scale),
            cornerRadius = radius,
            style = Stroke(width = 2.5f * scale)
        )
    }

    // Hit flash overlay
    if (br.hitFlash > 0.02f) {
        drawRoundRect(
            color = Color.White.copy(alpha = br.hitFlash * 0.78f),
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = radius
        )
    }
}

private fun DrawScope.drawBoss(
    boss: BossState,
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    magentaColor: Color,
    accentColor: Color,
    pulsePhase: Float
) {
    val cx = offsetX + boss.x * scale
    val cy = offsetY + boss.y * scale
    val hw = boss.width * scale / 2f
    val hh = boss.height * scale / 2f

    // Soft ambient boss aura
    drawCircle(
        color = (if (boss.telegraph > 0.1f) magentaColor else accentColor)
            .copy(alpha = 0.10f + boss.telegraph * 0.16f),
        radius = hw * (1.28f + 0.08f * sin(pulsePhase * 4f)),
        center = Offset(cx, cy)
    )

    // Shield ring for Sovereign phase
    if (boss.shieldActive) {
        drawRoundRect(
            color = Color(0xFF00B4D8).copy(alpha = 0.72f),
            topLeft = Offset(cx - hw - 14f * scale, cy - hh - 14f * scale),
            size = Size((hw + 14f * scale) * 2f, (hh + 14f * scale) * 2f),
            cornerRadius = CornerRadius(34f * scale, 34f * scale),
            style = Stroke(width = 6f * scale)
        )
    }

    // Orbiting diamond prism satellites
    repeat(2) { idx ->
        val ang = boss.orbitAngle + idx * PI.toFloat()
        val ox = cx + cos(ang) * (hw + 30f * scale)
        val oy = cy + sin(ang) * (hh * 0.65f)
        rotate(degrees = (ang * 180f / PI.toFloat()), pivot = Offset(ox, oy)) {
            drawRoundRect(
                color = if (idx == 0) Color(0xFF00B4D8) else magentaColor,
                topLeft = Offset(ox - 12f * scale, oy - 12f * scale),
                size = Size(24f * scale, 24f * scale),
                cornerRadius = CornerRadius(6f * scale, 6f * scale)
            )
        }
    }

    // Main faceted boss chassis
    val path = Path().apply {
        moveTo(cx - hw * 0.78f, cy - hh)
        lineTo(cx + hw * 0.78f, cy - hh)
        lineTo(cx + hw, cy - hh * 0.2f)
        lineTo(cx + hw * 0.82f, cy + hh)
        lineTo(cx - hw * 0.82f, cy + hh)
        lineTo(cx - hw, cy - hh * 0.2f)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF8B3DFF), magentaColor),
            startY = cy - hh,
            endY = cy + hh
        )
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.7f),
        style = Stroke(width = 3.5f * scale)
    )

    // Glowing eye / charge core
    val eyeRadius = (22f + boss.telegraph * 10f) * scale
    drawCircle(
        color = Color.White,
        radius = eyeRadius,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = if (boss.telegraph > 0.2f) Color(0xFFFF9500) else accentColor,
        radius = eyeRadius * 0.56f,
        center = Offset(cx, cy)
    )

    // Hit flash overlay
    if (boss.hitFlash > 0.02f) {
        drawPath(
            path = path,
            color = Color.White.copy(alpha = boss.hitFlash * 0.78f)
        )
    }
}

private fun DrawScope.drawPaddle(
    paddleX: Float,
    paddleWidth: Float,
    recoil: Float,
    laserActive: Boolean,
    accentColor: Color,
    accentDark: Color,
    magentaColor: Color,
    offsetX: Float,
    offsetY: Float,
    scale: Float
) {
    val w = paddleWidth * scale
    val h = PADDLE_HEIGHT * scale
    val left = offsetX + (paddleX - paddleWidth / 2f) * scale
    val top = offsetY + (PADDLE_Y - PADDLE_HEIGHT / 2f + recoil) * scale
    val radius = CornerRadius(h / 2f, h / 2f)

    // Soft tinted shadow
    drawRoundRect(
        color = accentColor.copy(alpha = 0.26f),
        topLeft = Offset(left + 4f * scale, top + 8f * scale),
        size = Size(w - 8f * scale, h),
        cornerRadius = radius
    )

    // Sculpted paddle pill
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(accentColor, accentDark, accentColor),
            startX = left,
            endX = left + w
        ),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = radius
    )

    // Crisp glossy top strip
    drawRoundRect(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(left + 14f * scale, top + 4f * scale),
        size = Size((w - 28f * scale).coerceAtLeast(4f), 6f * scale),
        cornerRadius = CornerRadius(4f * scale, 4f * scale)
    )

    // Twin blaster turrets when LASER active
    if (laserActive) {
        val tOffset = paddleWidth * 0.36f * scale
        val cx = offsetX + paddleX * scale
        for (dx in listOf(-tOffset, tOffset)) {
            drawRoundRect(
                color = magentaColor,
                topLeft = Offset(cx + dx - 7f * scale, top - 16f * scale),
                size = Size(14f * scale, 22f * scale),
                cornerRadius = CornerRadius(5f * scale, 5f * scale)
            )
            drawCircle(
                color = Color.White,
                radius = 4f * scale,
                center = Offset(cx + dx, top - 12f * scale)
            )
        }
    }
}

private fun DrawScope.drawBall(ball: Ball, offsetX: Float, offsetY: Float, scale: Float) {
    // Glowing tapered ribbon trail
    val trail = ball.trail
    trail.forEachIndexed { idx, pt ->
        val ratio = (idx + 1).toFloat() / (trail.size + 1)
        drawCircle(
            color = ball.color.copy(alpha = ratio * 0.30f),
            radius = ball.radius * scale * (0.35f + ratio * 0.55f),
            center = Offset(offsetX + pt.x * scale, offsetY + pt.y * scale)
        )
    }

    val cx = offsetX + ball.x * scale
    val cy = offsetY + ball.y * scale
    val r = ball.radius * scale

    // Outer glow halo
    drawCircle(
        color = ball.color.copy(alpha = 0.24f),
        radius = r * 1.55f,
        center = Offset(cx, cy)
    )
    // Solid core
    drawCircle(
        color = ball.color,
        radius = r,
        center = Offset(cx, cy)
    )
    // Specular shine
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = r * 0.36f,
        center = Offset(cx - r * 0.28f, cy - r * 0.28f)
    )
}

private fun DrawScope.drawLaser(bolt: LaserBolt, offsetX: Float, offsetY: Float, scale: Float) {
    val x = offsetX + bolt.x * scale
    val y = offsetY + bolt.y * scale
    drawRoundRect(
        color = bolt.color.copy(alpha = 0.28f),
        topLeft = Offset(x - 6f * scale, y - 24f * scale),
        size = Size(12f * scale, 48f * scale),
        cornerRadius = CornerRadius(6f * scale, 6f * scale)
    )
    drawRoundRect(
        color = bolt.color,
        topLeft = Offset(x - 3f * scale, y - 20f * scale),
        size = Size(6f * scale, 40f * scale),
        cornerRadius = CornerRadius(3f * scale, 3f * scale)
    )
}

private fun DrawScope.drawEnemyProjectile(
    proj: EnemyProjectile,
    offsetX: Float,
    offsetY: Float,
    scale: Float
) {
    val cx = offsetX + proj.x * scale
    val cy = offsetY + proj.y * scale
    val r = proj.radius * scale
    drawCircle(color = proj.color.copy(alpha = 0.28f), radius = r * 1.6f, center = Offset(cx, cy))
    drawCircle(color = proj.color, radius = r, center = Offset(cx, cy))
    drawCircle(color = Color.White, radius = r * 0.42f, center = Offset(cx, cy))
}

private fun DrawScope.drawPowerUpDrop(
    drop: PowerUpDrop,
    offsetX: Float,
    offsetY: Float,
    scale: Float
) {
    val cx = offsetX + drop.x * scale
    val cy = offsetY + drop.y * scale
    val w = 78f * scale
    val h = 40f * scale
    drawRoundRect(
        color = drop.type.color.copy(alpha = 0.22f),
        topLeft = Offset(cx - w / 2f, cy - h / 2f + 4f * scale),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f, h / 2f)
    )
    drawRoundRect(
        color = drop.type.color,
        topLeft = Offset(cx - w / 2f, cy - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f, h / 2f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.85f),
        topLeft = Offset(cx - w / 2f, cy - h / 2f),
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f, h / 2f),
        style = Stroke(width = 2.5f * scale)
    )
    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        textSize = 21f * scale
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(
        drop.type.badge,
        cx,
        cy + 7.5f * scale,
        paint
    )
}

private fun DrawScope.drawParticle(p: Particle, offsetX: Float, offsetY: Float, scale: Float) {
    val cx = offsetX + p.x * scale
    val cy = offsetY + p.y * scale
    val s = p.size * scale
    rotate(degrees = p.rotation, pivot = Offset(cx, cy)) {
        drawRoundRect(
            color = p.color.copy(alpha = p.alpha),
            topLeft = Offset(cx - s / 2f, cy - s / 2f),
            size = Size(s, s),
            cornerRadius = CornerRadius(3f * scale, 3f * scale)
        )
    }
}

private fun DrawScope.drawShockwave(sw: Shockwave, offsetX: Float, offsetY: Float, scale: Float) {
    drawCircle(
        color = sw.color.copy(alpha = sw.alpha),
        radius = sw.radius * scale,
        center = Offset(offsetX + sw.x * scale, offsetY + sw.y * scale),
        style = Stroke(width = 5f * scale)
    )
}

private fun DrawScope.drawPopup(ft: FloatingText, offsetX: Float, offsetY: Float, scale: Float) {
    val cx = offsetX + ft.x * scale
    val cy = offsetY + ft.y * scale
    val argb = android.graphics.Color.argb(
        (ft.alpha * 255).toInt().coerceIn(0, 255),
        (ft.color.red * 255).toInt().coerceIn(0, 255),
        (ft.color.green * 255).toInt().coerceIn(0, 255),
        (ft.color.blue * 255).toInt().coerceIn(0, 255)
    )
    val paint = android.graphics.Paint().apply {
        color = argb
        textSize = 30f * scale * ft.scale
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    drawContext.canvas.nativeCanvas.drawText(ft.text, cx, cy, paint)
}
