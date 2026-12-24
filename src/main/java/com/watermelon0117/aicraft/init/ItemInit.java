package com.watermelon0117.aicraft.init;

import com.watermelon0117.aicraft.AICraftingTable;
import com.watermelon0117.aicraft.items.MainBrushItem;
import com.watermelon0117.aicraft.items.MainEquipmentItem;
import net.minecraft.world.entity.EquipmentSlot;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.registries.BuiltInRegistries;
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
    public static final DeferredHolder<Item, MainEquipmentItem> MAIN_HELMET_ITEM =
            ITEMS.register("meta_helmet_item", () -> new MainEquipmentItem(new Item.Properties(), EquipmentSlot.HEAD));
    public static final DeferredHolder<Item, MainEquipmentItem> MAIN_CHESTPLATE_ITEM =
            ITEMS.register("meta_chestplate_item", () -> new MainEquipmentItem(new Item.Properties(), EquipmentSlot.CHEST));
    public static final DeferredHolder<Item, MainEquipmentItem> MAIN_LEGGINGS_ITEM =
            ITEMS.register("meta_leggings_item", () -> new MainEquipmentItem(new Item.Properties(), EquipmentSlot.LEGS));
    public static final DeferredHolder<Item, MainEquipmentItem> MAIN_BOOTS_ITEM =
            ITEMS.register("meta_boots_item", () -> new MainEquipmentItem(new Item.Properties(), EquipmentSlot.FEET));
/*PROGRAM INSERT POINT*/
}
