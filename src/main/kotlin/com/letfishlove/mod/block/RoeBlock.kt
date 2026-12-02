package com.letfishlove.mod.block

import com.letfishlove.mod.LetFishLoveMod
import com.letfishlove.mod.data.RoeHatchData
import com.letfishlove.mod.data.RoeParents
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.animal.TropicalFish
import net.minecraft.world.entity.animal.WaterAnimal
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import net.neoforged.fml.loading.FMLEnvironment

class RoeBlock(
    private val fishType: EntityType<*>,
    properties: Properties,
) : Block(properties) {
    override fun getShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext,
    ): VoxelShape = SHAPE

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean =
        mayPlaceOn(level, pos.below())

    override fun onPlace(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        oldState: BlockState,
        movedByPiston: Boolean,
    ) {
        level.scheduleTick(pos, this, hatchDelay(level.random))
    }

    override fun updateShape(
        state: BlockState,
        direction: Direction,
        neighborState: BlockState,
        level: LevelAccessor,
        pos: BlockPos,
        neighborPos: BlockPos,
    ): BlockState {
        if (!canSurvive(state, level, pos)) {
            (level as? Level)?.let { RoeParents.forget(it, pos) }
            return Blocks.AIR.defaultBlockState()
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos)
    }

    override fun tick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        if (!canSurvive(state, level, pos)) {
            destroyRoe(level, pos)
        } else {
            hatch(level, pos, random)
        }
    }

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (entity.type == EntityType.FALLING_BLOCK) {
            destroyRoe(level, pos)
        }
    }

    private fun hatchDelay(random: RandomSource): Int {
        if (!FMLEnvironment.production) {
            return random.nextInt(36, 120)
        }
        val data = RoeHatchData.of(BuiltInRegistries.BLOCK.getKey(this))
        return exclusive(random, data.minDuration, data.maxDuration)
    }

    private fun hatch(level: ServerLevel, pos: BlockPos, random: RandomSource) {
        val packed = RoeParents.take(level, pos)
        destroyRoe(level, pos)
        level.playSound(null, pos, SoundEvents.FROGSPAWN_HATCH, SoundSource.BLOCKS, 1.0f, 1.0f)
        spawnFish(level, pos, random, packed)
    }

    private fun spawnFish(level: ServerLevel, pos: BlockPos, random: RandomSource, packed: Int?) {
        val data = RoeHatchData.of(BuiltInRegistries.BLOCK.getKey(this))
        val count = exclusive(random, data.minAmount, data.maxAmount)
        repeat(count) {
            val created = fishType.create(level) as? WaterAnimal ?: return@repeat
            val x = pos.x + offset(random)
            val z = pos.z + offset(random)
            created.moveTo(x, pos.y - 0.5, z, random.nextInt(1, 361).toFloat(), 0.0f)
            created.setPersistenceRequired()
            paint(created, random, packed)
            level.addFreshEntity(created)
        }
    }

    private fun paint(fish: WaterAnimal, random: RandomSource, packed: Int?) {
        if (fish !is TropicalFish) return
        val chosen = packed ?: net.minecraft.Util.getRandom(TropicalFish.COMMON_VARIANTS, random).packedId
        val tag = CompoundTag()
        tag.putInt("BucketVariantTag", chosen)
        fish.loadFromBucketTag(tag)
    }

    private fun offset(random: RandomSource): Double {
        val half = fishType.dimensions.width / 2.0
        val upper = (1.0 - half).coerceAtLeast(half)
        return Mth.clamp(random.nextDouble(), half, upper)
    }

    private fun destroyRoe(level: Level, pos: BlockPos) {
        RoeParents.forget(level, pos)
        level.destroyBlock(pos, false)
    }

    companion object {
        private val SHAPE: VoxelShape = Block.box(0.0, 0.0, 0.0, 16.0, 1.5, 16.0)

        private fun mayPlaceOn(level: BlockGetter, pos: BlockPos): Boolean {
            val below = level.getFluidState(pos)
            val here = level.getFluidState(pos.above())
            return below.type == Fluids.WATER && here.type == Fluids.EMPTY
        }

        private fun exclusive(random: RandomSource, min: Int, max: Int): Int {
            if (max <= min) return min.coerceAtLeast(0)
            return random.nextInt(min, max)
        }
    }
}

object ModBlocks {
    val BLOCKS = net.neoforged.neoforge.registries.DeferredRegister.createBlocks(LetFishLoveMod.MOD_ID)

    val COD_ROE = BLOCKS.register("cod_roe_block") { -> RoeBlock(EntityType.COD, roeProperties()) }
    val PUFFERFISH_ROE = BLOCKS.register("pufferfish_roe_block") { -> RoeBlock(EntityType.PUFFERFISH, roeProperties()) }
    val SALMON_ROE = BLOCKS.register("salmon_roe_block") { -> RoeBlock(EntityType.SALMON, roeProperties()) }
    val TROPICAL_FISH_ROE = BLOCKS.register("tropical_fish_roe_block") { ->
        RoeBlock(EntityType.TROPICAL_FISH, roeProperties())
    }

    private fun roeProperties() =
        net.minecraft.world.level.block.state.BlockBehaviour.Properties
            .ofFullCopy(Blocks.FROGSPAWN)
            .requiresCorrectToolForDrops()
}
