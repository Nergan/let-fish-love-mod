package com.letfishlove.mod.attach

import com.letfishlove.mod.LetFishLoveMod
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.entity.animal.WaterAnimal
import net.neoforged.neoforge.attachment.AttachmentType
import net.neoforged.neoforge.attachment.IAttachmentHolder
import net.neoforged.neoforge.attachment.IAttachmentSerializer
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.registries.NeoForgeRegistries
import java.util.UUID
import java.util.function.Supplier

class FishLove {
    var inLove: Int = 0
    var loveCause: UUID? = null
    var pregnant: Boolean = false
    var cooldown: Int = 0

    val isInLove: Boolean
        get() = inLove > 0

    fun canFallInLove(): Boolean = inLove <= 0 && !pregnant && cooldown == 0

    fun save(): CompoundTag {
        val tag = CompoundTag()
        tag.putInt("inLove", inLove)
        loveCause?.let { tag.putUUID("LoveCause", it) }
        tag.putBoolean("isPregnant", pregnant)
        tag.putInt("canLoveCooldown", cooldown)
        return tag
    }

    companion object {
        fun load(tag: CompoundTag): FishLove {
            val data = FishLove()
            data.inLove = tag.getInt("inLove")
            data.loveCause = if (tag.hasUUID("LoveCause")) tag.getUUID("LoveCause") else null
            data.pregnant = tag.getBoolean("isPregnant")
            data.cooldown = tag.getInt("canLoveCooldown")
            return data
        }

        fun of(fish: WaterAnimal): FishLove = fish.getData(ModAttachments.FISH_LOVE)
    }
}

object ModAttachments {
    val ATTACHMENT_TYPES: DeferredRegister<AttachmentType<*>> =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LetFishLoveMod.MOD_ID)

    val FISH_LOVE: Supplier<AttachmentType<FishLove>> = ATTACHMENT_TYPES.register(
        "fish_love",
        Supplier {
            AttachmentType.builder(::FishLove)
                .serialize(object : IAttachmentSerializer<CompoundTag, FishLove> {
                    override fun read(
                        holder: IAttachmentHolder,
                        tag: CompoundTag,
                        provider: HolderLookup.Provider,
                    ): FishLove = FishLove.load(tag)

                    override fun write(attachment: FishLove, provider: HolderLookup.Provider): CompoundTag =
                        attachment.save()
                })
                .build()
        },
    )
}
