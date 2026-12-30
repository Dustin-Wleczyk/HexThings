package io.github.real_septicake.hexthings

import at.petrak.hexcasting.common.lib.hex.HexEvalSounds
import at.petrak.hexcasting.common.lib.hex.HexIotaTypes
import dev.architectury.platform.Platform
import io.github.real_septicake.hexthings.registry.HexthingsRegistrar
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.neoforge.registries.DeferredRegister
import net.neoforged.neoforge.common.NeoForge

@Mod(Hexthings.MODID)
class HexthingsNeoForge(bus: IEventBus) {
    init {
        Hexthings.modBus = bus
        HexthingsBindings.registries = object : HexthingsBindings.RegistryRegistration {
            override fun <T : Any> register(registrar: HexthingsRegistrar<T>) {
                val deferred = DeferredRegister.create(registrar.registryKey, Hexthings.MODID)
                registrar.init { id, value -> deferred.register(id.path) { -> value } }
                deferred.register(Hexthings.modBus)
            }
        }
        HexthingsBindings.dispatchClient = { registrar ->
            if (Platform.getEnv() == Dist.CLIENT) {
                registrar.initClient()
            }
        }
        HexthingsBindings.iotaTypes = { HexIotaTypes.REGISTRY }
        HexthingsBindings.nullIotaType = { HexIotaTypes.NULL.get() }
        HexthingsBindings.previousImage = { HexthingsImageComponents.PREVIOUS.get() }
        HexthingsBindings.depth = { HexthingsImageComponents.DEPTH.get() }
        HexthingsBindings.normalSound = { HexEvalSounds.NORMAL_EXECUTE.get() }
        HexthingsBindings.thothSound = { HexEvalSounds.THOTH.get() }
        Hexthings.init()
        HexthingsImageComponents.register(bus)
        NeoForge.EVENT_BUS.addListener(DictionaryImportCommand::register)
    }
}
