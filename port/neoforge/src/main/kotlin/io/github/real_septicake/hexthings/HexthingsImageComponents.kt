package io.github.real_septicake.hexthings
import at.petrak.hexcasting.api.HexRegistries
import at.petrak.hexcasting.api.casting.eval.vm.*
import com.mojang.serialization.Codec
import net.minecraft.network.codec.ByteBufCodecs
import net.neoforged.bus.api.IEventBus
import net.neoforged.neoforge.registries.DeferredRegister
object HexthingsImageComponents {
    private val register=DeferredRegister.create(HexRegistries.IMAGE_COMPONENT,Hexthings.MODID)
    @JvmField val PREVIOUS=register.register("previous_image") { -> ImageComponentType(CastingImage.CODEC,CastingImage.STREAM_CODEC,false) }
    @JvmField val DEPTH=register.register("introjection_depth") { -> ImageComponentType(Codec.INT,ByteBufCodecs.VAR_INT,false) }
    fun register(bus:IEventBus) = register.register(bus)
}
