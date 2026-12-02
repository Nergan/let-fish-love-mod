package com.letfishlove.mod

import com.letfishlove.mod.attach.ModAttachments
import com.letfishlove.mod.block.ModBlocks
import com.letfishlove.mod.event.FishEvents
import com.letfishlove.mod.item.ModItems
import com.mojang.logging.LogUtils
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import org.slf4j.Logger

@Mod(LetFishLoveMod.MOD_ID)
class LetFishLoveMod(modBus: IEventBus, container: ModContainer) {
    init {
        LOGGER.info("Let Fish Love {} ({})", container.modInfo.version, MOD_ID)
        ModBlocks.BLOCKS.register(modBus)
        ModItems.ITEMS.register(modBus)
        ModAttachments.ATTACHMENT_TYPES.register(modBus)
        FishEvents.register(modBus)
    }

    companion object {
        const val MOD_ID = "letfishlove"
        val LOGGER: Logger = LogUtils.getLogger()
    }
}
