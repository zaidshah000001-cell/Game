package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class PrismBreakEngine(
    private val feedback: ArcadeFeedbackManager
) {
    private var idCounter = 1
    private fun nextId(): Int = idCounter++

    var screenShakeEnabled: Boolean = true

    private var phase: GamePhase = GamePhase.IDLE
    private var stage: Int = 1
    private var score: Int = 0
    private var bestScore: Int = 0
    private var lives: Int = 3
    private var combo: Int = 0
    private var maxCombo: Int = 0
    private var bossesDefeated: Int = 0
    private var scoreSavedForRun: Boolean = false

    private var paddleX: Float = WORLD_W / 2f
    private var targetPaddleX: Float = WORLD_W / 2f
    private var paddleVelocityX: Float = 0f
    private var paddleWidth: Float = PADDLE_BASE_WIDTH
    private var paddleRecoil: Float = 0f

    private var shieldActive: Boolean = false
    private var laserRemaining: Float = 0f
    private var wideRemaining: Float = 0f
    private var slowRemaining: Float = 0f
    private var laserCooldown: Float = 0f

    private val balls = mutableListOf<Ball>()
    private val bricks = mutableListOf<Brick>()
    private val lasers = mutableListOf<LaserBolt>()
    private val enemyProjectiles = mutableListOf<EnemyProjectile>()
    private val drops = mutableListOf<PowerUpDrop>()
    private val particles = mutableListOf<Particle>()
    private val shockwaves = mutableListOf<Shockwave>()
    private val popups = mutableListOf<FloatingText>()
    private var boss: BossState? = null

    private var shakeIntensity: Float = 0f
    private var hitStopTimer: Float = 0f
    private var hitFlashScreen: Float = 0f

    fun updateBestScore(best: Int) {
        bestScore = max(bestScore, best)
    }

    fun startNewGame(startStage: Int = 1): GameSnapshot {
        stage = startStage.coerceAtLeast(1)
        score = 0
        lives = 3
        combo = 0
        maxCombo = 0
        bossesDefeated = 0
        scoreSavedForRun = false
        clearPowerUps()
        loadStage(stage)
        return snapshot()
    }

    fun nextStage(): GameSnapshot {
        stage += 1
        combo = 0
        clearPowerUps()
        loadStage(stage)
        return snapshot()
    }

    fun returnToMenu(): GameSnapshot {
        phase = GamePhase.IDLE
        balls.clear()
        lasers.clear()
        enemyProjectiles.clear()
        drops.clear()
        return snapshot()
    }

    fun pauseGame(): GameSnapshot {
        if (phase == GamePhase.PLAYING || phase == GamePhase.AIMING) {
            phase = GamePhase.PAUSED
        }
        return snapshot()
    }

    fun resumeGame(): GameSnapshot {
        if (phase == GamePhase.PAUSED) {
            phase = if (balls.any { it.stuckToPaddle }) GamePhase.AIMING else GamePhase.PLAYING
        }
        return snapshot()
    }

    fun markScoreSaved(): GameSnapshot {
        scoreSavedForRun = true
        return snapshot()
    }

    fun setPaddleTarget(worldX: Float) {
        val half = paddleWidth / 2f + 16f
        targetPaddleX = worldX.coerceIn(half, WORLD_W - half)
    }

    fun launchBall(): GameSnapshot {
        if (phase == GamePhase.AIMING) {
            val baseSpeed = ballTargetSpeed()
            val updated = balls.map { ball ->
                if (ball.stuckToPaddle) {
                    val angle = (-0.26f + Random.nextFloat() * 0.52f)
                    ball.copy(
                        vx = sin(angle) * baseSpeed,
                        vy = -cos(angle) * baseSpeed,
                        stuckToPaddle = false
                    )
                } else {
                    ball
                }
            }
            balls.clear()
            balls.addAll(updated)
            phase = GamePhase.PLAYING
            shockwaves.add(Shockwave(paddleX, PADDLE_Y - PADDLE_HEIGHT / 2f, 16f, 110f, Color(0xFF5B4BFF), 0.7f))
            feedback.onPaddleHit()
        }
        return snapshot()
    }

    private fun clearPowerUps() {
        laserRemaining = 0f
        wideRemaining = 0f
        slowRemaining = 0f
        shieldActive = false
        paddleWidth = PADDLE_BASE_WIDTH
        laserCooldown = 0f
    }

    private fun loadStage(targetStage: Int) {
        val (stageBricks, stageBoss) = StageGenerator.buildStage(targetStage, ::nextId)
        bricks.clear()
        bricks.addAll(stageBricks)
        boss = stageBoss
        lasers.clear()
        enemyProjectiles.clear()
        drops.clear()
        particles.clear()
        shockwaves.clear()
        popups.clear()
        paddleX = WORLD_W / 2f
        targetPaddleX = WORLD_W / 2f
        paddleRecoil = 0f
        spawnStickyBall()
        phase = GamePhase.AIMING
    }

    private fun spawnStickyBall() {
        balls.clear()
        balls.add(
            Ball(
                id = nextId(),
                x = paddleX,
                y = PADDLE_Y - PADDLE_HEIGHT / 2f - BALL_RADIUS - 3f,
                vx = 0f,
                vy = 0f,
                color = if (stage % 5 == 0) Color(0xFFFF2E7E) else Color(0xFF5B4BFF),
                stuckToPaddle = true
            )
        )
    }

    private fun ballTargetSpeed(): Float {
        val base = 760f + ((stage - 1) * 32f).coerceAtMost(320f)
        val slowMul = if (slowRemaining > 0f) 0.74f else 1f
        return base * slowMul
    }

    fun step(rawDt: Float): GameSnapshot {
        val dt = rawDt.coerceIn(0f, 0.033f)

        // Update decaying visuals even during hit-stop
        updateShakeAndFlash(dt)
        updateParticles(dt)
        updateShockwaves(dt)
        updatePopups(dt)

        if (phase == GamePhase.IDLE || phase == GamePhase.PAUSED ||
            phase == GamePhase.STAGE_CLEAR || phase == GamePhase.BOSS_DEFEATED || phase == GamePhase.GAME_OVER
        ) {
            return snapshot()
        }

        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            return snapshot()
        }

        // Smooth responsive paddle tracking
        val prevPaddleX = paddleX
        val blend = (dt * 34f).coerceIn(0f, 1f)
        paddleX += (targetPaddleX - paddleX) * blend
        val halfW = paddleWidth / 2f + 16f
        paddleX = paddleX.coerceIn(halfW, WORLD_W - halfW)
        paddleVelocityX = if (dt > 0.0001f) (paddleX - prevPaddleX) / dt else 0f
        paddleRecoil = max(0f, paddleRecoil - dt * 52f)

        // Power-up timers
        val targetWidth = if (wideRemaining > 0f) PADDLE_WIDE_WIDTH else PADDLE_BASE_WIDTH
        paddleWidth += (targetWidth - paddleWidth) * (dt * 12f).coerceIn(0f, 1f)
        if (wideRemaining > 0f) wideRemaining = max(0f, wideRemaining - dt)
        if (slowRemaining > 0f) slowRemaining = max(0f, slowRemaining - dt)
        if (laserRemaining > 0f) {
            laserRemaining = max(0f, laserRemaining - dt)
            if (phase == GamePhase.PLAYING) {
                laserCooldown -= dt
                if (laserCooldown <= 0f) {
                    fireLasers()
                    laserCooldown = 0.24f
                }
            }
        }

        // Decay brick flash
        for (i in bricks.indices) {
            if (bricks[i].hitFlash > 0f) {
                bricks[i] = bricks[i].copy(hitFlash = max(0f, bricks[i].hitFlash - dt * 5.5f))
            }
        }

        // Keep sticky balls anchored to paddle
        for (i in balls.indices) {
            val b = balls[i]
            if (b.stuckToPaddle) {
                balls[i] = b.copy(
                    x = paddleX,
                    y = PADDLE_Y - PADDLE_HEIGHT / 2f - b.radius - 3f,
                    trail = emptyList()
                )
            }
        }

        if (phase == GamePhase.PLAYING) {
            updateBoss(dt)
            updateLasers(dt)
            updateDrops(dt)
            updateEnemyProjectiles(dt)

            // Substepped ball physics prevents tunneling at high speeds
            val subSteps = 3
            val subDt = dt / subSteps
            repeat(subSteps) {
                stepBalls(subDt)
            }

            checkVictoryOrLoss()
        }

        bestScore = max(bestScore, score)
        return snapshot()
    }

    private fun fireLasers() {
        val offset = paddleWidth * 0.36f
        val y = PADDLE_Y - PADDLE_HEIGHT / 2f - 10f
        lasers.add(LaserBolt(nextId(), paddleX - offset, y, -1380f, Color(0xFFFF2E7E)))
        lasers.add(LaserBolt(nextId(), paddleX + offset, y, -1380f, Color(0xFF00B4D8)))
        feedback.onLaserFire()
    }

    private fun updateBoss(dt: Float) {
        val current = boss ?: return
        val speedScale = 1f + (current.tier - 1) * 0.22f
        val movePhase = current.movePhase + dt * (1.25f * speedScale)
        val orbitAngle = current.orbitAngle + dt * (2.4f * speedScale)

        val ampX = if (current.pattern == BossPattern.SOVEREIGN) 310f else 265f
        val newX = (WORLD_W / 2f + sin(movePhase) * ampX)
            .coerceIn(current.width / 2f + 36f, WORLD_W - current.width / 2f - 36f)
        val newY = current.baseY + when (current.pattern) {
            BossPattern.AEGIS_CORE -> sin(movePhase * 2f) * 24f
            BossPattern.TWIN_PRISM -> sin(movePhase * 2f) * 48f
            BossPattern.SOVEREIGN -> sin(movePhase * 3f) * 42f
        }

        var shieldActive = current.shieldActive
        var shieldTimer = current.shieldTimer - dt
        if (current.pattern == BossPattern.SOVEREIGN && shieldTimer <= 0f) {
            shieldActive = !shieldActive
            shieldTimer = if (shieldActive) 2.2f else 5.2f
            shockwaves.add(Shockwave(newX, newY, 40f, 175f, Color(0xFF00B4D8), 0.7f))
        }

        var fireTimer = current.fireTimer - dt
        var telegraph = if (fireTimer < 0.55f) ((0.55f - fireTimer) / 0.55f).coerceIn(0f, 1f) else 0f
        if (fireTimer <= 0f) {
            fireBossVolley(current.copy(x = newX, y = newY))
            fireTimer = (2.35f - current.tier * 0.16f).coerceAtLeast(1.1f)
            telegraph = 0f
        }

        var minionTimer = current.minionSpawnTimer - dt
        if (minionTimer <= 0f && bricks.count { it.kind != BrickKind.INDESTRUCTIBLE } < 10) {
            spawnBossMinions(current.tier)
            minionTimer = 11.5f
        }

        boss = current.copy(
            x = newX,
            y = newY,
            movePhase = movePhase,
            orbitAngle = orbitAngle,
            fireTimer = fireTimer,
            telegraph = telegraph,
            shieldActive = shieldActive,
            shieldTimer = shieldTimer,
            hitFlash = max(0f, current.hitFlash - dt * 6f),
            minionSpawnTimer = minionTimer
        )
    }

    private fun fireBossVolley(b: BossState) {
        val baseSpeed = 420f + b.tier * 35f
        val y = b.y + b.height / 2f + 12f
        when (b.pattern) {
            BossPattern.AEGIS_CORE -> {
                val angle = atan2((PADDLE_Y - y), (paddleX - b.x))
                enemyProjectiles.add(
                    EnemyProjectile(
                        nextId(), b.x, y,
                        cos(angle) * baseSpeed, sin(angle) * baseSpeed,
                        color = Color(0xFFFF2E7E)
                    )
                )
            }
            BossPattern.TWIN_PRISM -> {
                for (dx in listOf(-68f, 0f, 68f)) {
                    val spread = dx * 1.4f
                    enemyProjectiles.add(
                        EnemyProjectile(
                            nextId(), b.x + dx, y,
                            spread, baseSpeed,
                            color = Color(0xFF8B3DFF)
                        )
                    )
                }
            }
            BossPattern.SOVEREIGN -> {
                for (deg in listOf(-28f, -14f, 0f, 14f, 28f)) {
                    val rad = (deg * PI / 180.0).toFloat()
                    enemyProjectiles.add(
                        EnemyProjectile(
                            nextId(), b.x, y,
                            sin(rad) * baseSpeed * 1.05f, cos(rad) * baseSpeed * 1.05f,
                            color = Color(0xFFFF2E7E)
                        )
                    )
                }
            }
        }
        shockwaves.add(Shockwave(b.x, y, 16f, 82f, Color(0xFFFF2E7E), 0.65f))
    }

    private fun spawnBossMinions(tier: Int) {
        val bw = StageGenerator.brickWidth()
        val row = 6
        val cols = listOf(1, 3, 4, 6)
        cols.forEach { c ->
            if (bricks.none { it.col == c && it.row == row }) {
                bricks.add(
                    Brick(
                        id = nextId(),
                        col = c,
                        row = row,
                        x = StageGenerator.brickX(c),
                        y = StageGenerator.brickY(row),
                        width = bw,
                        height = BRICK_HEIGHT,
                        hp = if (tier >= 2) 2 else 1,
                        maxHp = if (tier >= 2) 2 else 1,
                        kind = if (tier >= 2) BrickKind.ARMORED else BrickKind.STANDARD,
                        tone = BrickTone.VIOLET,
                        hitFlash = 0.8f
                    )
                )
            }
        }
        popups.add(FloatingText("DRONES!", WORLD_W / 2f, StageGenerator.brickY(row) - 20f, Color(0xFF8B3DFF), 1f, 1f, 1f, 1.1f))
    }

    private fun stepBalls(dt: Float) {
        val toRemove = mutableListOf<Int>()
        val targetSpeed = ballTargetSpeed()

        for (i in balls.indices) {
            var b = balls[i]
            if (b.stuckToPaddle) continue

            // Gentle speed normalization so ball never drags or spikes uncontrollably
            val curSpeed = hypot(b.vx, b.vy)
            if (curSpeed > 1f) {
                val nextSpeed = curSpeed + (targetSpeed - curSpeed) * (dt * 2.5f).coerceIn(0f, 1f)
                val minVy = nextSpeed * 0.24f
                var nvx = b.vx / curSpeed * nextSpeed
                var nvy = b.vy / curSpeed * nextSpeed
                if (abs(nvy) < minVy) {
                    val signY = if (nvy >= 0f) 1f else -1f
                    val signX = if (nvx >= 0f) 1f else -1f
                    nvy = signY * minVy
                    nvx = signX * kotlin.math.sqrt(max(0f, nextSpeed * nextSpeed - nvy * nvy))
                }
                b = b.copy(vx = nvx, vy = nvy)
            }

            var nx = b.x + b.vx * dt
            var ny = b.y + b.vy * dt
            var nvx = b.vx
            var nvy = b.vy

            // Wall bounces
            if (nx - b.radius < 12f) {
                nx = 12f + b.radius
                nvx = abs(nvx)
                spawnSparks(nx, ny, Color(0xFF00B4D8), 4)
            } else if (nx + b.radius > WORLD_W - 12f) {
                nx = WORLD_W - 12f - b.radius
                nvx = -abs(nvx)
                spawnSparks(nx, ny, Color(0xFF00B4D8), 4)
            }
            if (ny - b.radius < 12f) {
                ny = 12f + b.radius
                nvy = abs(nvy)
                spawnSparks(nx, ny, Color(0xFF5B4BFF), 5)
            }

            // Shield floor rescue
            val shieldY = PADDLE_Y + 52f
            if (shieldActive && nvy > 0f && ny + b.radius >= shieldY) {
                ny = shieldY - b.radius
                nvy = -abs(nvy)
                shieldActive = false
                addShake(9f)
                shockwaves.add(Shockwave(nx, shieldY, 16f, 150f, Color(0xFF00C476), 0.9f))
                spawnSparks(nx, shieldY, Color(0xFF00C476), 14)
                popups.add(FloatingText("SAVED!", nx, shieldY - 34f, Color(0xFF00C476), 1f, 0.9f, 0.9f, 1.15f))
                feedback.onPowerUp()
            }

            // Paddle collision with crisp English/spin angle control
            val pTop = PADDLE_Y - PADDLE_HEIGHT / 2f
            val pBottom = PADDLE_Y + PADDLE_HEIGHT / 2f
            val pLeft = paddleX - paddleWidth / 2f - 6f
            val pRight = paddleX + paddleWidth / 2f + 6f
            if (nvy > 0f &&
                ny + b.radius >= pTop &&
                ny - b.radius <= pBottom &&
                nx >= pLeft - b.radius * 0.6f &&
                nx <= pRight + b.radius * 0.6f
            ) {
                ny = pTop - b.radius
                val rel = ((nx - paddleX) / (paddleWidth / 2f)).coerceIn(-1f, 1f)
                val maxBounceAngle = (66f * PI / 180.0).toFloat()
                val spinAdjust = (paddleVelocityX / 2600f).coerceIn(-0.22f, 0.22f)
                val angle = (rel * maxBounceAngle + spinAdjust).coerceIn(-1.18f, 1.18f)
                val outSpeed = targetSpeed * (1f + abs(rel) * 0.08f)
                nvx = sin(angle) * outSpeed
                nvy = -cos(angle) * outSpeed
                combo = 0
                paddleRecoil = 11f
                addShake(3.2f)
                shockwaves.add(Shockwave(nx, pTop, 10f, 70f, Color(0xFF5B4BFF), 0.55f))
                spawnSparks(nx, pTop, Color(0xFF5B4BFF), 7)
                feedback.onPaddleHit()
            }

            // Boss collision
            boss?.let { currentBoss ->
                val hit = circleRectHit(
                    nx, ny, b.radius,
                    currentBoss.x - currentBoss.width / 2f,
                    currentBoss.y - currentBoss.height / 2f,
                    currentBoss.width, currentBoss.height
                )
                if (hit != null) {
                    if (abs(hit.first) > abs(hit.second)) {
                        nvx = if (hit.first > 0f) abs(nvx) else -abs(nvx)
                        nx += hit.first
                    } else {
                        nvy = if (hit.second > 0f) abs(nvy) else -abs(nvy)
                        ny += hit.second
                    }
                    damageBoss(nx, ny, if (currentBoss.shieldActive) 1 else 2)
                }
            }

            // Brick collision
            var brickHitIdx = -1
            var push: Pair<Float, Float>? = null
            for (j in bricks.indices) {
                val br = bricks[j]
                val hit = circleRectHit(nx, ny, b.radius, br.x, br.y, br.width, br.height)
                if (hit != null) {
                    brickHitIdx = j
                    push = hit
                    break
                }
            }
            if (brickHitIdx >= 0 && push != null) {
                val (px, py) = push
                if (abs(px) > abs(py)) {
                    nvx = if (px > 0f) abs(nvx) else -abs(nvx)
                    nx += px
                } else {
                    nvy = if (py > 0f) abs(nvy) else -abs(nvy)
                    ny += py
                }
                damageBrick(brickHitIdx, 1)
            }

            if (ny - b.radius > WORLD_H + 30f) {
                toRemove.add(b.id)
            } else {
                val trail = (b.trail + TrailPoint(nx, ny)).takeLast(11)
                balls[i] = b.copy(x = nx, y = ny, vx = nvx, vy = nvy, trail = trail)
            }
        }

        if (toRemove.isNotEmpty()) {
            balls.removeAll { it.id in toRemove }
        }
    }

    private fun circleRectHit(
        cx: Float, cy: Float, r: Float,
        rx: Float, ry: Float, rw: Float, rh: Float
    ): Pair<Float, Float>? {
        val closestX = cx.coerceIn(rx, rx + rw)
        val closestY = cy.coerceIn(ry, ry + rh)
        val dx = cx - closestX
        val dy = cy - closestY
        val distSq = dx * dx + dy * dy
        if (distSq >= r * r) return null

        val dist = kotlin.math.sqrt(distSq)
        if (dist > 0.0001f) {
            val overlap = r - dist
            return (dx / dist) * overlap to (dy / dist) * overlap
        }
        // Fallback if ball center is inside rect
        val left = cx - rx
        val right = (rx + rw) - cx
        val top = cy - ry
        val bottom = (ry + rh) - cy
        val minPen = min(min(left, right), min(top, bottom))
        return when (minPen) {
            left -> -(left + r) to 0f
            right -> (right + r) to 0f
            top -> 0f to -(top + r)
            else -> 0f to (bottom + r)
        }
    }

    private fun damageBrick(index: Int, damage: Int) {
        if (index !in bricks.indices) return
        val br = bricks[index]
        val cx = br.x + br.width / 2f
        val cy = br.y + br.height / 2f

        if (br.kind == BrickKind.INDESTRUCTIBLE) {
            bricks[index] = br.copy(hitFlash = 0.9f)
            spawnSparks(cx, cy, br.tone.highlight, 6)
            addShake(3f)
            feedback.onBrickHit(0, false)
            return
        }

        combo += 1
        maxCombo = max(maxCombo, combo)
        val nextHp = br.hp - damage
        if (nextHp <= 0) {
            bricks.removeAt(index)
            val points = (100 + min(combo * 25, 300)) * if (br.kind == BrickKind.ARMORED) 2 else 1
            score += points
            spawnSparks(cx, cy, br.tone.fill, 14)
            shockwaves.add(Shockwave(cx, cy, 12f, 76f, br.tone.fill, 0.55f))
            popups.add(
                FloatingText(
                    text = if (combo >= 4) "+$points x$combo" else "+$points",
                    x = cx,
                    y = cy,
                    color = br.tone.shadow,
                    alpha = 1f,
                    life = 0.72f,
                    maxLife = 0.72f,
                    scale = if (combo >= 4) 1.15f else 0.95f
                )
            )
            addShake(if (br.kind == BrickKind.BOMB) 18f else 5.5f)
            feedback.onBrickHit(combo, true)

            if (br.kind == BrickKind.BOMB) {
                detonateBomb(cx, cy)
            } else {
                maybeDropPowerUp(cx, cy)
            }
        } else {
            bricks[index] = br.copy(hp = nextHp, hitFlash = 1f)
            score += 45
            spawnSparks(cx, cy, br.tone.highlight, 8)
            addShake(4.2f)
            feedback.onBrickHit(combo, false)
        }
    }

    private fun detonateBomb(cx: Float, cy: Float) {
        feedback.onBombExplode()
        hitStopTimer = 0.028f
        hitFlashScreen = 0.25f
        shockwaves.add(Shockwave(cx, cy, 22f, 230f, Color(0xFFFF9500), 0.9f))
        shockwaves.add(Shockwave(cx, cy, 14f, 165f, Color(0xFFFF2E7E), 0.8f))
        spawnSparks(cx, cy, Color(0xFFFF9500), 26)
        spawnSparks(cx, cy, Color(0xFFFF2E7E), 18)
        popups.add(FloatingText("BOOM!", cx, cy - 16f, Color(0xFFFF2E7E), 1f, 0.95f, 0.95f, 1.4f))

        val blastRadius = 215f
        val victims = bricks.filter { b ->
            b.kind != BrickKind.INDESTRUCTIBLE &&
                hypot(b.x + b.width / 2f - cx, b.y + b.height / 2f - cy) <= blastRadius
        }.map { it.id }

        victims.forEach { vid ->
            val idx = bricks.indexOfFirst { it.id == vid }
            if (idx >= 0) damageBrick(idx, 3)
        }

        boss?.let { current ->
            if (hypot(current.x - cx, current.y - cy) <= blastRadius + 90f) {
                damageBoss(current.x, current.y, 4)
            }
        }
    }

    private fun damageBoss(hitX: Float, hitY: Float, damage: Int) {
        val current = boss ?: return
        val effectiveDamage = if (current.shieldActive) 1 else damage
        val nextHp = current.hp - effectiveDamage
        combo += 1
        maxCombo = max(maxCombo, combo)
        score += if (current.shieldActive) 60 else 180
        spawnSparks(hitX, hitY, if (current.shieldActive) Color(0xFF00B4D8) else Color(0xFFFF2E7E), 14)
        shockwaves.add(Shockwave(hitX, hitY, 16f, 92f, Color(0xFFFF2E7E), 0.72f))

        if (nextHp <= 0) {
            boss = null
            bossesDefeated += 1
            val bonus = 2500 * current.tier
            score += bonus
            if (lives < 5) lives += 1
            hitStopTimer = 0.06f
            hitFlashScreen = 0.45f
            addShake(30f)
            shockwaves.add(Shockwave(current.x, current.y, 30f, 380f, Color(0xFFFF2E7E), 1f))
            shockwaves.add(Shockwave(current.x, current.y, 20f, 270f, Color(0xFF5B4BFF), 0.9f))
            spawnSparks(current.x, current.y, Color(0xFFFF2E7E), 36)
            spawnSparks(current.x, current.y, Color(0xFF00B4D8), 28)
            spawnSparks(current.x, current.y, Color(0xFFFF9500), 22)
            popups.add(FloatingText("+$bonus", current.x, current.y, Color(0xFF5B4BFF), 1f, 1.3f, 1.3f, 1.65f))
            bricks.clear()
            enemyProjectiles.clear()
            feedback.onBossHit(defeated = true)
            phase = GamePhase.BOSS_DEFEATED
        } else {
            boss = current.copy(hp = nextHp, hitFlash = 1f)
            addShake(8.5f)
            feedback.onBossHit(defeated = false)
        }
    }

    private fun updateLasers(dt: Float) {
        val removeIds = mutableSetOf<Int>()
        for (i in lasers.indices) {
            val l = lasers[i]
            val ny = l.y + l.vy * dt
            if (ny < 0f) {
                removeIds.add(l.id)
                continue
            }
            var hit = false
            // Boss check
            boss?.let { current ->
                if (l.x in (current.x - current.width / 2f)..(current.x + current.width / 2f) &&
                    ny in (current.y - current.height / 2f)..(current.y + current.height / 2f)
                ) {
                    damageBoss(l.x, ny, 1)
                    hit = true
                }
            }
            if (!hit) {
                val bIdx = bricks.indexOfFirst { br ->
                    l.x in br.x..(br.x + br.width) && ny in br.y..(br.y + br.height)
                }
                if (bIdx >= 0) {
                    damageBrick(bIdx, 1)
                    hit = true
                }
            }
            if (hit) removeIds.add(l.id) else lasers[i] = l.copy(y = ny)
        }
        if (removeIds.isNotEmpty()) lasers.removeAll { it.id in removeIds }
    }

    private fun updateDrops(dt: Float) {
        val removeIds = mutableSetOf<Int>()
        for (i in drops.indices) {
            val d = drops[i]
            val ny = d.y + d.vy * dt
            val pTop = PADDLE_Y - PADDLE_HEIGHT / 2f - 22f
            val pBottom = PADDLE_Y + PADDLE_HEIGHT / 2f + 22f
            if (ny in pTop..pBottom && abs(d.x - paddleX) <= paddleWidth / 2f + 28f) {
                applyPowerUp(d.type, d.x, PADDLE_Y - 36f)
                removeIds.add(d.id)
            } else if (ny > WORLD_H + 40f) {
                removeIds.add(d.id)
            } else {
                drops[i] = d.copy(y = ny)
            }
        }
        if (removeIds.isNotEmpty()) drops.removeAll { it.id in removeIds }
    }

    private fun updateEnemyProjectiles(dt: Float) {
        val removeIds = mutableSetOf<Int>()
        for (i in enemyProjectiles.indices) {
            val p = enemyProjectiles[i]
            val nx = p.x + p.vx * dt
            val ny = p.y + p.vy * dt
            val pTop = PADDLE_Y - PADDLE_HEIGHT / 2f
            val pBottom = PADDLE_Y + PADDLE_HEIGHT / 2f
            if (nx in (paddleX - paddleWidth / 2f)..(paddleX + paddleWidth / 2f) &&
                ny + p.radius >= pTop && ny - p.radius <= pBottom
            ) {
                removeIds.add(p.id)
                if (shieldActive) {
                    shieldActive = false
                    shockwaves.add(Shockwave(nx, pTop, 14f, 110f, Color(0xFF00C476), 0.8f))
                    popups.add(FloatingText("BLOCKED", nx, pTop - 32f, Color(0xFF00C476), 1f, 0.9f, 0.9f, 1.15f))
                } else {
                    loseLife("HIT!")
                }
                continue
            }
            if (ny > WORLD_H + 40f || nx < -40f || nx > WORLD_W + 40f) {
                removeIds.add(p.id)
            } else {
                enemyProjectiles[i] = p.copy(x = nx, y = ny)
            }
        }
        if (removeIds.isNotEmpty()) enemyProjectiles.removeAll { it.id in removeIds }
    }

    private fun maybeDropPowerUp(x: Float, y: Float) {
        val dropChance = if (boss != null) 0.28f else 0.21f
        if (Random.nextFloat() > dropChance) return
        val roll = Random.nextFloat()
        val type = when {
            roll < 0.28f -> PowerUpType.MULTI_BALL
            roll < 0.50f -> PowerUpType.LASER
            roll < 0.69f -> PowerUpType.WIDE_PADDLE
            roll < 0.85f -> PowerUpType.SHIELD
            roll < 0.95f -> PowerUpType.SLOW_MO
            else -> PowerUpType.EXTRA_LIFE
        }
        drops.add(PowerUpDrop(nextId(), x, y, 290f, type))
    }

    private fun applyPowerUp(type: PowerUpType, x: Float, y: Float) {
        feedback.onPowerUp()
        score += 200
        shockwaves.add(Shockwave(x, y, 16f, 120f, type.color, 0.8f))
        popups.add(FloatingText(type.label, x, y - 24f, type.color, 1f, 1.0f, 1.0f, 1.25f))
        addShake(4.5f)
        when (type) {
            PowerUpType.MULTI_BALL -> spawnMultiBall()
            PowerUpType.LASER -> {
                laserRemaining = 9f
                laserCooldown = 0.05f
            }
            PowerUpType.WIDE_PADDLE -> wideRemaining = 11f
            PowerUpType.SHIELD -> shieldActive = true
            PowerUpType.SLOW_MO -> slowRemaining = 7f
            PowerUpType.EXTRA_LIFE -> lives = (lives + 1).coerceAtMost(5)
        }
    }

    private fun spawnMultiBall() {
        val current = balls.toList()
        if (current.isEmpty() || balls.size >= 12) return
        val speed = ballTargetSpeed()
        val additions = mutableListOf<Ball>()
        val palette = listOf(Color(0xFF00B4D8), Color(0xFFFF2E7E), Color(0xFF8B3DFF))
        current.forEachIndexed { idx, b ->
            if (balls.size + additions.size >= 12) return@forEachIndexed
            val baseAngle = atan2(b.vy, b.vx)
            for (delta in listOf(-0.42f, 0.42f)) {
                if (balls.size + additions.size >= 12) break
                val angle = baseAngle + delta
                var vy = sin(angle) * speed
                var vx = cos(angle) * speed
                if (abs(vy) < speed * 0.25f) vy = -speed * 0.45f
                additions.add(
                    Ball(
                        id = nextId(),
                        x = b.x,
                        y = b.y,
                        vx = vx,
                        vy = vy,
                        color = palette[(idx + (if (delta > 0) 1 else 0)) % palette.size],
                        stuckToPaddle = false
                    )
                )
            }
        }
        balls.addAll(additions)
    }

    private fun checkVictoryOrLoss() {
        val breakableRemaining = bricks.count { it.kind != BrickKind.INDESTRUCTIBLE }
        if (boss == null && breakableRemaining == 0) {
            score += 500 + stage * 150
            hitFlashScreen = 0.2f
            addShake(10f)
            shockwaves.add(Shockwave(WORLD_W / 2f, WORLD_H * 0.35f, 30f, 360f, Color(0xFF00C476), 0.9f))
            feedback.onStageClear()
            phase = GamePhase.STAGE_CLEAR
            return
        }

        if (balls.isEmpty()) {
            loseLife("MISS")
        }
    }

    private fun loseLife(label: String) {
        lives -= 1
        combo = 0
        hitFlashScreen = 0.35f
        addShake(18f)
        feedback.onLifeLost()
        popups.add(FloatingText(label, paddleX, PADDLE_Y - 64f, Color(0xFFFF3B5C), 1f, 0.95f, 0.95f, 1.35f))
        laserRemaining = 0f
        enemyProjectiles.clear()
        drops.clear()
        if (lives <= 0) {
            lives = 0
            bestScore = max(bestScore, score)
            phase = GamePhase.GAME_OVER
        } else {
            spawnStickyBall()
            phase = GamePhase.AIMING
        }
    }

    private fun addShake(amount: Float) {
        if (!screenShakeEnabled) return
        shakeIntensity = max(shakeIntensity, amount).coerceAtMost(32f)
    }

    private fun updateShakeAndFlash(dt: Float) {
        if (shakeIntensity > 0.1f && screenShakeEnabled) {
            shakeIntensity *= (1f - dt * 11f).coerceIn(0f, 1f)
        } else {
            shakeIntensity = 0f
        }
        if (hitFlashScreen > 0f) {
            hitFlashScreen = max(0f, hitFlashScreen - dt * 2.8f)
        }
    }

    private fun spawnSparks(x: Float, y: Float, color: Color, count: Int) {
        if (particles.size > 140) return
        repeat(count) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 130f + Random.nextFloat() * 340f
            val life = 0.32f + Random.nextFloat() * 0.36f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 60f,
                    size = 7f + Random.nextFloat() * 10f,
                    color = color,
                    alpha = 1f,
                    life = life,
                    maxLife = life,
                    rotation = Random.nextFloat() * 360f,
                    rotSpeed = (Random.nextFloat() - 0.5f) * 480f
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        var i = particles.lastIndex
        while (i >= 0) {
            val p = particles[i]
            val nl = p.life - dt
            if (nl <= 0f) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = p.vy + 680f * dt,
                    alpha = (nl / p.maxLife).coerceIn(0f, 1f),
                    life = nl,
                    rotation = p.rotation + p.rotSpeed * dt
                )
            }
            i--
        }
    }

    private fun updateShockwaves(dt: Float) {
        var i = shockwaves.lastIndex
        while (i >= 0) {
            val s = shockwaves[i]
            val nextR = s.radius + (s.maxRadius - s.radius) * (dt * 9.5f).coerceIn(0f, 1f) + dt * 110f
            val nextA = s.alpha - dt * 2.4f
            if (nextA <= 0.02f || nextR >= s.maxRadius) {
                shockwaves.removeAt(i)
            } else {
                shockwaves[i] = s.copy(radius = nextR, alpha = nextA.coerceIn(0f, 1f))
            }
            i--
        }
    }

    private fun updatePopups(dt: Float) {
        var i = popups.lastIndex
        while (i >= 0) {
            val p = popups[i]
            val nl = p.life - dt
            if (nl <= 0f) {
                popups.removeAt(i)
            } else {
                popups[i] = p.copy(
                    y = p.y - 78f * dt,
                    alpha = (nl / p.maxLife).coerceIn(0f, 1f),
                    life = nl
                )
            }
            i--
        }
    }

    fun snapshot(): GameSnapshot {
        val sx = if (shakeIntensity > 0f && screenShakeEnabled) (Random.nextFloat() * 2f - 1f) * shakeIntensity else 0f
        val sy = if (shakeIntensity > 0f && screenShakeEnabled) (Random.nextFloat() * 2f - 1f) * shakeIntensity else 0f
        return GameSnapshot(
            phase = phase,
            stage = stage,
            stageName = StageGenerator.stageNameFor(stage),
            isBossStage = stage % 5 == 0,
            score = score,
            bestScore = bestScore,
            lives = lives,
            combo = combo,
            maxCombo = maxCombo,
            bossesDefeated = bossesDefeated,
            bricksRemaining = bricks.count { it.kind != BrickKind.INDESTRUCTIBLE },
            paddleX = paddleX,
            paddleWidth = paddleWidth,
            paddleRecoil = paddleRecoil,
            shieldActive = shieldActive,
            laserRemaining = laserRemaining,
            wideRemaining = wideRemaining,
            slowRemaining = slowRemaining,
            balls = balls.toList(),
            bricks = bricks.toList(),
            lasers = lasers.toList(),
            enemyProjectiles = enemyProjectiles.toList(),
            drops = drops.toList(),
            particles = particles.toList(),
            shockwaves = shockwaves.toList(),
            popups = popups.toList(),
            boss = boss,
            shakeX = sx,
            shakeY = sy,
            hitFlashScreen = hitFlashScreen,
            scoreSavedForRun = scoreSavedForRun
        )
    }
}
