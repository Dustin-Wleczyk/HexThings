package io.github.real_septicake.hexthings.casting.iota

import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.*
import at.petrak.hexcasting.api.utils.isOfTag
import io.github.real_septicake.hexthings.HexthingsBindings
import com.mojang.serialization.Codec
import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import io.github.real_septicake.hexthings.HexthingsTags
import net.minecraft.ChatFormatting
import net.minecraft.nbt.*
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.codec.StreamCodec
import net.minecraft.resources.RegistryOps
import net.minecraft.server.level.ServerLevel
import kotlin.math.max

/** Original mutable dictionary and reference equality; native codecs replace legacy NBT APIs. */
class DictIota(val map: HashMap<String,Iota>, val deserial: MutableMap<String,Iota>) : Iota({ TYPE }) {
    var depth = map.values.maxOfOrNull { it.depth() } ?: 0
    override fun isTruthy(env: CastingEnvironment?) = map.isNotEmpty()
    override fun toleratesOther(that: Iota?) = that is DictIota && map === that.map
    override fun hashCode() = System.identityHashCode(map)
    override fun subIotas(): MutableIterable<Iota> = (map.values + deserial.values).toMutableList()
    override fun size() = map.size * 2
    override fun display(): Component {
        val text=Component.literal("{").withStyle(ChatFormatting.DARK_AQUA)
        map.entries.forEachIndexed { idx,e ->
            text.append(deserial[e.key]?.display() ?: Component.literal(e.key))
                .append(Component.literal(" : ").withStyle(ChatFormatting.DARK_AQUA)).append(e.value.display())
            if(idx<map.size-1)text.append(Component.literal(", ").withStyle(ChatFormatting.DARK_AQUA))
        }
        return text.append("}")
    }
    operator fun get(key:Iota) = map[keyString(key)]
    operator fun set(key:Iota,value:Iota) {
        val serial=keyString(key);map[serial]=value;deserial[serial]=key;depth=max(depth,value.depth())
    }
    fun serialize(): Tag = TYPE.codec().codec().encodeStart(NbtOps.INSTANCE,this).orThrow
    companion object {
        fun keyString(key:Iota):String = IotaType.TYPED_CODEC.encodeStart(NbtOps.INSTANCE,key).orThrow.toString()
        val NULL_SERIAL by lazy { keyString(NullIota()) }
        private fun restored(values:Map<String,Iota>, keys:Map<String,Iota>, order:List<String>):DictIota {
            val kept=LinkedHashMap<String,Iota>();val decoded=HashMap<String,Iota>()
            val registry = HexthingsBindings.iotaTypes()
            for (serial in order.asSequence().filter(values::containsKey).plus(values.keys).distinct()) {
                val value = values.getValue(serial)
                val key=keys[serial]
                if(key!=null && value !is NullIota && !isOfTag(registry,registry.getKey(key.type)!!,HexthingsTags.Iota.DICT_KEY_BLACKLIST)) {
                    kept[serial]=value;decoded[serial]=key
                }
            }
            return DictIota(kept,decoded)
        }
        val TYPE:IotaType<DictIota> = object:IotaType<DictIota>() {
            private val entries=Codec.unboundedMap(Codec.STRING,IotaType.TYPED_CODEC)
            private val data:MapCodec<DictIota> = RecordCodecBuilder.mapCodec { i ->
                i.group(entries.fieldOf("values").forGetter { d:DictIota -> d.map },
                    entries.fieldOf("keys").forGetter { d:DictIota -> d.deserial.filterKeys(d.map::containsKey) },
                    Codec.STRING.listOf().optionalFieldOf("order", emptyList()).forGetter { d:DictIota -> d.map.keys.toList() }
                ).apply(i,::restored)
            }
            override fun codec()=data
            override fun streamCodec():StreamCodec<RegistryFriendlyByteBuf,DictIota> = object:StreamCodec<RegistryFriendlyByteBuf,DictIota> {
                override fun encode(buf:RegistryFriendlyByteBuf,value:DictIota) {
                    buf.writeVarInt(value.map.size)
                    value.map.forEach { (serial,iota) ->
                        buf.writeUtf(serial);IotaType.TYPED_STREAM_CODEC.encode(buf,value.deserial.getValue(serial));IotaType.TYPED_STREAM_CODEC.encode(buf,iota)
                    }
                }
                override fun decode(buf:RegistryFriendlyByteBuf):DictIota {
                    val count=buf.readVarInt();require(count in 0..1024) { "dictionary entry count" }
                    val values=LinkedHashMap<String,Iota>();val keys=HashMap<String,Iota>()
                    repeat(count) { val key=buf.readUtf();keys[key]=IotaType.TYPED_STREAM_CODEC.decode(buf);values[key]=IotaType.TYPED_STREAM_CODEC.decode(buf) }
                    return restored(values,keys,emptyList())
                }
            }
            override fun color()=0x1bd6cf
        }
        fun deserialize(tag:Tag,world:ServerLevel):DictIota = TYPE.codec().codec().parse(RegistryOps.create(NbtOps.INSTANCE,world.registryAccess()),tag).orThrow
        fun display(tag:CompoundTag):Component = TYPE.codec().codec().parse(NbtOps.INSTANCE,tag).orThrow.display()
    }
}
