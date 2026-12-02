package com.letfishlove.mod.entity

import com.letfishlove.mod.attach.FishLove
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.stats.Stats
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.ai.targeting.TargetingConditions
import net.minecraft.world.entity.animal.WaterAnimal
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.GameRules
import net.minecraft.world.level.Level
import java.util.EnumSet

class FishBreedGoal(
    private val fish: WaterAnimal,
    private val speed: Double,
) : Goal() {
    private val partnerClass = fish.javaClass
    private var partner: WaterAnimal? = null
    private var loveTime = 0

    init {
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK))
    }

    override fun canUse(): Boolean {
        val data = FishLove.of(fish)
        if (!data.isInLove || data.pregnant) return false
        partner = findPartner()
        return partner != null
    }

    override fun canContinueToUse(): Boolean {
        val other = partner ?: return false
        return other.isAlive && FishLove.of(other).isInLove && loveTime < 100
    }

    override fun stop() {
        partner = null
        loveTime = 0
    }

    override fun tick() {
        val other = partner ?: return
        fish.lookControl.setLookAt(other, 10.0f, fish.maxHeadXRot.toFloat())
        fish.navigation.moveTo(other, speed)
        loveTime++
        if (loveTime >= adjustedTickDelay(100) && fish.distanceToSqr(other) < 9.0) {
            breed()
        }
    }

    private fun findPartner(): WaterAnimal? {
        val level = fish.level()
        val list = level.getNearbyEntities(
            partnerClass,
            PARTNER_TARGETING,
            fish,
            fish.boundingBox.inflate(8.0),
        )
        var best: WaterAnimal? = null
        var bestDistance = Double.MAX_VALUE
        for (other in list) {
            if (!canMate(fish, other)) continue
            val distance = fish.distanceToSqr(other)
            if (distance < bestDistance) {
                best = other
                bestDistance = distance
            }
        }
        return best
    }

    private fun breed() {
        val other = partner ?: return
        val level = fish.level() as? ServerLevel ?: return
        val cause = loveCause(level, fish) ?: loveCause(level, other)
        cause?.awardStat(Stats.ANIMALS_BRED)
        val first = FishLove.of(fish)
        val second = FishLove.of(other)
        first.inLove = 0
        second.inLove = 0
        first.loveCause = null
        second.loveCause = null
        first.cooldown = 6000
        second.cooldown = 6000
        first.pregnant = true
        level.broadcastEntityEvent(fish, 18)
        FishHearts.show(fish)
        if (level.gameRules.getBoolean(GameRules.RULE_DOMOBLOOT)) {
            level.addFreshEntity(ExperienceOrb(level, fish.x, fish.y, fish.z, fish.random.nextInt(7) + 1))
        }
    }

    companion object {
        private val PARTNER_TARGETING: TargetingConditions =
            TargetingConditions.forNonCombat().range(8.0).ignoreLineOfSight()

        fun canMate(first: WaterAnimal, second: WaterAnimal): Boolean {
            if (second === first || second.javaClass != first.javaClass) return false
            return FishLove.of(first).isInLove && FishLove.of(second).isInLove
        }

        private fun loveCause(level: Level, fish: WaterAnimal): ServerPlayer? {
            val id = FishLove.of(fish).loveCause ?: return null
            return level.getPlayerByUUID(id) as? ServerPlayer
        }
    }
}

object FishHearts {
    fun show(fish: WaterAnimal) {
        val level = fish.level() as? ServerLevel ?: return
        val random = fish.random
        repeat(7) {
            level.sendParticles(
                net.minecraft.core.particles.ParticleTypes.HEART,
                fish.getRandomX(1.0),
                fish.randomY + 0.5,
                fish.getRandomZ(1.0),
                0,
                random.nextGaussian() * 0.02,
                random.nextGaussian() * 0.02,
                random.nextGaussian() * 0.02,
                1.0,
            )
        }
    }
}
