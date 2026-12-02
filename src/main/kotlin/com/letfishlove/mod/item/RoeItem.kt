package com.letfishlove.mod.item

import com.letfishlove.mod.LetFishLoveMod
import com.letfishlove.mod.block.ModBlocks
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.food.FoodProperties
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PlaceOnWaterBlockItem
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.material.Fluids
import net.neoforged.neoforge.registries.DeferredRegister

class RoeItem(block: Block) : PlaceOnWaterBlockItem(block, properties()) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY)
        val state = level.getBlockState(hit.blockPos)
        val stack = player.getItemInHand(hand)
        val onWater = state.fluidState.`is`(Fluids.WATER) && level.getBlockState(hit.blockPos.above()).isAir
        if (onWater) {
            return super.use(level, player, hand)
        }
        val food = stack.getFoodProperties(player)
        if (food != null && player.canEat(food.canAlwaysEat())) {
            player.startUsingItem(hand)
            return InteractionResultHolder.consume(stack)
        }
        return InteractionResultHolder.fail(stack)
    }

    companion object {
        private fun properties(): Item.Properties =
            Item.Properties().stacksTo(16).food(FoodProperties.Builder().nutrition(1).build())
    }
}

object ModItems {
    val ITEMS: DeferredRegister.Items = DeferredRegister.createItems(LetFishLoveMod.MOD_ID)

    val COD_ROE = ITEMS.register("cod_roe") { -> RoeItem(ModBlocks.COD_ROE.get()) }
    val PUFFERFISH_ROE = ITEMS.register("pufferfish_roe") { -> RoeItem(ModBlocks.PUFFERFISH_ROE.get()) }
    val SALMON_ROE = ITEMS.register("salmon_roe") { -> RoeItem(ModBlocks.SALMON_ROE.get()) }
    val TROPICAL_FISH_ROE = ITEMS.register("tropical_fish_roe") { -> RoeItem(ModBlocks.TROPICAL_FISH_ROE.get()) }

    val ALL = listOf(COD_ROE, PUFFERFISH_ROE, SALMON_ROE, TROPICAL_FISH_ROE)
}
