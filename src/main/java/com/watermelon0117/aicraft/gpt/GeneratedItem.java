package com.watermelon0117.aicraft.gpt;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.component.CustomData;

public record GeneratedItem(ItemStack itemStack, byte[] rawTexture, boolean shapeless) {
    private static final Gson gson = new GsonBuilder()
            .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
            .create();

    public static GeneratedItem fromJson(ItemResult json, String id, String name, byte[] rawTexture) {
        return fromJson(json, id, name, rawTexture, null);
    }

    public static GeneratedItem fromJson(ItemResult json, String id, String name, byte[] rawTexture,
                                          ItemStackArray ingredients) {
        ItemStack stack = makeItem(json, id, name, ingredients);
        return new GeneratedItem(stack, rawTexture, json != null && json.is_shapeless_crafting);
    }

    public static GeneratedItem fromJson(String rawJson, String id, String name, byte[] rawTexture) {
        ItemResult json = gson.fromJson(rawJson, ItemResult.class);
        return GeneratedItem.fromJson(json, id, name, rawTexture);
    }

    public static ItemStack makeItem(ItemResult json, String id, String name) {
        return makeItem(json, id, name, null);
    }

    public static ItemStack makeItem(ItemResult json, String id, String name, ItemStackArray ingredients) {
        GeneratedItemClassRegistry.ResolvedImplementation resolved = GeneratedItemClassRegistry.resolve(json);
        ItemStack itemStack = resolved.stack();

        RecipeShapeMatcher.Match recipeShape = ingredients == null
                ? null : RecipeShapeMatcher.match(ingredients.getDisplayNames());
        String requiredToolFeature = recipeShape == null ? null : switch (recipeShape.shapeName()) {
            case "Pickaxe" -> "Can mine with pickaxe rules";
            case "Axe" -> "Can mine with axe rules";
            case "Shovel" -> "Can mine with shovel rules";
            case "Hoe" -> "Can mine with hoe rules";
            default -> null;
        };
        boolean pickaxeShape = recipeShape != null && "Pickaxe".equals(recipeShape.shapeName());
        boolean requiredToolShape = requiredToolFeature != null;

        // Reusing the exact registered item instance keeps all of its actual
        // components and mod-specific state (charge, battery data, durability,
        // custom model data, and existing enchantments).
        String preservedTextureId = "";
        if (ingredients != null) {
            preservedTextureId = ingredients.getTextureSourceIdForBookModifiedResult(itemStack.getItem());
            for (ItemStack ingredient : ingredients.items) {
                if (!ingredient.isEmpty() && ingredient.getItem() == itemStack.getItem()) {
                    itemStack = ingredient.copyWithCount(1);
                    break;
                }
            }
            transferEnchantments(itemStack, ingredients);
        }

        CompoundTag customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag tag = customData.getCompound("aicraft").copy();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.putString("itemClass", resolved.type().equals("legacy")
                ? resolved.id() : resolved.type() + ":" + resolved.id());
        tag.putString("implementationType", resolved.type());
        tag.putString("implementationId", resolved.id());
        tag.putString("implementationJavaClass", itemStack.getItem().getClass().getName());
        tag.remove("textureId");
        if (!preservedTextureId.isBlank()) {
            tag.putString("textureId", preservedTextureId);
        }

        boolean brush = itemStack.getItem() instanceof BrushItem;
        boolean dynamicItem = itemStack.getItem() instanceof MainItem;
        boolean food = itemStack.getItem() instanceof MainFoodItem;

        if (dynamicItem && !brush && json != null) {
            putBooleanIfTrue(tag, "isPickaxe", json.is_suitable_for_breaking_stone || pickaxeShape);
            putBooleanIfTrue(tag, "isAxe", json.is_suitable_for_breaking_woods);
            putBooleanIfTrue(tag, "isShovel", json.is_suitable_for_breaking_dirt);
            putBooleanIfTrue(tag, "isHoe", json.is_suitable_to_plow);
        }

        boolean functionalTool = dynamicItem && !brush && json != null && isFunctionalTool(json, pickaxeShape);
        if (functionalTool) {
            tag.putByte("tier", getTier(json));
            if (json.tier != null && json.tier.equals("bedrock")) tag.putBoolean("invincible", true);
        }

        if (food && json != null) {
            int nutrition = Math.max(0, Math.min(20, json.nutrition_value));
            tag.putByte("nutrition", (byte) nutrition);
            boolean drink = json.food_is_solid_or_liquid != null
                    && json.food_is_solid_or_liquid.equalsIgnoreCase("liquid");
            tag.putBoolean(drink ? "isDrink" : "isFood", true);
        }

        customData.put("aicraft", tag);
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));

        if (functionalTool) {
            itemStack.set(DataComponents.MAX_STACK_SIZE, 1);
            if (json.tier == null || !json.tier.equals("bedrock")) {
                int tierIndex = Byte.toUnsignedInt(getTier(json));
                Tier tier = Tiers.values()[Math.min(tierIndex, Tiers.values().length - 1)];
                itemStack.set(DataComponents.MAX_DAMAGE, tier.getUses());
                itemStack.set(DataComponents.DAMAGE, itemStack.getDamageValue());
            }
        }

        boolean flightRequired = isFlightConcept(name, json);
        boolean energyRequired = isEnergyConcept(name, json);
        boolean requiresMechanic = flightRequired || energyRequired || requiredToolShape || (json != null && (json.requires_mechanic || json.is_tool
                || json.is_suitable_for_breaking_stone || json.is_suitable_for_breaking_woods
                || json.is_suitable_for_breaking_dirt || json.is_suitable_to_plow || json.is_edible));
        ItemMechanicValidator.Inspection inspection = ItemMechanicValidator.inspect(itemStack);
        boolean verified = !requiresMechanic || inspection.hasMechanics()
                && (requiredToolFeature == null || inspection.features().contains(requiredToolFeature))
                && (!flightRequired || inspection.features().stream()
                .anyMatch(feature -> feature.toLowerCase(java.util.Locale.ROOT).contains("flight")))
                && (!energyRequired || inspection.features().stream()
                .anyMatch(feature -> feature.startsWith("Has real energy storage")));

        tag.putBoolean("mechanicRequired", requiresMechanic);
        tag.putBoolean("mechanicVerified", verified);
        tag.putString("mechanicStatus", !requiresMechanic ? "not_required" : verified ? "verified" : "missing");
        tag.putString("mechanicDescription", requiresMechanic && verified ? inspection.description() : "");
        tag.putString("mechanicFailureReason", requiresMechanic && !verified
                ? "The selected implementation has no verifiable gameplay behavior or required item components." : "");
        customData.put("aicraft", tag);
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));

        Component displayName = Component.literal(name);
        if (requiresMechanic && !verified) displayName = displayName.copy().withStyle(ChatFormatting.RED);
        itemStack.set(DataComponents.CUSTOM_NAME, displayName);
        return itemStack;
    }

    private static boolean isFlightConcept(String name, ItemResult result) {
        String description = result == null ? "" : result.mechanic_description + " " + result.visual_description;
        String text = (name + " " + description).toLowerCase(java.util.Locale.ROOT);
        return text.contains("wing") || text.contains("elytra") || text.contains("glider")
                || text.contains("flight") || text.contains("flying") || text.contains("fly")
                || text.contains("крыл") || text.contains("полет") || text.contains("полёт")
                || text.contains("планер") || text.contains("летатель");
    }


    private static boolean isEnergyConcept(String name, ItemResult result) {
        String description = result == null ? "" : result.mechanic_description + " " + result.visual_description;
        String text = (name + " " + description).toLowerCase(java.util.Locale.ROOT)
                .replace(" ", "");
        return text.contains("battery") || text.contains("batteries")
                || text.contains("charger") || text.contains("energy")
                || text.contains("powercell") || text.contains("capacitor")
                || text.contains("аккумулятор") || text.contains("батар")
                || text.contains("заряд") || text.contains("энерг");
    }

    private static void transferEnchantments(ItemStack target, ItemStackArray ingredients) {
        if (!EnchantmentHelper.canStoreEnchantments(target)) return;

        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(
                target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        boolean changed = false;

        for (ItemStack ingredient : ingredients.items) {
            if (ingredient.isEmpty()) continue;
            ItemEnchantments incoming = ingredient.getOrDefault(
                    DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            if (incoming.isEmpty()) {
                incoming = ingredient.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            }
            if (incoming.isEmpty()) continue;

            for (Holder<Enchantment> enchantment : incoming.keySet()) {
                int level = incoming.getLevel(enchantment);
                if (level > 0
                        && target.supportsEnchantment(enchantment)
                        && EnchantmentHelper.isEnchantmentCompatible(merged.keySet(), enchantment)) {
                    merged.upgrade(enchantment, level);
                    changed = true;
                }
            }
        }

        if (changed) target.set(DataComponents.ENCHANTMENTS, merged.toImmutable());
    }

    private static void putBooleanIfTrue(CompoundTag tag, String key, boolean condition) {
        if (condition) tag.putBoolean(key, true);
    }

    private static boolean isFunctionalTool(ItemResult json, boolean pickaxeShape) {
        return pickaxeShape || json.is_tool || json.is_suitable_for_breaking_stone
                || json.is_suitable_for_breaking_woods || json.is_suitable_for_breaking_dirt
                || json.is_suitable_to_plow;
    }

    private static byte getTier(ItemResult json) {
        if (json.tier == null) return (byte) Tiers.STONE.ordinal();
        return switch (json.tier) {
            case "wooden" -> (byte) Tiers.WOOD.ordinal();
            case "stone" -> (byte) Tiers.STONE.ordinal();
            case "iron" -> (byte) Tiers.IRON.ordinal();
            case "diamond" -> (byte) Tiers.DIAMOND.ordinal();
            case "netherite", "bedrock" -> (byte) Tiers.NETHERITE.ordinal();
            case "golden" -> (byte) Tiers.GOLD.ordinal();
            default -> (byte) Tiers.STONE.ordinal();
        };
    }

}
