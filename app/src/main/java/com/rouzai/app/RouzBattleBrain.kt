package com.rouzai.app

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * First decision-making core for ROUZ AI.
 *
 * It consumes normalized observations from a future vision module and returns
 * high-level decisions for a future, user-authorized game-control module.
 * It does not read the screen or send gestures by itself.
 */
data class Point2(val x: Float, val y: Float) {
    fun distanceTo(other: Point2): Float = hypot(x - other.x, y - other.y)
}

data class EnemyObservation(
    val id: String,
    val position: Point2,
    val healthFraction: Float = 1f,
    val visible: Boolean = true
)

data class ProjectileObservation(
    val position: Point2,
    val velocity: Point2,
    val dangerRadius: Float = 34f
)

data class BattleObservation(
    val playerPosition: Point2,
    val playerHealthFraction: Float,
    val enemies: List<EnemyObservation>,
    val projectiles: List<ProjectileObservation>,
    val ammoFraction: Float = 1f,
    val safeDirections: List<Point2> = emptyList()
)

enum class BrainActionType { MOVE, AIM, SHOOT, WAIT }

data class BrainAction(
    val type: BrainActionType,
    val direction: Point2? = null,
    val targetId: String? = null,
    val confidence: Float,
    val reason: String
)

data class LearningProfile(
    val aggression: Float = 0.55f,
    val dodgeSensitivity: Float = 0.7f,
    val aimPriority: Float = 0.65f,
    val gamesObserved: Int = 0
) {
    fun updated(matchReward: Float): LearningProfile {
        val reward = matchReward.coerceIn(-1f, 1f)
        val step = 0.035f
        return copy(
            aggression = (aggression + reward * step).coerceIn(0.15f, 0.9f),
            dodgeSensitivity = (dodgeSensitivity - reward * step * 0.6f).coerceIn(0.25f, 1f),
            aimPriority = (aimPriority + reward * step * 0.4f).coerceIn(0.2f, 1f),
            gamesObserved = gamesObserved + 1
        )
    }
}

/**
 * Heuristic baseline. The profile is adjusted from match outcomes; this is
 * adaptive strategy tuning, not neural-network training.
 */
class RouzBattleBrain(profile: LearningProfile = LearningProfile()) {
    var profile: LearningProfile = profile
        private set

    fun decide(observation: BattleObservation): List<BrainAction> {
        val actions = mutableListOf<BrainAction>()
        val visibleEnemies = observation.enemies.filter { it.visible }
        val danger = incomingDanger(observation)

        if (danger > 0.35f) {
            val escape = chooseEscapeDirection(observation)
            if (escape != null) {
                actions += BrainAction(
                    BrainActionType.MOVE,
                    direction = escape,
                    confidence = danger.coerceIn(0f, 1f),
                    reason = "Incoming projectile threat"
                )
            }
        }

        val target = visibleEnemies.minByOrNull { enemy ->
            val distance = observation.playerPosition.distanceTo(enemy.position)
            distance * (0.65f + enemy.healthFraction.coerceIn(0f, 1f) * 0.35f)
        }

        if (target != null) {
            actions += BrainAction(
                BrainActionType.AIM,
                direction = normalizedDirection(observation.playerPosition, target.position),
                targetId = target.id,
                confidence = profile.aimPriority,
                reason = "Best visible target"
            )

            val distance = observation.playerPosition.distanceTo(target.position)
            val canEngage = observation.ammoFraction > 0.05f &&
                danger < 0.82f &&
                (distance < 430f || profile.aggression > 0.72f)
            if (canEngage) {
                actions += BrainAction(
                    BrainActionType.SHOOT,
                    targetId = target.id,
                    confidence = (0.55f + profile.aggression * 0.35f).coerceIn(0f, 1f),
                    reason = "Target in engagement range"
                )
            }
        }

        if (actions.isEmpty()) {
            actions += BrainAction(
                BrainActionType.WAIT,
                confidence = 0.5f,
                reason = "No reliable target or threat detected"
            )
        }
        return actions
    }

    /** Update strategy from a completed match: positive for good outcomes, negative for poor ones. */
    fun learnFromMatch(reward: Float) {
        profile = profile.updated(reward)
    }

    private fun incomingDanger(observation: BattleObservation): Float {
        var highest = 0f
        for (projectile in observation.projectiles) {
            val dx = observation.playerPosition.x - projectile.position.x
            val dy = observation.playerPosition.y - projectile.position.y
            val vx = projectile.velocity.x
            val vy = projectile.velocity.y
            val speedSquared = vx * vx + vy * vy
            if (speedSquared < 0.01f) continue
            val time = ((dx * vx + dy * vy) / speedSquared).coerceIn(0f, 1.5f)
            val closestX = projectile.position.x + vx * time
            val closestY = projectile.position.y + vy * time
            val distance = hypot(observation.playerPosition.x - closestX, observation.playerPosition.y - closestY)
            val risk = (1f - distance / max(1f, projectile.dangerRadius * 2f)) * profile.dodgeSensitivity
            highest = max(highest, risk.coerceIn(0f, 1f))
        }
        return highest
    }

    private fun chooseEscapeDirection(observation: BattleObservation): Point2? {
        val candidates = if (observation.safeDirections.isNotEmpty()) observation.safeDirections else listOf(
            Point2(1f, 0f), Point2(-1f, 0f), Point2(0f, 1f), Point2(0f, -1f),
            Point2(0.7f, 0.7f), Point2(-0.7f, 0.7f), Point2(0.7f, -0.7f), Point2(-0.7f, -0.7f)
        )
        return candidates.maxByOrNull { direction ->
            val length = hypot(direction.x, direction.y).coerceAtLeast(0.001f)
            val nx = direction.x / length
            val ny = direction.y / length
            var score = 0f
            for (shot in observation.projectiles) {
                val futureX = observation.playerPosition.x + nx * 90f
                val futureY = observation.playerPosition.y + ny * 90f
                val shotX = shot.position.x + shot.velocity.x * 0.5f
                val shotY = shot.position.y + shot.velocity.y * 0.5f
                score += hypot(futureX - shotX, futureY - shotY)
            }
            for (enemy in observation.enemies.filter { it.visible }) {
                val futureX = observation.playerPosition.x + nx * 90f
                val futureY = observation.playerPosition.y + ny * 90f
                score += hypot(futureX - enemy.position.x, futureY - enemy.position.y) * 0.12f
            }
            score
        }?.let { direction ->
            val length = hypot(direction.x, direction.y).coerceAtLeast(0.001f)
            Point2(direction.x / length, direction.y / length)
        }
    }

    private fun normalizedDirection(from: Point2, to: Point2): Point2 {
        val dx = to.x - from.x
        val dy = to.y - from.y
        val length = hypot(dx, dy).coerceAtLeast(0.001f)
        return Point2(dx / length, dy / length)
    }
}
