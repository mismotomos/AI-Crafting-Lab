package com.watermelon0117.aicraft.gpt;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.MainBrushItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

public record GeneratedItem(ItemStack itemStack, byte[] rawTexture, boolean shapeless,
                            GeneratedBlock generatedBlock) implements GeneratedResult {
    public GeneratedItem(ItemStack itemStack, byte[] rawTexture, boolean shapeless) {
        this(itemStack, rawTexture, shapeless, null);
    }

    @Override
    public int count() {
        if (generatedBlock != null) return generatedBlock.count();
        return itemStack == null || itemStack.isEmpty() ? 0 : itemStack.getCount();
    }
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
                ? null : RecipeShapeMatcher.match(ingredients);
        boolean anyBookModifierForShape = ingredients != null && ingredients.hasBookModifierWithTarget();
        boolean unsupportedPatternBoundConcept = !anyBookModifierForShape
                && ingredients != null && recipeShape == null
                && RecipeShapeMatcher.isPatternBoundToolOrArmorName(name);
        String requiredToolFeature = recipeShape == null ? null : switch (recipeShape.shapeName()) {
            case "Pickaxe" -> "Can mine with pickaxe rules";
            case "Axe" -> "Can mine with axe rules";
            case "Shovel" -> "Can mine with shovel rules";
            case "Hoe" -> "Can mine with hoe rules";
            default -> null;
        };
        boolean pickaxeShape = recipeShape != null && "Pickaxe".equals(recipeShape.shapeName());
        boolean requiredToolShape = requiredToolFeature != null;
        String templateId = "template".equals(resolved.type()) ? resolved.id() : "";
        EquipmentSlot requiredArmorSlot = requiredArmorSlot(recipeShape);
        boolean unsupportedArmorTemplate = requiredArmorSlot != null
                && !matchesArmorTemplate(templateId, requiredArmorSlot);

        boolean specialBookModifier = ingredients != null && ingredients.hasSpecialBookModifierWithTarget();
        String specialBookOperation = json == null || json.special_book_operation == null
                ? "none" : json.special_book_operation.trim().toLowerCase(java.util.Locale.ROOT);
        if (specialBookModifier) {
            ItemStack target = ingredients.getBookModifierTarget();
            if (target.isEmpty()
                    || (!templateId.isBlank()
                        && !templateId.equals(sourceTemplateId(target)))
                    || (templateId.isBlank() && target.getItem() != itemStack.getItem())) {
                throw new IllegalArgumentException(
                        "Special book modifier must preserve the exact target behavior template.");
            }
            if (!specialBookOperation.equals("preserve")
                    && !specialBookOperation.equals("open_book")
                    && !specialBookOperation.equals("seal_book")) {
                throw new IllegalArgumentException(
                        "Special book operation must be preserve, open_book, or seal_book.");
            }
            if (!specialBookOperation.equals("preserve")
                    && (!ItemStackArray.isBookLike(target)
                    || ingredients.getTextureSourceIdForBookModifiedResult(target.getItem()).isBlank())) {
                throw new IllegalArgumentException(
                        "Open/seal requires a book target with an existing generated texture; otherwise use preserve.");
            }
        } else if (!specialBookOperation.equals("none") && !specialBookOperation.equals("preserve")) {
            throw new IllegalArgumentException(
                    "Special book operations require an exact item registered in aicraft:special_book_modifiers.");
        }

        // The output always remains a new AICraft meta item. Compatible stack
        // state is copied from the exact selected template ingredient; source
        // Item identity is stored separately and never used as the output type.
        String preservedTextureId = "";
        if (ingredients != null) {
            ItemStack baseIngredient = ItemStack.EMPTY;
            if (ingredients.hasBookModifierWithTarget()) {
                baseIngredient = ingredients.getBookModifierTarget();
                if (!templateId.isBlank() && !templateId.equals(sourceTemplateId(baseIngredient))) {
                    throw new IllegalArgumentException(
                            "Book modifier must use the exact target behavior template.");
                }
            } else if (!templateId.isBlank()) {
                baseIngredient = findTemplateIngredient(ingredients, templateId);
            } else {
                baseIngredient = findMatchingIngredient(ingredients, itemStack.getItem());
            }

            preservedTextureId = baseIngredient.isEmpty() ? ""
                    : ingredients.getTextureSourceIdForBookModifiedResult(baseIngredient.getItem());
            if (!baseIngredient.isEmpty() && !templateId.isBlank()) {
                copyTemplateState(baseIngredient, itemStack);
            } else if (!templateId.isBlank()) {
                net.minecraft.world.item.Item template = GeneratedItemClassRegistry.getTemplateItem(templateId);
                if (template != null) copyTemplateState(new ItemStack(template), itemStack);
            } else if (!baseIngredient.isEmpty() && baseIngredient.getItem() == itemStack.getItem()) {
                copyCompatibleComponents(baseIngredient, itemStack);
            }
            transferEnchantments(itemStack, ingredients, baseIngredient);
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
        if (!templateId.isBlank()) {
            tag.putString("templateId", templateId);
            tag.putString("templateJavaClass", resolved.javaClass());
        }
        tag.remove("textureId");
        if (!preservedTextureId.isBlank()) {
            tag.putString("textureId", preservedTextureId);
        }
        if (specialBookModifier) {
            tag.putBoolean("specialBookModifierApplied", true);
            tag.putString("specialBookOperation", specialBookOperation);
            if (specialBookOperation.equals("open_book")) {
                tag.putString("bookState", "OPEN");
            } else if (specialBookOperation.equals("seal_book")) {
                tag.putString("bookState", "SEALED");
            } else {
                tag.remove("bookState");
            }
        }

        boolean brush = itemStack.getItem() instanceof BrushItem
                || itemStack.getItem() instanceof MainBrushItem;
        boolean dynamicItem = itemStack.getItem() instanceof MainItem;
        boolean food = itemStack.getItem() instanceof MainFoodItem;

        if (dynamicItem && !brush && json != null) {
            putBooleanIfTrue(tag, "isPickaxe", json.is_suitable_for_breaking_stone || pickaxeShape);
            putBooleanIfTrue(tag, "isAxe", json.is_suitable_for_breaking_woods);
            putBooleanIfTrue(tag, "isShovel", json.is_suitable_for_breaking_dirt);
            putBooleanIfTrue(tag, "isHoe", json.is_suitable_to_plow);
        }

        boolean functionalTool = dynamicItem && !brush && json != null
                && isFunctionalTool(json, pickaxeShape) && !unsupportedPatternBoundConcept;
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
            if (!itemStack.has(DataComponents.MAX_DAMAGE)
                    && (json.tier == null || !json.tier.equals("bedrock"))) {
                int tierIndex = Byte.toUnsignedInt(getTier(json));
                Tier tier = Tiers.values()[Math.min(tierIndex, Tiers.values().length - 1)];
                itemStack.set(DataComponents.MAX_DAMAGE, tier.getUses());
                itemStack.set(DataComponents.DAMAGE, itemStack.getDamageValue());
            }
        }

        String mechanicDescription = json == null ? "" : json.mechanic_description;
        String mechanicConcept = ItemMechanicValidator.generatedMechanicConcept(
                name, mechanicDescription, json != null && json.requires_mechanic, ingredients);
        ItemMechanicValidator.IdeaInspection conceptInspection =
                ItemMechanicValidator.inspectIdeaOnStack(mechanicConcept, itemStack);
        ItemMechanicValidator.Inspection inspection = ItemMechanicValidator.inspect(itemStack);

        boolean declaredToolMechanic = json != null && (json.is_tool
                || json.is_suitable_for_breaking_stone || json.is_suitable_for_breaking_woods
                || json.is_suitable_for_breaking_dirt || json.is_suitable_to_plow);
        boolean hasToolAction = inspection.features().contains("Can mine with pickaxe rules")
                || inspection.features().contains("Can mine with axe rules")
                || inspection.features().contains("Can mine with shovel rules")
                || inspection.features().contains("Can till hoe-compatible blocks");
        boolean hasConsumableBehavior = inspection.features().contains("Has real food/consumption behavior")
                || inspection.features().contains("Can be consumed as generated food/drink");

        boolean hasDeclaredMechanicDescription = mechanicDescription != null
                && !mechanicDescription.isBlank() && !mechanicConcept.equals(name);
        boolean requiresMechanic = conceptInspection.mechanicRequired() || requiredToolShape
                || unsupportedPatternBoundConcept || unsupportedArmorTemplate
                || (json != null && (json.requires_mechanic || declaredToolMechanic || json.is_edible))
                || hasDeclaredMechanicDescription;
        // A generic custom use/tick hook cannot prove an unrecognized capability.
        // Retained mechanic descriptions are explicit feature claims; unsupported
        // ones remain UNKNOWN/red instead of being silently dropped.
        boolean unknownMechanicRequest = hasDeclaredMechanicDescription
                && !conceptInspection.mechanicRequired();
        boolean verified = !unsupportedPatternBoundConcept && !unsupportedArmorTemplate && !unknownMechanicRequest
                && (!conceptInspection.mechanicRequired() || conceptInspection.mechanicVerified())
                && (requiredToolFeature == null || inspection.features().contains(requiredToolFeature))
                && (!declaredToolMechanic || hasToolAction)
                && (json == null || !json.is_edible || hasConsumableBehavior)
                && (json == null || !json.requires_mechanic || inspection.hasMechanics());

        boolean unknown = unknownMechanicRequest
                || (!verified && conceptInspection.description().contains(": UNKNOWN —"));
        tag.putBoolean("mechanicRequired", requiresMechanic);
        tag.putBoolean("mechanicVerified", verified);
        tag.putString("mechanicStatus", !requiresMechanic ? "not_required"
                : verified ? "verified" : unknown ? "unknown" : "missing");
        tag.putString("mechanicDescription", requiresMechanic && verified
                ? (conceptInspection.mechanicRequired() ? conceptInspection.description() : inspection.description())
                : "");
        tag.putString("mechanicFailureReason", requiresMechanic && !verified
                ? (unsupportedPatternBoundConcept
                    ? "MISSING — the 3x3 layout does not match a supported recipe silhouette for this tool/armor category."
                    : unsupportedArmorTemplate
                    ? "MISSING — the selected template is not Equipable for the required " + requiredArmorSlot + " slot."
                    : unknownMechanicRequest
                    ? "UNKNOWN — this capability is not covered by the runtime mechanic validators; a generic class hook is not proof."
                    : conceptInspection.mechanicRequired() ? conceptInspection.description()
                    : "The selected implementation has no verifiable gameplay behavior or required item components.")
                : "");
        customData.put("aicraft", tag);
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));

        Component displayName = Component.literal(name);
        if (requiresMechanic) {
            displayName = displayName.copy().withStyle(
                    verified ? ChatFormatting.GREEN : ChatFormatting.RED);
        }
        itemStack.set(DataComponents.CUSTOM_NAME, displayName);

        // Lore is the persistent, visible description shown directly under the
        // generated item's name. Remove our previous lines before replacing
        // them so regenerating an item cannot stack stale mechanic messages.
        ItemLore lore = itemStack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
        java.util.List<Component> loreLines = lore.lines().stream()
                .filter(line -> !line.getString().startsWith("AICraft:"))
                .toList();
        java.util.List<Component> styledLoreLines = lore.styledLines().stream()
                .filter(line -> !line.getString().startsWith("AICraft:"))
                .toList();
        lore = new ItemLore(loreLines, styledLoreLines);

        if (requiresMechanic) {
            String prefix = verified ? "AICraft: Verified - "
                    : unknown ? "AICraft: UNKNOWN - " : "AICraft: MISSING - ";
            String detail = verified
                    ? (conceptInspection.mechanicRequired() ? conceptInspection.description() : inspection.description())
                    : unsupportedPatternBoundConcept
                        ? "MISSING — the 3x3 layout does not match a supported recipe silhouette for this tool/armor category."
                        : unsupportedArmorTemplate
                        ? "MISSING — the selected template is not Equipable for the required " + requiredArmorSlot + " slot."
                        : unknownMechanicRequest
                        ? "UNKNOWN — this capability is not covered by the runtime mechanic validators; a generic class hook is not proof."
                        : (conceptInspection.mechanicRequired() ? conceptInspection.description()
                        : "The selected implementation has no verifiable gameplay behavior.");
            ChatFormatting color = verified ? ChatFormatting.GREEN
                    : unknown ? ChatFormatting.YELLOW : ChatFormatting.RED;
            lore = lore.withLineAdded(Component.literal(prefix + trimLore(detail)).withStyle(color));
        } else if (inspection.hasMechanics()) {
            lore = lore.withLineAdded(Component.literal(
                    "AICraft: Available behavior - " + trimLore(inspection.description()))
                    .withStyle(ChatFormatting.GRAY));
        }

        if (specialBookModifier && specialBookOperation.equals("open_book")) {
            lore = lore.withLineAdded(Component.literal("AICraft: Book state - OPEN")
                    .withStyle(ChatFormatting.AQUA));
        } else if (specialBookModifier && specialBookOperation.equals("seal_book")) {
            lore = lore.withLineAdded(Component.literal("AICraft: Book state - SEALED")
                    .withStyle(ChatFormatting.AQUA));
        }
        if (lore.equals(ItemLore.EMPTY)) {
            itemStack.remove(DataComponents.LORE);
        } else {
            itemStack.set(DataComponents.LORE, lore);
        }
        return itemStack;
    }

    private static String trimLore(String value) {
        if (value == null || value.isBlank()) return "No detailed mechanic evidence available.";
        String compact = value.replace('\n', ' ').trim();
        return compact.length() > 220 ? compact.substring(0, 217) + "..." : compact;
    }

    /**
     * Locate the source stack whose registered Item ID matches the selected
     * template. Generated AICraft items are matched by their persisted templateId.
     * Prefer a pre-charged stack when several equivalent template stacks exist.
     */
    private static ItemStack findMatchingIngredient(
            ItemStackArray ingredients, net.minecraft.world.item.Item outputItem) {
        ItemStack best = ItemStack.EMPTY;
        int bestEnergy = -1;
        for (ItemStack stack : ingredients.items) {
            if (stack == null || stack.isEmpty() || stack.getItem() != outputItem) continue;
            EnergySnapshot state = readEnergyState(stack);
            int energyAmount = state.present() ? state.stored() : 0;
            if (best.isEmpty() || energyAmount > bestEnergy) {
                best = stack;
                bestEnergy = energyAmount;
            }
        }
        return best;
    }

    private static ItemStack findTemplateIngredient(ItemStackArray ingredients, String templateId) {
        ItemStack best = ItemStack.EMPTY;
        int bestEnergy = -1;
        for (ItemStack stack : ingredients.items) {
            if (stack == null || stack.isEmpty() || !templateId.equals(sourceTemplateId(stack))) continue;
            EnergySnapshot state = readEnergyState(stack);
            int energyAmount = state.present() ? state.stored() : 0;
            if (best.isEmpty() || energyAmount > bestEnergy) {
                best = stack;
                bestEnergy = energyAmount;
            }
        }
        return best;
    }

    private static EquipmentSlot requiredArmorSlot(RecipeShapeMatcher.Match shape) {
        if (shape == null) return null;
        return switch (shape.shapeName()) {
            case "Helmet" -> EquipmentSlot.HEAD;
            case "Chestplate" -> EquipmentSlot.CHEST;
            case "Leggings" -> EquipmentSlot.LEGS;
            case "Boots" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    private static boolean matchesArmorTemplate(String templateId, EquipmentSlot requiredSlot) {
        if (templateId == null || templateId.isBlank()) return false;
        net.minecraft.world.item.Item template = GeneratedItemClassRegistry.getTemplateItem(templateId);
        if (template == null) return false;
        Equipable equipable = template instanceof Equipable direct
                ? direct : Equipable.get(new ItemStack(template));
        return equipable != null && equipable.getEquipmentSlot() == requiredSlot;
    }

    private static String sourceTemplateId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        String saved = GeneratedItemClassRegistry.getTemplateId(stack);
        if (!saved.isBlank()) return saved;
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "" : key.toString();
    }

    /** Copies only data components which describe item state, never identity or AICraft naming. */
    private static void copyTemplateState(ItemStack source, ItemStack output) {
        copyCompatibleComponents(source, output);
        EnergySnapshot energy = readEnergyState(source);
        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        if (energy.present()) {
            aicraft.putBoolean("energyCapability", true);
            aicraft.putInt("energyStored", Math.max(0, energy.stored()));
            aicraft.putInt("energyCapacity", Math.max(0, energy.capacity()));
            aicraft.putBoolean("energyCanReceive", energy.canReceive());
            aicraft.putBoolean("energyCanExtract", energy.canExtract());
        }
        aicraft.putInt("templateMaxDamage", source.getMaxDamage());
        aicraft.putInt("templateMaxStackSize", source.getMaxStackSize());
        aicraft.putBoolean("templateDamageable", source.isDamageableItem());
        aicraft.putBoolean("templateHasCustomName", source.has(DataComponents.CUSTOM_NAME));
        root.put("aicraft", aicraft);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static void copyCompatibleComponents(ItemStack source, ItemStack output) {
        copyComponent(source, output, DataComponents.ENCHANTMENTS);
        copyComponent(source, output, DataComponents.STORED_ENCHANTMENTS);
        copyComponent(source, output, DataComponents.ATTRIBUTE_MODIFIERS);
        copyComponent(source, output, DataComponents.DAMAGE);
        copyComponent(source, output, DataComponents.MAX_DAMAGE);
        copyComponent(source, output, DataComponents.MAX_STACK_SIZE);
        copyComponent(source, output, DataComponents.TOOL);
        copyComponent(source, output, DataComponents.FOOD);
        copyComponent(source, output, DataComponents.CONTAINER);
        copyComponent(source, output, DataComponents.BUNDLE_CONTENTS);
        copyComponent(source, output, DataComponents.DYED_COLOR);
        copyComponent(source, output, DataComponents.UNBREAKABLE);
        copyComponent(source, output, DataComponents.CUSTOM_MODEL_DATA);
        copyComponent(source, output, DataComponents.LORE);
        CompoundTag sourceRoot = source.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!sourceRoot.isEmpty()) {
            CompoundTag outputRoot = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            for (String key : sourceRoot.getAllKeys()) {
                if (!"aicraft".equals(key)) outputRoot.put(key, sourceRoot.get(key).copy());
            }
            output.set(DataComponents.CUSTOM_DATA, CustomData.of(outputRoot));
        }
    }

    private static <T> void copyComponent(
            ItemStack source, ItemStack output, DataComponentType<T> component) {
        if (source.has(component)) {
            T value = source.get(component);
            if (value != null) output.set(component, value);
        }
    }

    private static EnergySnapshot readEnergyState(ItemStack stack) {
        try {
            IEnergyStorage energy = stack.getCapability(Capabilities.EnergyStorage.ITEM);
            if (energy == null) {
                return new EnergySnapshot(false, 0, 0, false, false);
            }
            return new EnergySnapshot(true,
                    energy.getEnergyStored(),
                    energy.getMaxEnergyStored(),
                    energy.canReceive(),
                    energy.canExtract());
        } catch (RuntimeException error) {
            throw new IllegalStateException(
                    "Energy capability state is UNKNOWN and cannot be verified for this ingredient.", error);
        }
    }

    private record EnergySnapshot(
            boolean present,
            int stored,
            int capacity,
            boolean canReceive,
            boolean canExtract
    ) {
    }

    private static void transferEnchantments(
            ItemStack target, ItemStackArray ingredients, ItemStack sourceTemplateStack) {
        ItemStack compatibilityTarget = sourceTemplateStack == null || sourceTemplateStack.isEmpty()
                ? target : sourceTemplateStack;
        if (!compatibilityTarget.isEmpty()) {
            String sourceId = sourceTemplateId(compatibilityTarget);
            net.minecraft.world.item.Item sourceTemplate =
                    GeneratedItemClassRegistry.getTemplateItem(sourceId);
            if (sourceTemplate != null && compatibilityTarget.getItem() != sourceTemplate) {
                ItemStack sourceProbe = new ItemStack(sourceTemplate);
                copyCompatibleComponents(compatibilityTarget, sourceProbe);
                compatibilityTarget = sourceProbe;
            }
        }
        if (!EnchantmentHelper.canStoreEnchantments(compatibilityTarget)
                || !ingredients.hasBookModifierWithTarget()) {
            return;
        }

        ItemStack book = ingredients.getEnchantedBookModifier();
        if (book.isEmpty()) return;
        ItemEnchantments incoming = book.getOrDefault(
                DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (incoming.isEmpty()) return;

        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(
                target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        boolean changed = false;
        for (Holder<Enchantment> enchantment : incoming.keySet()) {
            int level = incoming.getLevel(enchantment);
            if (level > 0
                    && compatibilityTarget.supportsEnchantment(enchantment)
                    && EnchantmentHelper.isEnchantmentCompatible(merged.keySet(), enchantment)) {
                merged.upgrade(enchantment, level);
                changed = true;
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
