package io.github.real_septicake.hexthings.casting.iota

import at.petrak.hexcasting.api.casting.iota.BooleanIota
import at.petrak.hexcasting.api.casting.iota.DoubleIota
import at.petrak.hexcasting.api.casting.iota.GarbageIota
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.IotaType
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.iota.PatternIota
import at.petrak.hexcasting.api.casting.iota.Vec3Iota
import at.petrak.hexcasting.api.casting.math.HexDir
import at.petrak.hexcasting.api.casting.math.HexPattern
import at.petrak.hexcasting.api.utils.isOfTag
import com.mojang.brigadier.exceptions.CommandSyntaxException
import io.github.real_septicake.hexthings.HexthingsBindings
import io.github.real_septicake.hexthings.HexthingsTags
import net.minecraft.nbt.ByteArrayTag
import net.minecraft.nbt.ByteTag
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.LongArrayTag
import net.minecraft.nbt.NbtOps
import net.minecraft.nbt.StringTag
import net.minecraft.nbt.Tag
import net.minecraft.nbt.TagParser
import net.minecraft.resources.Identifier
import net.minecraft.world.phys.Vec3

object LegacyDictionary {
    private const val TYPE = "hexcasting:type"
    private const val DATA = "hexcasting:data"
    private const val DICTIONARY = "hexthings:dict"

    @JvmStatic
    fun isDictionary(envelope: CompoundTag) = envelope.getStringOr(TYPE, "") == DICTIONARY

    @JvmStatic
    fun decode(envelope: CompoundTag): DictIota? {
        if (!isDictionary(envelope)) return null
        return try {
            (Decoder().iota(envelope, 0) as? DictIota)
                ?.takeUnless { IotaType.isTooLargeToSerialize(listOf(it)) }
        } catch (_: CommandSyntaxException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private class Decoder {
        private var visited = 0

        fun iota(envelope: CompoundTag, depth: Int): Iota? {
            if (++visited >= IotaType.MAX_SERIALIZATION_TOTAL || depth >= IotaType.MAX_SERIALIZATION_DEPTH) return null
            val payload = envelope.get(DATA) ?: return null
            return when (envelope.getStringOr(TYPE, "")) {
                DICTIONARY -> dict(payload as? CompoundTag ?: return null, depth)
                "hexcasting:null" -> NullIota()
                "hexcasting:garbage" -> GarbageIota()
                "hexcasting:double" -> payload.asDouble().map(::DoubleIota).orElse(null)
                "hexcasting:boolean" -> (payload as? ByteTag)?.asBoolean()?.map(::BooleanIota)?.orElse(null)
                "hexcasting:vec3" -> vector(payload)?.let(::Vec3Iota)
                "hexcasting:pattern" -> pattern(payload as? CompoundTag ?: return null)
                "moreiotas:string" -> {
                    val value = payload as? StringTag ?: return null
                    val type = HexthingsBindings.iotaTypes().get(Identifier.parse("moreiotas:string"))
                        .orElse(null)?.value() ?: return null
                    val fields = CompoundTag()
                    fields.put("value", value)
                    type.codec().codec().parse(NbtOps.INSTANCE, fields).result().orElse(null)
                }
                "hexcasting:list" -> {
                    val source = payload as? ListTag ?: return null
                    val values = ArrayList<Iota>()
                    for (entry in source) values += iota(entry as? CompoundTag ?: return null, depth + 1) ?: return null
                    ListIota(values)
                }
                else -> null
            }
        }

        private fun dict(source: CompoundTag, depth: Int): DictIota? {
            if (source.size() > IotaType.MAX_SERIALIZATION_TOTAL / 2) return null
            val result = DictIota(LinkedHashMap(), HashMap())
            val registry = HexthingsBindings.iotaTypes()
            for (index in 0 until source.size()) {
                val entry = source.getCompound(index.toString()).orElse(null) ?: return null
                val text = entry.getString("key").orElse(null)?.takeIf { it.length <= 32767 } ?: return null
                val key = iota(TagParser.parseCompoundFully(text), depth + 1) ?: return null
                val value = iota(entry.getCompound("value").orElse(null) ?: return null, depth + 1) ?: return null
                val keyType = registry.getKey(key.type) ?: return null
                if (value is NullIota || isOfTag(registry, keyType, HexthingsTags.Iota.DICT_KEY_BLACKLIST)) continue
                if (result[key] != null) return null
                result[key] = value
            }
            return result
        }
    }

    private fun vector(payload: Tag): Vec3? = when (payload) {
        is LongArrayTag -> payload.asLongArray.takeIf { it.size == 3 }
            ?.let { Vec3(Double.fromBits(it[0]), Double.fromBits(it[1]), Double.fromBits(it[2])) }
        is CompoundTag -> {
            val x = payload.getDouble("x").orElse(null)
            val y = payload.getDouble("y").orElse(null)
            val z = payload.getDouble("z").orElse(null)
            if (x != null && y != null && z != null) Vec3(x, y, z) else null
        }
        else -> null
    }

    private fun pattern(payload: CompoundTag): PatternIota? {
        val start = payload.getIntOr("start_dir", -1)
        val direction = HexDir.entries.getOrNull(start) ?: return null
        val angles = (payload.get("angles") as? ByteArrayTag)?.asByteArray ?: return null
        if (angles.size > IotaType.MAX_SERIALIZATION_TOTAL) return null
        val signature = buildString {
            for (angle in angles) append("wedsaq".getOrNull(angle.toInt()) ?: return null)
        }
        return PatternIota(HexPattern.fromAngleString(signature, direction, false))
    }
}
