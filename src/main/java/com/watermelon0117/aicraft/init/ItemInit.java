package com.watermelon0117.aicraft.init;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.items.AICraftArmorItem;
import com.watermelon0117.aicraft.items.AICraftElytraItem;
import com.watermelon0117.aicraft.items.AICraftFireworkRocketItem;
import com.watermelon0117.aicraft.items.MainBrushItem;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ItemInit {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(BuiltInRegistries.ITEM, AICraftingTable.MODID);

    public static final DeferredHolder<Item, MainItem> MAIN_ITEM =
            ITEMS.register("meta_item", () -> new MainItem(new Item.Properties()));
    public static final DeferredHolder<Item, MainFoodItem> MAIN_FOOD_ITEM =
            ITEMS.register("meta_food_item", () -> new MainFoodItem(new Item.Properties()));
    public static final DeferredHolder<Item, MainBrushItem> MAIN_BRUSH_ITEM =
            ITEMS.register("meta_brush_item", () -> new MainBrushItem(new Item.Properties()));
    public static final DeferredHolder<Item, AICraftElytraItem> MAIN_ELYTRA_ITEM =
            ITEMS.register("meta_elytra_item", () -> new AICraftElytraItem(
                    new Item.Properties().stacksTo(1).durability(432)));

    public static final DeferredHolder<Item, AICraftFireworkRocketItem> MAIN_FIREWORK_ROCKET =
            ITEMS.register("meta_firework_rocket", () -> new AICraftFireworkRocketItem(
                    new Item.Properties().stacksTo(64)));

    public static final DeferredHolder<Item, AICraftArmorItem> MAIN_HELMET =
            ITEMS.register("meta_helmet_item", () -> new AICraftArmorItem(
                    ArmorMaterials.IRON, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final DeferredHolder<Item, AICraftArmorItem> MAIN_CHESTPLATE =
            ITEMS.register("meta_chestplate_item", () -> new AICraftArmorItem(
                    ArmorMaterials.IRON, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final DeferredHolder<Item, AICraftArmorItem> MAIN_LEGGINGS =
            ITEMS.register("meta_leggings_item", () -> new AICraftArmorItem(
                    ArmorMaterials.IRON, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final DeferredHolder<Item, AICraftArmorItem> MAIN_BOOTS =
            ITEMS.register("meta_boots_item", () -> new AICraftArmorItem(
                    ArmorMaterials.IRON, ArmorItem.Type.BOOTS, new Item.Properties()));
}
