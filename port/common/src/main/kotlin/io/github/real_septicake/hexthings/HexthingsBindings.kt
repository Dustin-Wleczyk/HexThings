package io.github.real_septicake.hexthings

import at.petrak.hexcasting.api.casting.eval.sideeffects.EvalSound
import at.petrak.hexcasting.api.casting.eval.vm.CastingImage
import at.petrak.hexcasting.api.casting.eval.vm.ImageComponentType
import at.petrak.hexcasting.api.casting.iota.IotaType
import io.github.real_septicake.hexthings.registry.HexthingsRegistrar
import net.minecraft.core.Registry
import net.minecraft.resources.Identifier

/** Values supplied by the loader entrypoint. Holders are resolved only when used. */
object HexthingsBindings {
    const val MOD_ID = "hexthings"

    fun id(path: String): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, path)

    interface RegistryRegistration {
        fun <T : Any> register(registrar: HexthingsRegistrar<T>)
    }

    lateinit var registries: RegistryRegistration
    lateinit var dispatchClient: (HexthingsRegistrar<*>) -> Unit
    lateinit var iotaTypes: () -> Registry<IotaType<*>>
    lateinit var nullIotaType: () -> IotaType<*>
    lateinit var previousImage: () -> ImageComponentType<CastingImage>
    lateinit var depth: () -> ImageComponentType<Int>
    lateinit var normalSound: () -> EvalSound
    lateinit var thothSound: () -> EvalSound
}
