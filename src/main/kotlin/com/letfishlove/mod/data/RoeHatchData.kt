package com.letfishlove.mod.data

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import net.minecraft.world.level.Level
import net.minecraft.core.BlockPos
import java.util.concurrent.ConcurrentHashMap

data class RoeData(
    val minAmount: Int,
    val maxAmount: Int,
    val minDuration: Int,
    val maxDuration: Int,
)

object RoeHatchData {
    private val fallback = RoeData(2, 4, 3600, 12000)

    @Volatile
    private var values: Map<ResourceLocation, RoeData> = emptyMap()

    fun replace(next: Map<ResourceLocation, RoeData>) {
        values = next
    }

    fun of(id: ResourceLocation): RoeData = values[id] ?: fallback
}

class RoeHatchReload : SimpleJsonResourceReloadListener(GsonBuilder().create(), "roe_hatch_data") {
    override fun apply(
        objects: Map<ResourceLocation, JsonElement>,
        manager: ResourceManager,
        profiler: ProfilerFiller,
    ) {
        val next = LinkedHashMap<ResourceLocation, RoeData>()
        for (element in objects.values) {
            if (!element.isJsonObject) continue
            val obj = element.asJsonObject
            val name = obj.get("registry_name")?.asString ?: continue
            val id = ResourceLocation.tryParse(name) ?: continue
            next[id] = RoeData(
                minAmount = obj.int("minHatchAmount") ?: continue,
                maxAmount = obj.int("maxHatchAmount") ?: continue,
                minDuration = obj.int("minHatchDuration") ?: continue,
                maxDuration = obj.int("maxHatchDuration") ?: continue,
            )
        }
        RoeHatchData.replace(next)
    }
}

private fun com.google.gson.JsonObject.int(name: String): Int? {
    val value = get(name) ?: return null
    return if (value.isJsonPrimitive && value.asJsonPrimitive.isNumber) value.asInt else null
}

object RoeParents {
    private val packed = ConcurrentHashMap<String, Int>()

    fun remember(level: Level, pos: BlockPos, variant: Int) {
        packed[key(level, pos)] = variant
    }

    fun take(level: Level, pos: BlockPos): Int? = packed.remove(key(level, pos))

    fun forget(level: Level, pos: BlockPos) {
        packed.remove(key(level, pos))
    }

    private fun key(level: Level, pos: BlockPos): String =
        "${level.dimension().location()} ${pos.asLong()}"
}
