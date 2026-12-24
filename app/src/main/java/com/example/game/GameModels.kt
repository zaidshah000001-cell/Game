package com.example.game

import androidx.compose.ui.graphics.Color

const val WORLD_W = 1000f
const val WORLD_H = 1520f
const val PADDLE_Y = 1365f
const val PADDLE_HEIGHT = 30f
const val PADDLE_BASE_WIDTH = 200f
const val PADDLE_WIDE_WIDTH = 290f
const val BALL_RADIUS = 16f
const val BRICK_COLS = 8
const val BRICK_MARGIN_X = 44f
const val BRICK_GAP = 14f
const val BRICK_HEIGHT = 46f
const val BRICK_TOP_Y = 168f

enum class GamePhase {
    IDLE,
    AIMING,
    PLAYING,
    PAUSED,
    STAGE_CLEAR,
    BOSS_DEFEATED,
    GAME_OVER
}

enum class BrickKind {
    STANDARD,
    ARMORED,
    BOMB,
    INDESTRUCTIBLE
}

enum class BrickTone(val fill: Color, val highlight: Color, val shadow: Color) {
    INDIGO(Color(0xFF5B4BFF), Color(0xFF8C7FFF), Color(0xFF3E2FE0)),
    CYAN(Color(0xFF00B4D8), Color(0xFF5CE1FA), Color(0xFF0086A6)),
    MAGENTA(Color(0xFFFF2E7E), Color(0xFFFF79AD), Color(0xFFD11560)),
    AMBER(Color(0xFFFF9500), Color(0xFFFFC15E), Color(0xFFD47400)),
    MINT(Color(0xFF00C476), Color(0xFF5CEBB0), Color(0xFF009457)),
    VIOLET(Color(0xFF8B3DFF), Color(0xFFB785FF), Color(0xFF671FD1)),
    SLATE(Color(0xFF334155), Color(0xFF64748B), Color(0xFF1E293B))
}

enum class PowerUpType(val label: String, val badge: String, val color: Color) {
    MULTI_BALL("MULTI x3", "x3", Color(0xFF5B4BFF)),
    LASER("LASER", "LZ", Color(0xFFFF2E7E)),
    WIDE_PADDLE("WIDE", "W+", Color(0xFF00B4D8)),
    SHIELD("SHIELD", "SH", Color(0xFF00C476)),
    SLOW_MO("SLOW", "SL", Color(0xFFFF9500)),
    EXTRA_LIFE("+1 LIFE", "+1", Color(0xFF8B3DFF))
}

enum class BossPattern(val title: String) {
    AEGIS_CORE("AEGIS CORE"),
    TWIN_PRISM("TWIN PRISM"),
    SOVEREIGN("SOVEREIGN")
}

data class TrailPoint(val x: Float, val y: Float)

data class Ball(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float = BALL_RADIUS,
    val color: Color = Color(0xFF5B4BFF),
    val trail: List<TrailPoint> = emptyList(),
    val stuckToPaddle: Boolean = false
)

data class Brick(
    val id: Int,
    val col: Int,
    val row: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val hp: Int,
    val maxHp: Int,
    val kind: BrickKind,
    val tone: BrickTone,
    val hitFlash: Float = 0f
)

data class LaserBolt(
    val id: Int,
    val x: Float,
    val y: Float,
    val vy: Float,
    val color: Color = Color(0xFFFF2E7E)
)

data class EnemyProjectile(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float = 14f,
    val color: Color = Color(0xFFFF2E7E)
)

data class PowerUpDrop(
    val id: Int,
    val x: Float,
    val y: Float,
    val vy: Float,
    val type: PowerUpType
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val alpha: Float,
    val life: Float,
    val maxLife: Float,
    val rotation: Float,
    val rotSpeed: Float
)

data class Shockwave(
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val color: Color,
    val alpha: Float
)

data class FloatingText(
    val text: String,
    val x: Float,
    val y: Float,
    val color: Color,
    val alpha: Float,
    val life: Float,
    val maxLife: Float,
    val scale: Float = 1f
)

data class BossState(
    val tier: Int,
    val pattern: BossPattern,
    val x: Float,
    val y: Float,
    val baseY: Float,
    val width: Float,
    val height: Float,
    val hp: Int,
    val maxHp: Int,
    val movePhase: Float = 0f,
    val fireTimer: Float = 1.6f,
    val telegraph: Float = 0f,
    val shieldActive: Boolean = false,
    val shieldTimer: Float = 4.2f,
    val hitFlash: Float = 0f,
    val orbitAngle: Float = 0f,
    val minionSpawnTimer: Float = 9.5f
)

data class ActivePowerUpHud(
    val type: PowerUpType,
    val remainingSec: Float,
    val maxSec: Float
)

data class StageInfo(
    val number: Int,
    val name: String,
    val isBossStage: Boolean,
    val accent: BrickTone
)

data class GameSnapshot(
    val phase: GamePhase = GamePhase.IDLE,
    val stage: Int = 1,
    val stageName: String = "PRISM GATE",
    val isBossStage: Boolean = false,
    val score: Int = 0,
    val bestScore: Int = 0,
    val lives: Int = 3,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val bossesDefeated: Int = 0,
    val bricksRemaining: Int = 0,
    val paddleX: Float = WORLD_W / 2f,
    val paddleWidth: Float = PADDLE_BASE_WIDTH,
    val paddleRecoil: Float = 0f,
    val shieldActive: Boolean = false,
    val laserRemaining: Float = 0f,
    val wideRemaining: Float = 0f,
    val slowRemaining: Float = 0f,
    val balls: List<Ball> = emptyList(),
    val bricks: List<Brick> = emptyList(),
    val lasers: List<LaserBolt> = emptyList(),
    val enemyProjectiles: List<EnemyProjectile> = emptyList(),
    val drops: List<PowerUpDrop> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<Shockwave> = emptyList(),
    val popups: List<FloatingText> = emptyList(),
    val boss: BossState? = null,
    val shakeX: Float = 0f,
    val shakeY: Float = 0f,
    val hitFlashScreen: Float = 0f,
    val scoreSavedForRun: Boolean = false
) {
    val activePowerUps: List<ActivePowerUpHud>
        get() = buildList {
            if (laserRemaining > 0f) add(ActivePowerUpHud(PowerUpType.LASER, laserRemaining, 9f))
            if (wideRemaining > 0f) add(ActivePowerUpHud(PowerUpType.WIDE_PADDLE, wideRemaining, 11f))
            if (slowRemaining > 0f) add(ActivePowerUpHud(PowerUpType.SLOW_MO, slowRemaining, 7f))
            if (shieldActive) add(ActivePowerUpHud(PowerUpType.SHIELD, 1f, 1f))
        }
}
