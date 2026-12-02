package com.letfishlove.mod.entity

import com.letfishlove.mod.LetFishLoveMod
import com.letfishlove.mod.attach.FishLove
import com.letfishlove.mod.block.RoeBlock
import com.letfishlove.mod.data.RoeParents
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal
import net.minecraft.world.entity.animal.TropicalFish
import net.minecraft.world.entity.animal.WaterAnimal
import net.minecraft.world.item.Item
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.material.Fluids
import java.util.EnumSet

class FishLayRoeGoal(private val fish: WaterAnimal) : MoveToBlockGoal(fish, 0.8, 10, 5) {
    init {
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP))
    }

    override fun canUse(): Boolean = FishLove.of(fish).pregnant && super.canUse()

    override fun canContinueToUse(): Boolean =
        !fish.navigation.isDone && FishLove.of(fish).pregnant && super.canContinueToUse()

    override fun acceptedDistance(): Double = 0.0

    override fun isValidTarget(level: LevelReader, pos: BlockPos): Boolean =
        level.getBlockState(pos.above()).isAir && level.getFluidState(pos).`is`(Fluids.WATER)

    override fun stop() {
        val water = moveToTarget
        val level = fish.level()
        if (level is ServerLevel && FishLove.of(fish).pregnant && isValidTarget(level, water)) {
            if (fish.distanceToSqr(water.center) <= 16.0) {
                lay(level, water.above())
                FishLove.of(fish).pregnant = false
            }
        }
        super.stop()
    }

    private fun lay(level: ServerLevel, pos: BlockPos) {
        val blocks = roeBlocks(level)
        if (blocks.isEmpty()) return
        val index = if (blocks.size == 1) 0 else level.random.nextInt(blocks.size)
        val roe = blocks[index]
        val parent = fish
        if (parent is TropicalFish) {
            RoeParents.remember(level, pos, TropicalPatterns.packedId(parent))
        }
        level.setBlockAndUpdate(pos, roe.defaultBlockState())
    }

    private fun roeBlocks(level: ServerLevel): List<RoeBlock> {
        val tag = FishKinds.roeTag(fish.type) ?: return emptyList()
        val registry = level.registryAccess().registryOrThrow(Registries.BLOCK)
        val holders = registry.getTag(tag).orElse(null) ?: return emptyList()
        return holders.map { it.value() }.filterIsInstance<RoeBlock>()
    }
}

object FishKinds {
    val BREEDABLE: TagKey<EntityType<*>> = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath(LetFishLoveMod.MOD_ID, "breedable_fish"),
    )

    fun isBreedable(fish: WaterAnimal): Boolean = fish.type.`is`(BREEDABLE)

    fun foodTag(type: EntityType<*>): TagKey<Item>? = tag(type, Registries.ITEM, "fish_food")

    fun roeTag(type: EntityType<*>): TagKey<Block>? = tag(type, Registries.BLOCK, "fish_roe")

    private fun <T> tag(
        type: EntityType<*>,
        registry: net.minecraft.resources.ResourceKey<net.minecraft.core.Registry<T>>,
        folder: String,
    ): TagKey<T>? {
        val id = BuiltInRegistries.ENTITY_TYPE.getKey(type) ?: return null
        return TagKey.create(
            registry,
            ResourceLocation.fromNamespaceAndPath(LetFishLoveMod.MOD_ID, "$folder/${id.namespace}/${id.path}"),
        )
    }
}

object TropicalPatterns {
    fun packedId(fish: TropicalFish): Int {
        val pattern = fish.variant.packedId and 0xFFFF
        val base = fish.baseColor.id and 0xFF
        val accent = fish.patternColor.id and 0xFF
        return pattern or (base shl 16) or (accent shl 24)
    }
}
