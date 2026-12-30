package io.github.real_septicake.hexthings;

import at.petrak.hexcasting.api.casting.iota.IotaType;
import at.petrak.hexcasting.api.HexRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;

public class HexthingsTags {
    public static final class Iota {
        public static final TagKey<IotaType<?>> DICT_KEY_BLACKLIST = TagKey.create(
                HexRegistries.IOTA_TYPE,
                Identifier.fromNamespaceAndPath(HexthingsBindings.MOD_ID, "dict_key_blacklist"));
    }
}
