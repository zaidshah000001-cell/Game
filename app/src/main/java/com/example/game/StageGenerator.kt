package com.example.game

import kotlin.math.abs

object StageGenerator {

    private val stageNames = listOf(
        "PRISM GATE",
        "CYAN CASCADE",
        "CORAL CHEVRON",
        "VAULT MATRIX",
        "AEGIS CORE",
        "SOLAR ARCH",
        "VELOCITY WAVE",
        "ORBIT LOCK",
        "SHARD CITADEL",
        "TWIN PRISM",
        "NEON CROWN",
        "HYPER LATTICE",
        "PULSE CANYON",
        "APEX SPECTRUM",
        "SOVEREIGN"
    )

    val previewStages: List<StageInfo> = (1..15).map { num ->
        val isBoss = num % 5 == 0
        val accent = when {
            isBoss -> BrickTone.MAGENTA
            num % 4 == 1 -> BrickTone.INDIGO
            num % 4 == 2 -> BrickTone.CYAN
            num % 4 == 3 -> BrickTone.AMBER
            else -> BrickTone.MINT
        }
        StageInfo(num, stageNameFor(num), isBoss, accent)
    }

    fun stageNameFor(stage: Int): String {
        return if (stage <= stageNames.size) {
            stageNames[stage - 1]
        } else if (stage % 5 == 0) {
            "SOVEREIGN MK-${stage / 5}"
        } else {
            "SECTOR ${stage.toString().padStart(2, '0')}"
        }
    }

    fun brickWidth(): Float {
        return (WORLD_W - BRICK_MARGIN_X * 2f - BRICK_GAP * (BRICK_COLS - 1)) / BRICK_COLS
    }

    fun brickX(col: Int): Float = BRICK_MARGIN_X + col * (brickWidth() + BRICK_GAP)
    fun brickY(row: Int): Float = BRICK_TOP_Y + row * (BRICK_HEIGHT + BRICK_GAP)

    fun buildStage(stage: Int, nextId: () -> Int): Pair<List<Brick>, BossState?> {
        if (stage % 5 == 0) {
            val tier = (stage / 5).coerceAtLeast(1)
            val boss = createBoss(tier)
            val guardBricks = createBossGuardBricks(tier, nextId)
            return guardBricks to boss
        }

        val bw = brickWidth()
        val bricks = mutableListOf<Brick>()
        val palette = listOf(
            BrickTone.INDIGO,
            BrickTone.CYAN,
            BrickTone.MAGENTA,
            BrickTone.AMBER,
            BrickTone.MINT,
            BrickTone.VIOLET
        )
        val patternIdx = (stage - 1) % 7
        val rows = (5 + (stage / 3)).coerceAtMost(8)

        for (r in 0 until rows) {
            for (c in 0 until BRICK_COLS) {
                val include = when (patternIdx) {
                    0 -> r < 4 || (c != 0 && c != 7) // Prism Gate
                    1 -> (r + c) % 2 == 0 || r == 0 || r == rows - 1 // Cascade Checker
                    2 -> abs(c - 3.5f) <= (rows - r) * 0.72f + 0.6f // Chevron Pyramid
                    3 -> c == 0 || c == 7 || r == 0 || r == rows - 1 || (c in 2..5 && r in 2..rows - 3) // Vault Matrix
                    4 -> abs(c - 3.5f) + abs(r - (rows - 1) / 2f) <= 4.3f // Diamond Core
                    5 -> c != 3 && c != 4 || r <= 1 || r >= rows - 2 // Twin Towers
                    else -> r % 2 == 0 || c == 1 || c == 6 || (c in 3..4 && r == rows - 2) // Hyper Lattice
                }
                if (!include) continue

                val isIndestructible = stage >= 7 &&
                    patternIdx in listOf(3, 5) &&
                    r == rows - 1 &&
                    (c == 0 || c == 7)

                val isBomb = !isIndestructible &&
                    ((stage >= 2 && r == rows / 2 && (c == 2 || c == 5)) ||
                        (stage >= 6 && r == 1 && c == 3))

                val baseHp = when {
                    isIndestructible -> 99
                    isBomb -> 1
                    stage >= 8 && r <= 1 -> 3
                    (stage >= 3 && r == 0) || (stage >= 4 && r == 1 && (c == 0 || c == 7 || c in 3..4)) -> 2
                    else -> 1
                }

                val kind = when {
                    isIndestructible -> BrickKind.INDESTRUCTIBLE
                    isBomb -> BrickKind.BOMB
                    baseHp >= 2 -> BrickKind.ARMORED
                    else -> BrickKind.STANDARD
                }

                val tone = when (kind) {
                    BrickKind.INDESTRUCTIBLE -> BrickTone.SLATE
                    BrickKind.BOMB -> BrickTone.AMBER
                    else -> palette[(r + c / 2 + stage) % palette.size]
                }

                bricks.add(
                    Brick(
                        id = nextId(),
                        col = c,
                        row = r,
                        x = brickX(c),
                        y = brickY(r),
                        width = bw,
                        height = BRICK_HEIGHT,
                        hp = baseHp,
                        maxHp = baseHp,
                        kind = kind,
                        tone = tone
                    )
                )
            }
        }
        return bricks to null
    }

    private fun createBoss(tier: Int): BossState {
        val pattern = when ((tier - 1) % 3) {
            0 -> BossPattern.AEGIS_CORE
            1 -> BossPattern.TWIN_PRISM
            else -> BossPattern.SOVEREIGN
        }
        val maxHp = 22 + (tier - 1) * 14
        return BossState(
            tier = tier,
            pattern = pattern,
            x = WORLD_W / 2f,
            y = 295f,
            baseY = 295f,
            width = if (pattern == BossPattern.TWIN_PRISM) 256f else 224f,
            height = 112f,
            hp = maxHp,
            maxHp = maxHp,
            fireTimer = 1.9f,
            shieldTimer = 4.6f,
            minionSpawnTimer = 10f
        )
    }

    private fun createBossGuardBricks(tier: Int, nextId: () -> Int): List<Brick> {
        val bw = brickWidth()
        val bricks = mutableListOf<Brick>()
        val row = 5
        val cols = listOf(0, 1, 3, 4, 6, 7)
        for (c in cols) {
            val isBomb = c == 3 || c == 4
            bricks.add(
                Brick(
                    id = nextId(),
                    col = c,
                    row = row,
                    x = brickX(c),
                    y = brickY(row),
                    width = bw,
                    height = BRICK_HEIGHT,
                    hp = if (isBomb) 1 else (1 + (tier / 2)).coerceAtMost(3),
                    maxHp = if (isBomb) 1 else (1 + (tier / 2)).coerceAtMost(3),
                    kind = if (isBomb) BrickKind.BOMB else if (tier >= 2) BrickKind.ARMORED else BrickKind.STANDARD,
                    tone = if (isBomb) BrickTone.AMBER else if (c < 4) BrickTone.CYAN else BrickTone.INDIGO
                )
            )
        }
        return bricks
    }
}
