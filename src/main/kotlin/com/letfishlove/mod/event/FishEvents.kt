package com.letfishlove.mod.event

import com.letfishlove.mod.LetFishLoveMod
import com.letfishlove.mod.attach.FishLove
import com.letfishlove.mod.data.RoeHatchReload
import com.letfishlove.mod.entity.FishBreedGoal
import com.letfishlove.mod.entity.FishHearts
import com.letfishlove.mod.entity.FishKinds
import com.letfishlove.mod.entity.FishLayRoeGoal
import com.letfishlove.mod.item.ModItems
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.ai.goal.TemptGoal
import net.minecraft.world.entity.animal.WaterAnimal
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Items
import net.minecraft.world.item.crafting.Ingredient
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.AddReloadListenerEvent
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.tick.EntityTickEvent
import java.util.Collections
import java.util.WeakHashMap

object FishEvents {
    private val goalsReady: MutableSet<WaterAnimal> =
        Collections.newSetFromMap(WeakHashMap())

    fun register(modBus: IEventBus) {
        modBus.addListener(::creativeTab)
        val game = NeoForge.EVENT_BUS
        game.addListener(::reload)
        game.addListener(::interact)
        game.addListener(::tick)
        game.addListener(::join)
    }

    private fun creativeTab(event: BuildCreativeModeTabContentsEvent) {
        if (event.tabKey != CreativeModeTabs.NATURAL_BLOCKS) return
        var cursor = Items.FROGSPAWN.defaultInstance
        for (item in ModItems.ALL) {
            val stack = item.get().defaultInstance
            event.insertAfter(cursor, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS)
            cursor = stack
        }
    }

    private fun reload(event: AddReloadListenerEvent) {
        event.addListener(RoeHatchReload())
    }

    private fun interact(event: PlayerInteractEvent.EntityInteract) {
        val fish = event.target as? WaterAnimal ?: return
        if (!FishKinds.isBreedable(fish)) return
        val food = FishKinds.foodTag(fish.type) ?: return
        val player = event.entity
        val stack = player.getItemInHand(event.hand)
        if (!stack.`is`(food)) return
        val level = event.level
        if (level.isClientSide) {
            event.cancellationResult = InteractionResult.SUCCESS
            event.isCanceled = true
            return
        }
        val data = FishLove.of(fish)
        if (!data.canFallInLove()) return
        data.inLove = 600
        data.loveCause = player.uuid
        if (!player.abilities.instabuild) stack.shrink(1)
        FishHearts.show(fish)
        event.cancellationResult = InteractionResult.sidedSuccess(false)
        event.isCanceled = true
        LetFishLoveMod.LOGGER.debug("Fed {} so it can breed", fish.type)
    }

    private fun tick(event: EntityTickEvent.Post) {
        val fish = event.entity as? WaterAnimal ?: return
        if (fish.level().isClientSide || !FishKinds.isBreedable(fish)) return
        val data = FishLove.of(fish)
        if (data.cooldown > 0) data.cooldown--
        if (data.inLove > 0) {
            data.inLove--
            if (data.inLove == 0) data.loveCause = null
        }
    }

    private fun join(event: EntityJoinLevelEvent) {
        val fish = event.entity as? WaterAnimal ?: return
        if (event.level.isClientSide || !FishKinds.isBreedable(fish)) return
        synchronized(goalsReady) {
            if (!goalsReady.add(fish)) return
        }
        val food = FishKinds.foodTag(fish.type) ?: return
        fish.goalSelector.addGoal(0, TemptGoal(fish, 1.2, Ingredient.of(food), false))
        fish.goalSelector.addGoal(0, FishBreedGoal(fish, 1.0))
        fish.goalSelector.addGoal(0, FishLayRoeGoal(fish))
    }
}
