@file:JvmName("HexthingsAbstractions")

package io.github.real_septicake.hexthings

import io.github.real_septicake.hexthings.registry.HexthingsRegistrar

fun initRegistries(vararg registries: HexthingsRegistrar<*>) {
    for (registry in registries) {
        initRegistry(registry)
    }
}

fun <T : Any> initRegistry(registrar: HexthingsRegistrar<T>) =
    HexthingsBindings.registries.register(registrar)
