package net.esentialka.item;

import net.esentialka.Esentialka;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.core.Registry;

public final class ModItems {
    public static final Item WIND_SPHERE = register("wind_sphere");
    public static final Item FLAME_SPHERE = register("flame_sphere");
    public static final Item TIDE_SPHERE = register("tide_sphere");
    public static final Item EARTH_SPHERE = register("earth_sphere");

    public static final Item WIND_FRAGMENT = register("wind_fragment");
    public static final Item FLAME_FRAGMENT = register("flame_fragment");
    public static final Item TIDE_FRAGMENT = register("tide_fragment");
    public static final Item EARTH_FRAGMENT = register("earth_fragment");

    private ModItems() {}

    private static Item register(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Esentialka.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = new Item(new Item.Properties().setId(key));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    public static void initialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(WIND_SPHERE);
            entries.accept(FLAME_SPHERE);
            entries.accept(TIDE_SPHERE);
            entries.accept(EARTH_SPHERE);
            entries.accept(WIND_FRAGMENT);
            entries.accept(FLAME_FRAGMENT);
            entries.accept(TIDE_FRAGMENT);
            entries.accept(EARTH_FRAGMENT);
        });
        Esentialka.LOGGER.info("Registered Esentialka spheres and fragments.");
    }
}
