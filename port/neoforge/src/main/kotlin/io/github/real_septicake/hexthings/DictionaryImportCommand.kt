package io.github.real_septicake.hexthings

import at.petrak.hexcasting.common.items.storage.ItemFocus
import at.petrak.hexcasting.common.lib.HexItems
import at.petrak.hexcasting.common.lib.HexDataComponents
import com.google.gson.JsonParser
import com.google.gson.JsonParseException
import com.mojang.serialization.JsonOps
import io.github.real_septicake.hexthings.casting.iota.LegacyDictionary
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.util.Unit
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.neoforged.neoforge.event.RegisterCommandsEvent

internal object DictionaryImportCommand {
    fun register(event: RegisterCommandsEvent) {
        event.dispatcher.register(Commands.literal("hexthings").then(
            Commands.literal("import_dictionary").executes { context ->
                val source = context.source
                val player = source.playerOrException
                val stack = player.mainHandItem
                val custom = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()
                if (stack.`is`(HexItems.SPELLBOOK.get())) {
                    return@executes importSpellbook(source, stack, custom)
                }
                val data = custom?.getCompound("data")?.orElse(null)
                if (!stack.`is`(HexItems.FOCUS.get()) || data == null || !LegacyDictionary.isDictionary(data)) {
                    source.sendFailure(Component.literal("Hold a historical dictionary focus or spellbook in your main hand."))
                    return@executes 0
                }
                if (stack.has(HexDataComponents.IOTA_HOLDER_IOTA.get())) {
                    source.sendFailure(Component.literal("This focus already has stored data."))
                    return@executes 0
                }
                val dictionary = LegacyDictionary.decode(data)
                if (dictionary == null) {
                    source.sendFailure(Component.literal("The dictionary contains unsupported or oversized historical data. The focus was kept intact."))
                    return@executes 0
                }
                stack.set(HexDataComponents.IOTA_HOLDER_IOTA.get(), dictionary)
                if (custom.getBooleanOr("sealed", false)) stack.set(HexDataComponents.SEALED_IOTA_HOLDER.get(), Unit.INSTANCE)
                val variant = custom.getIntOr("variant", -1)
                if (variant in 0 until ItemFocus.NUM_VARIANTS && !stack.has(HexDataComponents.ITEM_VARIANT.get())) {
                    stack.set(HexDataComponents.ITEM_VARIANT.get(), variant)
                }
                custom.remove("data")
                custom.remove("sealed")
                if (variant in 0 until ItemFocus.NUM_VARIANTS) custom.remove("variant")
                CustomData.set(DataComponents.CUSTOM_DATA, stack, custom)
                source.sendSuccess({ Component.literal("Imported the historical HexThings dictionary.") }, false)
                1
            },
        ))
    }

    private fun importSpellbook(source: CommandSourceStack, stack: ItemStack, custom: CompoundTag?): Int {
        val pages = custom?.getCompound("pages")?.orElse(null)
        val pageComponent = HexDataComponents.SPELLBOOK_PAGES.get()
        val current = stack.getOrDefault(pageComponent, emptyMap()).toMutableMap()
        val imported = pages?.keySet()?.mapNotNull { key ->
            if (key in current || key.toIntOrNull()?.toString() != key) return@mapNotNull null
            val data = pages.getCompound(key).orElse(null) ?: return@mapNotNull null
            LegacyDictionary.decode(data)?.let { key to it }
        }.orEmpty()
        if (custom == null || pages == null || imported.isEmpty()) {
            source.sendFailure(Component.literal("This spellbook has no historical dictionary pages available to import."))
            return 0
        }

        val namesComponent = HexDataComponents.SPELLBOOK_PAGE_NAMES.get()
        val sealsComponent = HexDataComponents.SPELLBOOK_PAGE_SEALS.get()
        val names = stack.getOrDefault(namesComponent, emptyMap()).toMutableMap()
        val seals = stack.getOrDefault(sealsComponent, emptyMap()).toMutableMap()
        val oldNames = custom.getCompound("page_names").orElse(null)
        val oldSeals = custom.getCompound("sealed_pages").orElse(null)
        for ((key, dictionary) in imported) {
            current[key] = dictionary
            pages.remove(key)
            if (key !in seals) oldSeals?.getBoolean(key)?.ifPresent { sealed ->
                seals[key] = sealed
                oldSeals.remove(key)
            }
            if (key !in names) oldNames?.getString(key)?.orElse(null)?.let(::readName)?.let { name ->
                names[key] = name
                oldNames.remove(key)
            }
        }
        if (pages.isEmpty) custom.remove("pages")
        if (oldNames?.isEmpty == true) custom.remove("page_names")
        if (oldSeals?.isEmpty == true) custom.remove("sealed_pages")
        stack.set(pageComponent, current)
        if (names.isNotEmpty()) stack.set(namesComponent, names)
        if (seals.isNotEmpty()) stack.set(sealsComponent, seals)

        val selectedComponent = HexDataComponents.SELECTED_SPELLBOOK_PAGE.get()
        val legacyPage = custom.getIntOr("page_idx", 1).takeUnless { it == 0 } ?: 1
        if (!stack.has(selectedComponent) && imported.any { (key, _) -> key == legacyPage.toString() }) {
            stack.set(selectedComponent, legacyPage)
            custom.remove("page_idx")
            if (!stack.has(DataComponents.CUSTOM_NAME)) {
                names[legacyPage.toString()]?.let { stack.set(DataComponents.CUSTOM_NAME, it) }
            }
        }
        val variant = custom.getIntOr("variant", -1)
        if (variant in 0 until ItemFocus.NUM_VARIANTS && !stack.has(HexDataComponents.ITEM_VARIANT.get())) {
            stack.set(HexDataComponents.ITEM_VARIANT.get(), variant)
            custom.remove("variant")
        }
        CustomData.set(DataComponents.CUSTOM_DATA, stack, custom)
        source.sendSuccess({ Component.literal("Imported ${imported.size} historical HexThings dictionary page(s).") }, false)
        return imported.size
    }

    private fun readName(text: String): Component? = try {
        ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(text)).result().orElse(null)
    } catch (_: JsonParseException) {
        null
    }
}
