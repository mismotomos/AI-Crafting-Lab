package com.watermelon0117.aicraft.gpt;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.common.AICraftEnergyStorage;
import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import com.watermelon0117.aicraft.gpt.IngredientCompositionPlanValidator;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.AICraftGeneratedOutput;
import com.watermelon0117.aicraft.items.AICraftArmorItem;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.init.ItemInit;
import net.minecraft.world.item.Items;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BrushItem;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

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

    /**
     * Only non-combat utility attributes may cross from an exact selected
     * template into a fresh generic AICraft output. Attack, armor, knockback
     * and other unsupported modifiers remain provenance-only.
     */
    private static final Set<String> TRANSFERABLE_NON_COMBAT_ATTRIBUTE_IDS = Set.of(
            "minecraft:generic.movement_speed",
            "minecraft:generic.flying_speed",
            "minecraft:generic.jump_strength",
            "minecraft:generic.gravity",
            "minecraft:generic.safe_fall_distance",
            "minecraft:generic.fall_damage_multiplier",
            "minecraft:generic.step_height",
            "minecraft:generic.movement_efficiency",
            "minecraft:generic.water_movement_efficiency",
            "minecraft:player.submerged_mining_speed",
            "minecraft:player.block_break_speed",
            "minecraft:player.block_interaction_range",
            "minecraft:player.entity_interaction_range",
            "minecraft:generic.oxygen_bonus",
            "minecraft:generic.luck");

    public static GeneratedItem fromJson(ItemResult json, String id, String name, byte[] rawTexture) {
        return fromJson(json, id, name, rawTexture, null);
    }

    public static GeneratedItem fromJson(ItemResult json, String id, String name, byte[] rawTexture,
                                          ItemStackArray ingredients) {
        ItemStack stack = makeItem(json, id, name, ingredients);
        return new GeneratedItem(stack, rawTexture, json != null && json.is_shapeless_crafting);
    }

    public static GeneratedItem fromJson(String rawJson, String id, String name, byte[] rawTexture) {
        return fromJson(rawJson, id, name, rawTexture, null);
    }

    /**
     * Backwards-compatible provider response path. The original 2.0.0 proxy
     * returns the legacy item_class field, so parse it into the same validated
     * AICraft output pipeline and include the actual crafting stack snapshot.
     */
    public static GeneratedItem fromJson(
            String rawJson, String id, String name, byte[] rawTexture, ItemStackArray ingredients) {
        if (rawJson == null || rawJson.isBlank()) {
            throw new IllegalArgumentException("The item provider returned an empty JSON result.");
        }
        ItemResult json = gson.fromJson(rawJson, ItemResult.class);
        if (json == null) {
            throw new IllegalArgumentException("The item provider returned an invalid item result.");
        }
        return GeneratedItem.fromJson(json, id, name, rawTexture, ingredients);
    }

    public static ItemStack makeItem(ItemResult json, String id, String name) {
        return makeItem(json, id, name, null);
    }

    public static ItemStack makeItem(ItemResult json, String id, String name, ItemStackArray ingredients) {
        boolean specialBookModifier = ingredients != null && ingredients.hasSpecialBookModifierWithTarget();
        GeneratedItemClassRegistry.ResolvedImplementation resolved =
                GeneratedItemClassRegistry.resolve(json, !specialBookModifier);
        ItemStack itemStack = resolved.stack();
        boolean decorativeFirework = "trusted_output:aicraft:decorative_firework"
                .equals(resolved.adapterId());
        if (decorativeFirework && !(itemStack.getItem() instanceof MainItem)) {
            throw new IllegalStateException(
                    "The decorative-firework adapter must create a fresh AICraft MainItem output.");
        }

        // Explicit special-book modification is the sole identity-preserving
        // exception: it modifies an already generated AICraft target, not a
        // registered vanilla/mod template. Ordinary crafting always creates a
        // fresh AICraft output stack.
        if (specialBookModifier) {
            ItemStack target = ingredients.getBookModifierTarget();
            if (target.isEmpty() || !MainItem.isMainItem(target)) {
                throw new IllegalArgumentException(
                        "Special book modifiers require an existing AICraft-generated target item.");
            }
            itemStack = target.copyWithCount(1);
            resolved = new GeneratedItemClassRegistry.ResolvedImplementation(
                    "book_modifier", "aicraft:book_modifier_target", itemStack,
                    itemStack.getItem().getClass().getName(), "", "aicraft:book_modifier",
                    true, "");
        }

        if (itemStack.isEmpty()) {
            throw new IllegalArgumentException(
                    "A block template cannot be converted into an item result. The block generator must create a new AICraft block.");
        }

        String requestedOutputKind = json == null || json.output_kind == null || json.output_kind.isBlank()
                ? "" : com.watermelon0117.aicraft.gpt.ItemIdeas.normalizeOutputKind(json.output_kind);
        boolean actualElytraOutput = itemStack.getItem() instanceof com.watermelon0117.aicraft.items.AICraftElytraItem;
        if ("elytra".equals(requestedOutputKind) && !actualElytraOutput) {
            throw new IllegalArgumentException(
                    "ELYTRA output was requested, but the selected template did not create a fresh AICraftElytraItem.");
        }
        if (actualElytraOutput && !"elytra".equals(requestedOutputKind)) {
            throw new IllegalArgumentException(
                    "AICraftElytraItem requires the explicit ELYTRA output family; it cannot be downgraded to generic ITEM.");
        }

        RecipeShapeMatcher.Match recipeShape = ingredients == null
                ? null : RecipeShapeMatcher.match(ingredients, name);
        if (json != null && json.ingredient_plan != null) {
            IngredientCompositionPlanValidator.validate(json.ingredient_plan, ingredients, recipeShape);
        }
        String requestedMiningShape = recipeShape == null
                ? inferMiningShapeFromTemplate(resolved.templateRegistryId(), name)
                : switch (recipeShape.shapeName()) {
                    case "Pickaxe", "Axe", "Shovel", "Hoe" -> recipeShape.shapeName();
                    default -> null;
                };
        boolean matchingMiningTemplate = requestedMiningShape != null
                && isCompatibleMiningTemplate(resolved.templateRegistryId(), requestedMiningShape);
        String miningShape = matchingMiningTemplate ? requestedMiningShape : null;
        String requiredToolFeature = requestedMiningShape == null ? null : switch (requestedMiningShape) {
            case "Pickaxe" -> "Can mine with pickaxe rules";
            case "Axe" -> "Can mine with axe rules";
            case "Shovel" -> "Can mine with shovel rules";
            case "Hoe" -> "Can mine with hoe-compatible blocks";
            default -> null;
        };
        String requiredBrushFeature = recipeShape != null && "Brush".equals(recipeShape.shapeName())
                ? "Can perform archaeology brushing" : null;
        String requiredEquipmentFeature = recipeShape == null ? null : switch (recipeShape.shapeName()) {
            case "Helmet", "Chestplate", "Leggings", "Boots" -> "Can be equipped";
            default -> null;
        };
        boolean pickaxeShape = "Pickaxe".equals(miningShape);
        boolean axeShape = "Axe".equals(miningShape);
        boolean shovelShape = "Shovel".equals(miningShape);
        boolean hoeShape = "Hoe".equals(miningShape);
        boolean brushShape = recipeShape != null && "Brush".equals(recipeShape.shapeName());
        boolean staffShape = recipeShape != null && "Staff".equals(recipeShape.shapeName());
        boolean wandShape = recipeShape != null && "Wand".equals(recipeShape.shapeName());
        boolean requiredToolShape = requiredToolFeature != null;
        boolean requiredEquipmentShape = requiredEquipmentFeature != null;
        boolean armorTemplate = resolved.adapterId().startsWith("aicraft:armor:");

        String specialBookOperation = json == null || json.special_book_operation == null
                ? "none" : json.special_book_operation.trim().toLowerCase(java.util.Locale.ROOT);
        if (specialBookModifier) {
            ItemStack target = ingredients.getBookModifierTarget();
            if (target.isEmpty() || target.getItem() != itemStack.getItem()
                    || !MainItem.isMainItem(target)) {
                throw new IllegalArgumentException(
                        "Special book modifier must preserve an exact existing AICraft target implementation.");
            }
            if (!specialBookOperation.equals("preserve")
                    && !specialBookOperation.equals("open_book")
                    && !specialBookOperation.equals("seal_book")) {
                throw new IllegalArgumentException(
                        "Special book operation must be preserve, open_book, or seal_book.");
            }
            if (!specialBookOperation.equals("preserve")
                    && (!ItemStackArray.isBookLike(target)
                    || ingredients.getTextureSourceIdForBookModifiedResult(itemStack.getItem()).isBlank())) {
                throw new IllegalArgumentException(
                        "Open/seal requires a book target with an existing generated texture; otherwise use preserve.");
            }
        } else if (!specialBookOperation.equals("none") && !specialBookOperation.equals("preserve")) {
            throw new IllegalArgumentException(
                    "Special book operations require an exact item registered in aicraft:special_book_modifiers.");
        }

        // A book modifier may preserve an existing AICraft target. Ordinary
        // crafts always keep the fresh output adapter selected above.
        String preservedTextureId = "";
        if (ingredients != null) {
            // Only the explicitly registered special-book flow preserves an
            // existing AICraft target. A normal enchanted book is an ingredient
            // which transfers stored enchantments onto a fresh generated output.
            if (specialBookModifier) {
                ItemStack baseItem = ingredients.getBookModifierTarget();
                if (baseItem.isEmpty() || baseItem.getItem() != itemStack.getItem()
                        || !MainItem.isMainItem(baseItem)) {
                    throw new IllegalArgumentException(
                            "Special book modifier must preserve an exact existing AICraft target implementation.");
                }
            }
            preservedTextureId = ingredients.getTextureSourceIdForBookModifiedResult(itemStack.getItem());
            // Transfer is performed after the output's own item properties
            // and durability have been configured below.
        }

        CompoundTag customData = itemStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!specialBookModifier && resolved.adapterId().startsWith("trusted_output:")) {
            // A template-output factory may provide its own mod components,
            // but stale AICraft identity/provenance from a reused prototype
            // must never leak into a newly generated result.
            customData.remove("aicraft");
        }
        CompoundTag tag = customData.getCompound("aicraft").copy();
        tag.putString("id", id);
        tag.putString("name", name);
        tag.putString("itemClass", resolved.type().equals("legacy")
                ? resolved.id() : resolved.type() + ":" + resolved.id());
        tag.putString("implementationType", resolved.type());
        tag.putString("implementationId", resolved.id());
        tag.putString("implementationJavaClass", itemStack.getItem().getClass().getName());
        tag.putString("templateRegistryId", resolved.templateRegistryId());
        tag.putString("templateJavaClass", resolved.type().equals("book_modifier")
                ? "" : resolved.javaClass());
        tag.putString("outputAdapterId", resolved.adapterId());
        if (decorativeFirework) {
            tag.putBoolean("isDecorativeFirework", true);
            tag.putBoolean("fireworkHasProjectile", false);
            tag.putBoolean("fireworkCanDamage", false);
        }
        if (json != null && json.output_kind != null && !json.output_kind.isBlank()) {
            tag.putString("outputKind", com.watermelon0117.aicraft.gpt.ItemIdeas
                    .normalizeOutputKind(json.output_kind));
        }
        if (json != null && json.visual_description != null && !json.visual_description.isBlank()) {
            tag.putString("visualDescription", snapshotText(json.visual_description, 384));
        }
        if (!specialBookModifier) {
            int textureResolution = json == null ? 16 : json.resolvedTextureResolution();
            tag.putInt("textureResolution", textureResolution);
            tag.putString("textureResolutionReason", json == null
                    ? "Legacy/default AICraft output; 16x16 inventory icon."
                    : json.resolvedTextureResolutionReason());
            tag.putString("textureResolutionStatus", "SELECTED");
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

        boolean brush = itemStack.getItem() instanceof BrushItem;
        boolean dynamicItem = itemStack.getItem() instanceof MainItem;
        boolean food = itemStack.getItem() instanceof MainFoodItem;

        if ("food".equals(requestedOutputKind) && !food) {
            throw new IllegalArgumentException(
                    "FOOD output was requested, but the selected implementation did not create an AICraft consumable.");
        }
        if ("brush".equals(requestedOutputKind) && !brush) {
            throw new IllegalArgumentException(
                    "BRUSH output was requested, but the selected implementation did not create a real BrushItem.");
        }
        if ("armor".equals(requestedOutputKind) && !armorTemplate) {
            throw new IllegalArgumentException(
                    "ARMOR output was requested, but the selected implementation did not create an AICraft armor item.");
        }

        if (dynamicItem && !brush && json != null) {
            putBooleanIfTrue(tag, "isPickaxe", json.is_suitable_for_breaking_stone || pickaxeShape);
            putBooleanIfTrue(tag, "isAxe", json.is_suitable_for_breaking_woods || axeShape);
            putBooleanIfTrue(tag, "isShovel", json.is_suitable_for_breaking_dirt || shovelShape);
            putBooleanIfTrue(tag, "isHoe", json.is_suitable_to_plow || hoeShape);
        }

        boolean functionalTool = dynamicItem && !brush && json != null
                && ((requiredToolShape && matchingMiningTemplate)
                || isFunctionalTool(json, pickaxeShape));
        if ("tool".equals(requestedOutputKind) && !functionalTool) {
            throw new IllegalArgumentException(
                    "TOOL output was requested, but no verified non-combat mining-tool implementation matched the recipe/template.");
        }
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

        if (ingredients != null && !specialBookModifier) {
            writeRecipeSnapshot(itemStack, ingredients, recipeShape, name,
                    json != null && json.is_shapeless_crafting,
                    json == null ? null : json.ingredient_plan);
        }

        ArmorAdapterResult armorAdapter = armorTemplate
                ? applyArmorTemplate(itemStack, ingredients, resolved.templateRegistryId(), recipeShape)
                : new ArmorAdapterResult(true, "");
        if ("armor".equals(requestedOutputKind) && !armorAdapter.verified()) {
            throw new IllegalArgumentException(
                    "ARMOR output was requested, but the selected armor implementation failed its exact equipment-slot/attribute checks: "
                            + armorAdapter.failureReason());
        }

        if (functionalTool) {
            itemStack.set(DataComponents.MAX_STACK_SIZE, 1);
            if (json.tier == null || !json.tier.equals("bedrock")) {
                int tierIndex = Byte.toUnsignedInt(getTier(json));
                Tier tier = Tiers.values()[Math.min(tierIndex, Tiers.values().length - 1)];
                itemStack.set(DataComponents.MAX_DAMAGE, tier.getUses());
                itemStack.set(DataComponents.DAMAGE, itemStack.getDamageValue());
            }
        }

        // Configure the output first, then transfer only compatible state.
        if (ingredients != null && !specialBookModifier) {
            transferCompatibleIngredientState(
                    itemStack, ingredients, resolved.templateRegistryId(), !armorTemplate);
        }
        if (ingredients != null) {
            transferEnchantments(itemStack, ingredients);
        }

        if (!(itemStack.getItem() instanceof AICraftGeneratedOutput generatedOutput)) {
            throw new IllegalStateException(
                    "Generated output Item must implement AICraftGeneratedOutput: "
                            + BuiltInRegistries.ITEM.getKey(itemStack.getItem()));
        }
        generatedOutput.initializeAICraftOutput(itemStack, id, name, json);

        String mechanicConcept = name + " "
                + (requiredEquipmentShape || armorTemplate ? "equipment armor attributes " : "")
                + (staffShape ? "staff use " : "")
                + (wandShape ? "wand casting " : "")
                + (json == null || json.mechanic_description == null ? "" : json.mechanic_description);
        ItemMechanicValidator.IdeaInspection conceptInspection =
                ItemMechanicValidator.inspectIdeaOnStack(mechanicConcept, itemStack, specialBookModifier);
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

        boolean hasDeclaredMechanicDescription = json != null
                && json.mechanic_description != null && !json.mechanic_description.isBlank();
        boolean adapterMechanicsVerified = armorTemplate
                ? armorAdapter.verified() : resolved.adapterMechanicsVerified();
        String adapterFailureReason = armorTemplate
                ? armorAdapter.failureReason() : resolved.adapterFailureReason();
        if (brushShape && !(itemStack.getItem() instanceof net.minecraft.world.item.BrushItem)) {
            adapterMechanicsVerified = false;
            adapterFailureReason = "MISSING — the recognized brush recipe requires a fresh output that inherits Minecraft BrushItem behavior.";
        }
        if (!armorTemplate && resolved.adapterId().startsWith("aicraft:dynamic_mining_tool")
                && functionalTool && requiredToolShape && matchingMiningTemplate) {
            // A matching native DiggerItem family must back the exact generated
            // MainItem behavior. This also covers modifier crafts without a
            // normal 3x3 silhouette when the selected template and result name
            // unambiguously identify the same mining-tool family.
            adapterMechanicsVerified = true;
            adapterFailureReason = "";
        } else if (!armorTemplate
                && resolved.adapterId().startsWith("aicraft:dynamic_mining_tool")
                && functionalTool && requiredToolShape) {
            adapterMechanicsVerified = false;
            adapterFailureReason = "MISSING — the selected DiggerItem template family does not match the requested recipe pattern.";
        }
        boolean requiresMechanic = decorativeFirework || conceptInspection.mechanicRequired() || requiredToolShape
                || requiredEquipmentShape || brushShape || armorTemplate || !adapterMechanicsVerified
                || (json != null && (json.requires_mechanic || declaredToolMechanic || json.is_edible))
                || hasDeclaredMechanicDescription;
        // A generic custom use/tick hook proves only that some custom behavior
        // exists. It cannot prove an unrecognized capability such as teleport,
        // storage semantics or an arbitrary mod-specific action. A non-empty
        // mechanic description is itself a requested capability declaration.
        boolean unknownMechanicRequest = !decorativeFirework && hasDeclaredMechanicDescription
                && !conceptInspection.mechanicRequired();
        boolean verified = decorativeFirework || (adapterMechanicsVerified
                && !unknownMechanicRequest
                && (!conceptInspection.mechanicRequired() || conceptInspection.mechanicVerified())
                && (requiredToolFeature == null || inspection.features().contains(requiredToolFeature))
                && (requiredEquipmentFeature == null || inspection.features().contains(requiredEquipmentFeature))
                && (requiredBrushFeature == null || inspection.features().contains(requiredBrushFeature))
                && (!declaredToolMechanic || (requiredToolShape && hasToolAction))
                && (json == null || !json.is_edible || hasConsumableBehavior)
                && (json == null || !json.requires_mechanic || inspection.hasMechanics()));

        boolean unknown = unknownMechanicRequest
                || (!verified && (conceptInspection.description().contains(": UNKNOWN —")
                || adapterFailureReason.startsWith("UNKNOWN")));
        // Re-read the live stack data because adapter/state-transfer helpers
        // may have appended provenance after the initial output metadata write.
        // Reusing the stale local 'tag' here would silently erase that evidence.
        CompoundTag finalCustomData = itemStack.getOrDefault(
                DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag finalTag = finalCustomData.getCompound("aicraft").copy();
        finalTag.putBoolean("mechanicRequired", requiresMechanic);
        finalTag.putBoolean("mechanicVerified", verified);
        finalTag.putString("mechanicStatus", !requiresMechanic ? "not_required"
                : verified ? "verified" : unknown ? "unknown" : "missing");
        finalTag.putString("mechanicDescription", requiresMechanic && verified
                ? decorativeFirework
                    ? "Creates a harmless decorative particle-burst firework. It is not a projectile and cannot cause damage."
                    : (conceptInspection.mechanicRequired() ? conceptInspection.description() : inspection.description())
                : "");
        finalTag.putString("mechanicFailureReason", requiresMechanic && !verified
                ? (unknownMechanicRequest
                    ? "UNKNOWN — this capability is not covered by the runtime mechanic validators; a generic class hook is not proof."
                    : !adapterMechanicsVerified ? adapterFailureReason
                    : conceptInspection.mechanicRequired() ? conceptInspection.description()
                    : "The selected implementation has no verifiable gameplay behavior or required item components.")
                : "");
        finalCustomData.put("aicraft", finalTag);
        itemStack.set(DataComponents.CUSTOM_DATA, CustomData.of(finalCustomData));

        Component displayName = Component.literal(name);
        if (requiresMechanic && !verified) displayName = displayName.copy().withStyle(ChatFormatting.RED);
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
                    : unknownMechanicRequest
                        ? "UNKNOWN — this capability is not covered by the runtime mechanic validators; a generic class hook is not proof."
                        : !adapterMechanicsVerified ? adapterFailureReason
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

    /**
     * Stores a bounded, structured snapshot of all nine real recipe slots on
     * the fresh AICraft output. This is provenance, not a reconstruction of
     * the source ItemStack and not proof that any transferred mechanic works.
     */
    private static void writeRecipeSnapshot(
            ItemStack output, ItemStackArray ingredients,
            RecipeShapeMatcher.Match recipeShape, String requestedName, boolean shapeless,
            List<ItemResult.IngredientPlanEntry> ingredientPlan) {
        if (output == null || output.isEmpty() || ingredients == null) return;

        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        aicraft.putInt("recipeSnapshotVersion", 2);
        aicraft.putString("recipeSnapshotSchema", "aicraft:recipe_snapshot_v2");
        aicraft.putString("recipeRequestedName", snapshotText(requestedName, 128));
        aicraft.putString("recipeShape", recipeShape == null ? "UNCLASSIFIED" : recipeShape.shapeName());
        aicraft.putString("recipeMaterialSummary",
                recipeShape == null ? "" : snapshotText(recipeShape.material(), 512));
        aicraft.putBoolean("recipeShapeless", shapeless);
        aicraft.putLong("recipeCapturedAtEpochMs", System.currentTimeMillis());
        boolean hasValidatedPlannerPlan = ingredientPlan != null && ingredientPlan.size() == 9;
        aicraft.putInt("ingredientPlanSchemaVersion", hasValidatedPlannerPlan ? 1 : 0);
        aicraft.putString("ingredientPlanStatus", hasValidatedPlannerPlan ? "VALIDATED" : "UNAVAILABLE");

        ListTag slots = new ListTag();
        int occupiedSlots = 0;
        boolean snapshotPartial = false;
        for (int index = 0; index < 9; index++) {
            CompoundTag slotData = new CompoundTag();
            slotData.putInt("slot", index);
            ItemResult.IngredientPlanEntry plannerEntry = findIngredientPlanEntry(ingredientPlan, index);
            if (plannerEntry != null) {
                slotData.putString("plannerRole", snapshotText(plannerEntry.role, 48));
                slotData.putString("plannerContribution", snapshotText(plannerEntry.contribution, 48));
                slotData.putString("plannerRationale", snapshotText(plannerEntry.rationale, 180));
            } else {
                slotData.putString("plannerRole", "UNAVAILABLE");
                slotData.putString("plannerContribution", "UNAVAILABLE");
            }
            ItemStack source = ingredients.items[index];
            if (source == null || source.isEmpty()) {
                slotData.putString("status", "EMPTY");
                slotData.putString("role", "EMPTY");
                slots.add(slotData);
                continue;
            }

            occupiedSlots++;
            slotData.putString("status", "PRESENT");
            var registryId = BuiltInRegistries.ITEM.getKey(source.getItem());
            if (registryId == null) {
                slotData.putString("registryId", "UNKNOWN");
                snapshotPartial = true;
            } else {
                slotData.putString("registryId", registryId.toString());
            }
            slotData.putString("itemClass", snapshotText(source.getItem().getClass().getName(), 256));
            slotData.putInt("count", source.getCount());
            slotData.putInt("damage", source.getDamageValue());
            slotData.putInt("maxDamage", source.getMaxDamage());
            slotData.putString("durabilityState", source.getMaxDamage() <= 0 ? "NOT_DAMAGEABLE"
                    : source.getDamageValue() == 0 ? "INTACT" : "DAMAGED");
            slotData.putString("role", RecipeShapeMatcher.roleForSlot(ingredients, recipeShape, index));

            ItemEnchantments activeEnchantments =
                    source.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            ItemEnchantments storedEnchantments =
                    source.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            slotData.putString("activeEnchantments",
                    snapshotText(activeEnchantments.toString(), 1024));
            slotData.putString("storedEnchantments",
                    snapshotText(storedEnchantments.toString(), 1024));
            slotData.put("activeEnchantmentsData", snapshotEnchantments(activeEnchantments));
            slotData.put("storedEnchantmentsData", snapshotEnchantments(storedEnchantments));

            try {
                slotData.putString("attributeModifiers", snapshotText(
                        String.valueOf(source.get(DataComponents.ATTRIBUTE_MODIFIERS)), 1024));
                slotData.putString("effectiveAttributeModifiers", snapshotText(
                        String.valueOf(source.getAttributeModifiers()), 1536));
            } catch (RuntimeException error) {
                slotData.putString("attributeModifiers", "UNKNOWN");
                slotData.putString("effectiveAttributeModifiers", "UNKNOWN");
                slotData.putString("attributeReadError", error.getClass().getSimpleName());
                snapshotPartial = true;
            }

            String components = String.valueOf(source.getComponents());
            slotData.putString("componentSummary", snapshotText(components, 2048));
            boolean componentSummaryTruncated = components.length() > 2048;
            slotData.putBoolean("componentSummaryTruncated", componentSummaryTruncated);
            snapshotPartial |= componentSummaryTruncated;

            CompoundTag sourceCustomData = source.getOrDefault(
                    DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            String customDataSummary = sourceCustomData.toString();
            slotData.putString("customDataSummary", snapshotText(customDataSummary, 2048));
            boolean customDataTruncated = customDataSummary.length() > 2048;
            slotData.putBoolean("customDataSummaryTruncated", customDataTruncated);
            if (sourceCustomData.isEmpty()) {
                slotData.putString("sourceCustomDataStatus", "EMPTY");
            } else if (!customDataTruncated && customDataSummary.length() <= 8192) {
                // Keep the exact NBT when reasonably bounded. This is stored
                // as provenance only; it is not applied to the new output.
                slotData.put("sourceCustomData", sourceCustomData);
                slotData.putString("sourceCustomDataStatus", "PRESERVED_NOT_APPLIED");
            } else {
                slotData.putString("sourceCustomDataStatus", "PARTIAL");
                slotData.putString("sourceCustomDataReason",
                        "Source CustomData exceeded the bounded provenance snapshot size.");
                snapshotPartial = true;
            }
            snapshotPartial |= customDataTruncated;

            try {
                IEnergyStorage energy = source.getCapability(Capabilities.EnergyStorage.ITEM);
                if (energy == null) {
                    slotData.putString("energyState", "NO_CAPABILITY");
                } else {
                    int stored = Math.max(0, energy.getEnergyStored());
                    int capacity = Math.max(0, energy.getMaxEnergyStored());
                    slotData.putString("energyState", stored > 0 ? "CHARGED" : "EMPTY");
                    slotData.putInt("energyStored", stored);
                    slotData.putInt("energyCapacity", capacity);
                    slotData.putBoolean("energyCanReceive", energy.canReceive());
                    slotData.putBoolean("energyCanExtract", energy.canExtract());
                }
            } catch (RuntimeException error) {
                slotData.putString("energyState", "UNKNOWN");
                slotData.putString("energyReadError", error.getClass().getSimpleName());
                snapshotPartial = true;
            }
            slots.add(slotData);
        }

        aicraft.put("recipeSlots", slots);
        aicraft.putInt("recipeSlotCount", 9);
        aicraft.putInt("recipeOccupiedSlots", occupiedSlots);
        aicraft.putString("recipeSnapshotStatus", snapshotPartial ? "PARTIAL" : "CAPTURED");
        root.put("aicraft", aicraft);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static ItemResult.IngredientPlanEntry findIngredientPlanEntry(
            List<ItemResult.IngredientPlanEntry> ingredientPlan, int slot) {
        if (ingredientPlan == null) return null;
        return ingredientPlan.stream()
                .filter(entry -> entry != null && entry.slot != null && entry.slot == slot)
                .findFirst().orElse(null);
    }

    private static ListTag snapshotEnchantments(ItemEnchantments enchantments) {
        ListTag entries = new ListTag();
        if (enchantments == null || enchantments.isEmpty()) return entries;
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);
            if (level <= 0) continue;
            CompoundTag entry = new CompoundTag();
            entry.putString("id", enchantment.unwrapKey()
                    .map(key -> key.location().toString()).orElse("UNKNOWN"));
            entry.putInt("level", level);
            entries.add(entry);
        }
        return entries;
    }

    private static String snapshotText(String value, int maxLength) {
        if (value == null) return "";
        String normalized = value.replace('\n', ' ').trim();
        if (normalized.length() <= maxLength) return normalized;
        return normalized.substring(0, maxLength) + "…";
    }

    private static String trimLore(String value) {
        if (value == null || value.isBlank()) return "No detailed mechanic evidence available.";
        String compact = value.replace('\n', ' ').trim();
        return compact.length() > 220 ? compact.substring(0, 217) + "..." : compact;
    }

    /**
     * Live runtime fixture for exact-template non-combat attribute transfer.
     * It verifies operational state on a new ItemStack, unsupported modifier
     * provenance, exact source slot attribution and fail-closed ambiguity.
     */
    public static boolean selfTestExactTemplateUtilityAttributeTransfer() {
        try {
            ItemStack stick = new ItemStack(Items.STICK);
            ItemAttributeModifiers stickModifiers = ItemAttributeModifiers.builder()
                    .add(Attributes.MOVEMENT_SPEED,
                            new AttributeModifier(ResourceLocation.fromNamespaceAndPath(
                                    "aicraft", "debug_movement_transfer"),
                                    0.125, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.MAX_HEALTH,
                            new AttributeModifier(ResourceLocation.fromNamespaceAndPath(
                                    "aicraft", "debug_unsupported_max_health"),
                                    2.0, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .build();
            stick.set(DataComponents.ATTRIBUTE_MODIFIERS, stickModifiers);

            // An unrelated second modifier-bearing ingredient must never be
            // merged when the exact selected template stack is present.
            ItemStack paper = new ItemStack(Items.PAPER);
            ItemAttributeModifiers paperModifiers = ItemAttributeModifiers.builder()
                    .add(Attributes.FLYING_SPEED,
                            new AttributeModifier(ResourceLocation.fromNamespaceAndPath(
                                    "aicraft", "debug_unrelated_flying_speed"),
                                    0.25, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND)
                    .build();
            paper.set(DataComponents.ATTRIBUTE_MODIFIERS, paperModifiers);

            ItemStackArray exactRecipe = new ItemStackArray();
            exactRecipe.items[0] = stick;
            exactRecipe.items[1] = paper;
            ItemResult exactDesign = new ItemResult();
            exactDesign.implementation_type = "item";
            exactDesign.implementation_id = "minecraft:stick";
            exactDesign.output_kind = "item";
            exactDesign.special_book_operation = "none";
            ItemStack exactOutput = makeItem(
                    exactDesign, "debug_exact_template_utility_attributes",
                    "Debug Utility Attributes", exactRecipe);
            ItemAttributeModifiers applied = exactOutput.getAttributeModifiers();
            boolean freshAICraftOutput = !exactOutput.isEmpty()
                    && exactOutput.getItem() != Items.STICK
                    && MainItem.isMainItem(exactOutput)
                    && "minecraft:stick".equals(MainItem.getAICraftData(exactOutput)
                            .getString("templateRegistryId"));
            boolean movementApplied = applied.modifiers().containsAll(stickModifiers.modifiers().stream()
                    .filter(entry -> entry.attribute().equals(Attributes.MOVEMENT_SPEED))
                    .toList());
            boolean unsupportedNotApplied = applied.modifiers().stream()
                    .noneMatch(entry -> entry.attribute().equals(Attributes.MAX_HEALTH));
            boolean unrelatedNotApplied = applied.modifiers().stream()
                    .noneMatch(entry -> entry.attribute().equals(Attributes.FLYING_SPEED));
            boolean appliedOutcome = hasTransferOutcome(
                    exactOutput, "attribute_modifiers", "APPLIED", 0, "minecraft:stick");
            boolean unsupportedOutcome = hasTransferOutcome(
                    exactOutput, "attribute_modifiers_unsupported", "PRESERVED_NOT_APPLIED",
                    0, "minecraft:stick");

            // No selected template is present here and two different
            // modifier-bearing ingredients exist. Neither one may be guessed.
            ItemStack ambiguousStick = new ItemStack(Items.STICK);
            ambiguousStick.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
                    .add(Attributes.MOVEMENT_SPEED,
                            new AttributeModifier(ResourceLocation.fromNamespaceAndPath(
                                    "aicraft", "debug_ambiguous_movement"),
                                    0.1, AttributeModifier.Operation.ADD_VALUE),
                            EquipmentSlotGroup.MAINHAND).build());
            ItemStack ambiguousFeather = new ItemStack(Items.FEATHER);
            ambiguousFeather.set(DataComponents.ATTRIBUTE_MODIFIERS, paperModifiers);
            ItemStackArray ambiguousRecipe = new ItemStackArray();
            ambiguousRecipe.items[0] = ambiguousStick;
            ambiguousRecipe.items[1] = ambiguousFeather;
            ItemResult ambiguousDesign = new ItemResult();
            ambiguousDesign.implementation_type = "item";
            ambiguousDesign.implementation_id = "minecraft:iron_ingot";
            ambiguousDesign.output_kind = "item";
            ambiguousDesign.special_book_operation = "none";
            ItemStack ambiguousOutput = makeItem(
                    ambiguousDesign, "debug_ambiguous_template_utility_attributes",
                    "Debug Ambiguous Attributes", ambiguousRecipe);
            boolean ambiguousOutcome = hasTransferOutcome(
                    ambiguousOutput, "attribute_modifiers", "UNKNOWN", -1, "UNKNOWN");
            boolean ambiguousNotApplied = ambiguousOutput.getAttributeModifiers().modifiers().stream()
                    .noneMatch(entry -> entry.attribute().equals(Attributes.MOVEMENT_SPEED)
                            || entry.attribute().equals(Attributes.FLYING_SPEED));

            return freshAICraftOutput && movementApplied && unsupportedNotApplied
                    && unrelatedNotApplied && appliedOutcome && unsupportedOutcome
                    && ambiguousOutcome && ambiguousNotApplied;
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static boolean hasTransferOutcome(
            ItemStack stack, String field, String status, int sourceSlot, String sourceRegistryId) {
        if (stack == null || stack.isEmpty()) return false;
        CompoundTag data = MainItem.getAICraftData(stack);
        ListTag outcomes = data.getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND);
        for (int i = 0; i < outcomes.size(); i++) {
            CompoundTag outcome = outcomes.getCompound(i);
            if (field.equals(outcome.getString("field"))
                    && status.equals(outcome.getString("status"))
                    && sourceSlot == outcome.getInt("sourceSlot")
                    && sourceRegistryId.equals(outcome.getString("sourceRegistryId"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Live registry/runtime fixture for /aicraft debug selftest.
     * This must run after Minecraft and mod registries are loaded.
     */
    public static boolean selfTestArmorAdapters() {
        try {
            if (!selfTestArmorAdapter("minecraft:iron_helmet", "AICraft Test Helmet",
                    EquipmentSlot.HEAD, new int[]{0, 1, 2, 3, 5}, ItemInit.MAIN_HELMET.get())) return false;
            if (!selfTestArmorAdapter("minecraft:iron_chestplate", "AICraft Test Chestplate",
                    EquipmentSlot.CHEST, new int[]{0, 2, 3, 4, 5, 6, 7, 8}, ItemInit.MAIN_CHESTPLATE.get())) return false;
            if (!selfTestArmorAdapter("minecraft:iron_leggings", "AICraft Test Leggings",
                    EquipmentSlot.LEGS, new int[]{0, 1, 2, 3, 5, 6, 8}, ItemInit.MAIN_LEGGINGS.get())) return false;
            if (!selfTestArmorAdapter("minecraft:iron_boots", "AICraft Test Boots",
                    EquipmentSlot.FEET, new int[]{0, 2, 3, 5}, ItemInit.MAIN_BOOTS.get())) return false;

            // Verify that an armor template with a different native slot can
            // never turn a valid helmet-shaped recipe green.
            ItemStack mismatch = makeItem(selfTestArmorResult("minecraft:iron_boots"),
                    "aicraft_armor_debug_mismatch", "AICraft Test Helmet",
                    new ItemStackArray(selfTestArmorGrid(new int[]{0, 1, 2, 3, 5})));
            if (!(mismatch.getItem() instanceof ArmorItem mismatchArmor)
                    || mismatchArmor.getEquipmentSlot() != EquipmentSlot.FEET) return false;
            CompoundTag mismatchData = MainItem.getAICraftData(mismatch);
            if (!"missing".equals(mismatchData.getString("mechanicStatus"))
                    || !"MISSING".equals(mismatchData.getString("equipmentStatus"))
                    || !mismatchData.getString("equipmentFailureReason").contains("recipe requests head")) {
                return false;
            }

            return !GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_HELMET.get())
                    && !GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_CHESTPLATE.get())
                    && !GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_LEGGINGS.get())
                    && !GeneratedItemClassRegistry.isAllowedItemImplementation(ItemInit.MAIN_BOOTS.get());
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static boolean selfTestArmorAdapter(
            String templateId, String name, EquipmentSlot expectedSlot,
            int[] occupiedSlots, Item expectedAICraftItem) {
        ItemStack output = makeItem(selfTestArmorResult(templateId),
                "aicraft_armor_debug_" + expectedSlot.getName(), name,
                new ItemStackArray(selfTestArmorGrid(occupiedSlots)));
        if (!(output.getItem() instanceof AICraftArmorItem)
                || !(output.getItem() instanceof ArmorItem armor)) return false;

        Item template = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(templateId)).orElse(null);
        if (template == null || !(template instanceof ArmorItem templateArmor)
                || output.getItem() == template || output.getItem() != expectedAICraftItem) return false;
        if (armor.getEquipmentSlot() != expectedSlot || !MainItem.isMainItem(output)) return false;
        if (output.getMaxDamage() <= 0 || output.getDamageValue() != 0
                || output.getOrDefault(DataComponents.MAX_STACK_SIZE, 64) != 1) return false;
        if (output.getAttributeModifiers() == null
                || output.getAttributeModifiers().modifiers().isEmpty()) return false;

        AICraftArmorItem armorOutput = (AICraftArmorItem) output.getItem();
        if (armorOutput.getEnchantmentValue(output) != templateArmor.getEnchantmentValue()) return false;
        if (!armorOutput.isValidRepairItem(output, new ItemStack(Items.IRON_INGOT))) return false;

        CompoundTag data = MainItem.getAICraftData(output);
        if (!"verified".equals(data.getString("mechanicStatus"))
                || !"APPLIED".equals(data.getString("equipmentStatus"))
                || !expectedSlot.getName().equals(data.getString("equipmentSlot"))
                || !templateId.equals(data.getString("equipmentTemplateRegistryId"))
                || data.getInt("equipmentTemplateEnchantmentValue") != templateArmor.getEnchantmentValue()
                || !"TEMPLATE_REPAIR_RULES_DELEGATED".equals(data.getString("equipmentRepairSemantics"))) {
            return false;
        }

        // The final mechanic-status write must preserve the nine-slot snapshot.
        ListTag slots = data.getList("recipeSlots", net.minecraft.nbt.Tag.TAG_COMPOUND);
        if (data.getInt("recipeSnapshotVersion") != 2
                || !data.getString("recipeSnapshotSchema").equals("aicraft:recipe_snapshot_v2")
                || !data.getString("recipeSnapshotStatus").equals("CAPTURED")
                || slots.size() != 9 || data.getInt("recipeSlotCount") != 9
                || data.getInt("recipeOccupiedSlots") != occupiedSlots.length) {
            return false;
        }
        boolean[] expectedOccupied = new boolean[9];
        for (int slot : occupiedSlots) expectedOccupied[slot] = true;
        for (int slotIndex = 0; slotIndex < 9; slotIndex++) {
            CompoundTag slot = slots.getCompound(slotIndex);
            if (slot.getInt("slot") != slotIndex) return false;
            if (expectedOccupied[slotIndex]) {
                if (!"PRESENT".equals(slot.getString("status"))
                        || !"minecraft:iron_ingot".equals(slot.getString("registryId"))
                        || !"ARMOR_MATERIAL".equals(slot.getString("role"))
                        || slot.getInt("count") != 1
                        || !slot.contains("activeEnchantmentsData", net.minecraft.nbt.Tag.TAG_LIST)
                        || !slot.contains("storedEnchantmentsData", net.minecraft.nbt.Tag.TAG_LIST)) {
                    return false;
                }
            } else if (!"EMPTY".equals(slot.getString("status"))
                    || !"EMPTY".equals(slot.getString("role"))) {
                return false;
            }
        }
        return true;
    }

    private static ItemResult selfTestArmorResult(String templateId) {
        ItemResult result = new ItemResult();
        result.implementation_type = "item";
        result.implementation_id = templateId;
        result.item_class = templateId;
        result.special_book_operation = "none";
        result.texture_resolution = 16;
        result.texture_resolution_reason = "Default Minecraft inventory-scale 16x16 icon.";
        return result;
    }

    private static ItemStack[] selfTestArmorGrid(int[] occupiedSlots) {
        ItemStack[] grid = new ItemStack[9];
        java.util.Arrays.fill(grid, ItemStack.EMPTY);
        for (int slot : occupiedSlots) grid[slot] = new ItemStack(Items.IRON_INGOT);
        return grid;
    }

    private record ArmorAdapterResult(boolean verified, String failureReason) {
    }

    private static ArmorAdapterResult applyArmorTemplate(
            ItemStack target, ItemStackArray ingredients, String templateRegistryId,
            RecipeShapeMatcher.Match recipeShape) {
        Item templateItem = null;
        ResourceLocation templateId = ResourceLocation.tryParse(
                templateRegistryId == null ? "" : templateRegistryId);
        if (templateId != null) {
            templateItem = BuiltInRegistries.ITEM.getOptional(templateId).orElse(null);
        }
        if (!(templateItem instanceof ArmorItem templateArmor)
                || !(target.getItem() instanceof ArmorItem outputArmor)) {
            return recordArmorFailure(target, templateRegistryId,
                    "MISSING — selected template/output is not a supported ArmorItem.");
        }

        EquipmentSlot expectedSlot = recipeShape == null ? null : switch (recipeShape.shapeName()) {
            case "Helmet" -> EquipmentSlot.HEAD;
            case "Chestplate" -> EquipmentSlot.CHEST;
            case "Leggings" -> EquipmentSlot.LEGS;
            case "Boots" -> EquipmentSlot.FEET;
            default -> null;
        };
        EquipmentSlot templateSlot = templateArmor.getEquipmentSlot();
        EquipmentSlot outputSlot = outputArmor.getEquipmentSlot();

        if (expectedSlot == null) {
            return recordArmorFailure(target, templateRegistryId,
                    "MISSING — no supported 3x3 helmet/chestplate/leggings/boots pattern was recognized.");
        }
        if (templateSlot != expectedSlot || outputSlot != expectedSlot) {
            return recordArmorFailure(target, templateRegistryId,
                    "MISSING — recipe requests " + expectedSlot.getName()
                            + " but selected template/output slot is " + templateSlot.getName() + ".");
        }

        ItemStack exactIngredient = findTemplateIngredient(ingredients, templateRegistryId);
        boolean actualIngredientState = !exactIngredient.isEmpty();
        ItemStack source = actualIngredientState ? exactIngredient : new ItemStack(templateArmor);

        ItemAttributeModifiers modifiers;
        try {
            modifiers = source.getAttributeModifiers();
        } catch (RuntimeException error) {
            return recordArmorFailure(target, templateRegistryId,
                    "UNKNOWN — armor attributes could not be read from the selected template stack.");
        }
        if (modifiers == null || modifiers.modifiers().isEmpty()) {
            return recordArmorFailure(target, templateRegistryId,
                    "MISSING — selected armor template exposes no effective armor attribute modifiers.");
        }

        int maxDamage = source.getMaxDamage();
        if (maxDamage <= 0) {
            return recordArmorFailure(target, templateRegistryId,
                    "MISSING — selected armor template has no usable durability component.");
        }

        target.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
        target.set(DataComponents.MAX_DAMAGE, maxDamage);
        target.set(DataComponents.MAX_STACK_SIZE, 1);

        // Durability and cosmetic stack state are transferred only from the
        // exact selected armor ItemStack when it is an actual ingredient.
        // A default template probe establishes the output baseline only.
        if (actualIngredientState) {
            target.set(DataComponents.DAMAGE, Math.max(0, Math.min(maxDamage, source.getDamageValue())));
            if (source.has(DataComponents.DYED_COLOR)) {
                target.set(DataComponents.DYED_COLOR, source.get(DataComponents.DYED_COLOR));
            }
            if (source.has(DataComponents.TRIM)) {
                target.set(DataComponents.TRIM, source.get(DataComponents.TRIM));
            }
        } else {
            target.set(DataComponents.DAMAGE, 0);
        }

        ItemAttributeModifiers applied = target.getAttributeModifiers();
        if (applied == null || applied.modifiers().isEmpty()) {
            return recordArmorFailure(target, templateRegistryId,
                    "MISSING — output does not expose the transferred effective armor attributes.");
        }

        int visualLayers = templateArmor.getMaterial().value().layers().size();
        String visualStatus = visualLayers == 0 ? "OUTPUT_FALLBACK_LAYER"
                : visualLayers == 1 ? "TEMPLATE_LAYER_APPLIED"
                : "PARTIAL_EXTRA_TEMPLATE_LAYERS_NOT_TRANSFERRED";
        writeArmorProvenance(target, "APPLIED", templateSlot.getName(),
                templateRegistryId, actualIngredientState ? "ACTUAL_RECIPE_STACK" : "TEMPLATE_DEFAULT_STACK",
                applied.modifiers().size(), maxDamage, visualLayers, visualStatus, "");
        recordTransferOutcome(target, ingredients, "armor_attributes", "APPLIED", source,
                "Effective armor modifiers: " + modifiers.modifiers().size(),
                "Effective armor modifiers: " + applied.modifiers().size(),
                "The dedicated AICraft armor adapter installed the selected template's effective modifiers on the new output.",
                "aicraft:armor");
        recordTransferOutcome(target, ingredients, "armor_max_durability", "APPLIED", source,
                "Max damage " + maxDamage, "Max damage " + target.getMaxDamage(),
                "The dedicated AICraft armor adapter installed the selected armor template durability.",
                "aicraft:armor");
        if (actualIngredientState && source.has(DataComponents.DYED_COLOR)) {
            recordTransferOutcome(target, ingredients, "armor_dyed_color", "APPLIED", source,
                    String.valueOf(source.get(DataComponents.DYED_COLOR)),
                    String.valueOf(target.get(DataComponents.DYED_COLOR)),
                    "The exact selected armor ingredient's dye state was copied.",
                    "aicraft:armor");
        } else {
            recordTransferOutcome(target, ingredients, "armor_dyed_color", "MISSING", source,
                    "No dye state from an exact recipe ingredient", "No dyed color applied",
                    "The selected armor stack in the recipe has no dyed-color component.",
                    "aicraft:armor");
        }
        if (actualIngredientState && source.has(DataComponents.TRIM)) {
            recordTransferOutcome(target, ingredients, "armor_trim", "APPLIED", source,
                    String.valueOf(source.get(DataComponents.TRIM)),
                    String.valueOf(target.get(DataComponents.TRIM)),
                    "The exact selected armor ingredient's trim state was copied.",
                    "aicraft:armor");
        } else {
            recordTransferOutcome(target, ingredients, "armor_trim", "MISSING", source,
                    "No trim state from an exact recipe ingredient", "No trim applied",
                    "The selected armor stack in the recipe has no trim component.",
                    "aicraft:armor");
        }
        return new ArmorAdapterResult(true, "");
    }

    private static ArmorAdapterResult recordArmorFailure(
            ItemStack target, String templateRegistryId, String reason) {
        String status = reason != null && reason.startsWith("UNKNOWN") ? "UNKNOWN" : "MISSING";
        writeArmorProvenance(target, status, "", templateRegistryId, "UNVERIFIED",
                0, 0, 0, "NOT_VERIFIED", reason);
        return new ArmorAdapterResult(false, reason);
    }

    private static void writeArmorProvenance(
            ItemStack target, String status, String slot, String templateRegistryId,
            String stateSource, int attributeCount, int maxDamage, int visualLayers,
            String visualStatus, String reason) {
        if (target == null || target.isEmpty()) return;
        CompoundTag root = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        aicraft.putString("equipmentAdapterId", "aicraft:armor");
        aicraft.putString("equipmentStatus", status);
        aicraft.putString("equipmentSlot", slot == null ? "" : slot);
        aicraft.putString("equipmentTemplateRegistryId",
                templateRegistryId == null ? "" : templateRegistryId);
        aicraft.putString("equipmentStateSource", stateSource == null ? "" : stateSource);
        aicraft.putInt("equipmentAttributeCount", attributeCount);
        aicraft.putInt("equipmentMaxDamage", maxDamage);
        Item templateItem = templateRegistryId == null || templateRegistryId.isBlank()
                ? null : BuiltInRegistries.ITEM.getOptional(
                        ResourceLocation.tryParse(templateRegistryId)).orElse(null);
        int templateEnchantmentValue = templateItem == null ? 0 : templateItem.getEnchantmentValue();
        aicraft.putInt("equipmentTemplateEnchantmentValue", templateEnchantmentValue);
        aicraft.putString("equipmentRepairSemantics",
                templateItem instanceof ArmorItem ? "TEMPLATE_REPAIR_RULES_DELEGATED" : "UNKNOWN");
        aicraft.putInt("equipmentVisualLayerCount", visualLayers);
        aicraft.putString("equipmentVisualStatus", visualStatus == null ? "" : visualStatus);
        aicraft.putString("equipmentFailureReason", reason == null ? "" : reason);
        root.put("aicraft", aicraft);
        target.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    /**
     * Transfers compatible state from recipe ingredients into the fresh
     * AICraft output. The original source stack is never returned as output.
     * Foreign capability data remains provenance only until an output adapter
     * explicitly implements the same capability.
     */
    private static void transferCompatibleIngredientState(
            ItemStack target, ItemStackArray ingredients, String templateRegistryId) {
        transferCompatibleIngredientState(target, ingredients, templateRegistryId, true);
    }

    private static void transferCompatibleIngredientState(
            ItemStack target, ItemStackArray ingredients, String templateRegistryId,
            boolean allowUnmatchedStateFallback) {
        if (target == null || target.isEmpty() || ingredients == null) return;

        ItemStack source = findUniqueTemplateIngredient(ingredients, templateRegistryId);
        boolean ambiguousStateSource = false;
        if (source.isEmpty() && allowUnmatchedStateFallback) {
            ItemStack onlyStatefulSource = ItemStack.EMPTY;
            int statefulSourceCount = 0;
            for (ItemStack candidate : ingredients.items) {
                if (candidate == null || candidate.isEmpty()) continue;
                boolean hasState = candidate.getDamageValue() > 0
                        || !candidate.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()
                        || candidate.has(DataComponents.CUSTOM_DATA)
                        || hasActiveAttributeModifiers(candidate);
                if (hasState) {
                    statefulSourceCount++;
                    onlyStatefulSource = candidate;
                }
            }
            // Never attribute state from an arbitrary first ingredient. A
            // fallback is valid only when exactly one stateful source exists.
            if (statefulSourceCount == 1) {
                source = onlyStatefulSource;
            } else if (statefulSourceCount > 1) {
                ambiguousStateSource = true;
                recordTransferOutcome(target, ingredients, "ingredient_state_source",
                        "UNKNOWN", null, "Multiple stateful ingredients", "No source selected",
                        "Multiple stateful ingredients; source selection is ambiguous.",
                        "aicraft:state_transfer");
            }
        }

        if (!source.isEmpty()) {
            if (source.getMaxDamage() > 0 && target.getMaxDamage() > 0) {
                double remaining = (double) Math.max(0, source.getMaxDamage() - source.getDamageValue())
                        / source.getMaxDamage();
                int targetDamage = (int) Math.round(target.getMaxDamage() * (1.0 - remaining));
                int appliedDamage = Math.max(0, Math.min(target.getMaxDamage(), targetDamage));
                target.set(DataComponents.DAMAGE, appliedDamage);
                recordTransferOutcome(target, ingredients, "durability", "APPLIED", source,
                        "Damage " + source.getDamageValue() + "/" + source.getMaxDamage(),
                        "Damage " + appliedDamage + "/" + target.getMaxDamage(),
                        "Durability ratio was mapped to the generated output's maximum durability.",
                        "aicraft:state_transfer");
            } else if (source.getMaxDamage() > 0) {
                recordTransferOutcome(target, ingredients, "durability", "PRESERVED_NOT_APPLIED", source,
                        "Damage " + source.getDamageValue() + "/" + source.getMaxDamage(),
                        "Output is not damageable",
                        "The source has durability state, but the selected output adapter has no durability component.",
                        "aicraft:state_transfer");
            } else {
                recordTransferOutcome(target, ingredients, "durability", "MISSING", source,
                        "No damageable source state", "not_applicable",
                        "The selected source ingredient is not damageable.",
                        "aicraft:state_transfer");
            }

            if (source.has(DataComponents.CUSTOM_DATA)) {
                CompoundTag root = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                CompoundTag targetAicraft = root.getCompound("aicraft").copy();
                CompoundTag sourceSnapshot = source.getOrDefault(
                        DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                targetAicraft.put("sourceCustomData", sourceSnapshot);
                root.put("aicraft", targetAicraft);
                target.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
                recordTransferOutcome(target, ingredients, "custom_data", "PRESERVED_NOT_APPLIED", source,
                        snapshotText(sourceSnapshot.toString(), 512), "Stored under aicraft.sourceCustomData",
                        "Source CustomData is retained as provenance only; arbitrary mod data is not applied to a different item class.",
                        "aicraft:state_transfer");
            } else {
                recordTransferOutcome(target, ingredients, "custom_data", "MISSING", source,
                        "No source CustomData", "not_applicable",
                        "The selected source ingredient has no CustomData component.",
                        "aicraft:state_transfer");
            }

            if (!(target.getItem() instanceof ArmorItem)) {
                transferExactTemplateUtilityAttributeModifiers(
                        target, ingredients, source, templateRegistryId);
            }
        } else {
            String sourceStatus = ambiguousStateSource ? "UNKNOWN" : "MISSING";
            String sourceReason = ambiguousStateSource
                    ? "Multiple stateful ingredients were present; no source was selected."
                    : "No exact template ingredient or unique stateful ingredient was found.";
            recordTransferOutcome(target, ingredients, "durability", sourceStatus, null,
                    "No unambiguous state source", "not_applied", sourceReason,
                    "aicraft:state_transfer");
            recordTransferOutcome(target, ingredients, "custom_data", sourceStatus, null,
                    "No unambiguous state source", "not_applied", sourceReason,
                    "aicraft:state_transfer");
            if (!(target.getItem() instanceof ArmorItem)) {
                recordTransferOutcome(target, ingredients, "attribute_modifiers", sourceStatus, null,
                        "No unambiguous state source", "not_applied", sourceReason,
                        "aicraft:state_transfer");
            }
        }

        transferEnergyState(target, ingredients, templateRegistryId);
    }

    /**
     * Empty/default ATTRIBUTE_MODIFIERS components are not state. Inspection
     * failures remain stateful/UNKNOWN so the fallback never selects another
     * ingredient by guessing.
     */
    private static boolean hasActiveAttributeModifiers(ItemStack stack) {
        try {
            ItemAttributeModifiers modifiers = stack.getAttributeModifiers();
            return modifiers != null && !modifiers.modifiers().isEmpty();
        } catch (RuntimeException error) {
            return true;
        }
    }

    /**
     * Select only one exact template stack. If multiple identical templates
     * exist, return EMPTY so the normal unique-state fallback can resolve a
     * single stateful stack or fail closed as ambiguous.
     */
    private static ItemStack findUniqueTemplateIngredient(
            ItemStackArray ingredients, String templateRegistryId) {
        if (ingredients == null || templateRegistryId == null || templateRegistryId.isBlank()) {
            return ItemStack.EMPTY;
        }
        ItemStack match = ItemStack.EMPTY;
        for (ItemStack candidate : ingredients.items) {
            if (candidate == null || candidate.isEmpty()) continue;
            var key = BuiltInRegistries.ITEM.getKey(candidate.getItem());
            if (key == null || !templateRegistryId.equals(key.toString())) continue;
            if (!match.isEmpty()) return ItemStack.EMPTY;
            match = candidate;
        }
        return match;
    }

    /**
     * Transfers only the approved non-combat utility subset of active
     * modifiers, and only from the actual exact template ingredient. The new
     * output's own modifiers are merged rather than erased. Full source data is
     * retained for inspection, while unsupported entries remain inactive.
     */
    private static void transferExactTemplateUtilityAttributeModifiers(
            ItemStack target, ItemStackArray ingredients, ItemStack source, String templateRegistryId) {
        ItemAttributeModifiers sourceModifiers;
        try {
            sourceModifiers = source.getAttributeModifiers();
        } catch (RuntimeException error) {
            recordTransferOutcome(target, ingredients, "attribute_modifiers", "UNKNOWN", source,
                    "ATTRIBUTE_MODIFIERS inspection failed",
                    "No source attribute modifiers applied",
                    "The selected source attribute component could not be inspected: "
                            + error.getClass().getSimpleName(),
                    "aicraft:state_transfer");
            return;
        }

        if (sourceModifiers == null || sourceModifiers.modifiers().isEmpty()) {
            recordTransferOutcome(target, ingredients, "attribute_modifiers", "MISSING", source,
                    "No active source attribute modifiers", "not_applicable",
                    "The selected source has no active attribute modifiers; an empty default component is not state.",
                    "aicraft:state_transfer");
            return;
        }

        String sourceSnapshot = snapshotText(sourceModifiers.toString(), 768);
        CompoundTag root = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag targetAicraft = root.getCompound("aicraft").copy();
        targetAicraft.putString("sourceAttributeModifiers", sourceSnapshot);
        root.put("aicraft", targetAicraft);
        target.set(DataComponents.CUSTOM_DATA, CustomData.of(root));

        List<ItemAttributeModifiers.Entry> transferable = new ArrayList<>();
        List<ItemAttributeModifiers.Entry> unsupported = new ArrayList<>();
        for (ItemAttributeModifiers.Entry entry : sourceModifiers.modifiers()) {
            ResourceLocation attributeId = BuiltInRegistries.ATTRIBUTE.getKey(entry.attribute().value());
            if (attributeId != null
                    && TRANSFERABLE_NON_COMBAT_ATTRIBUTE_IDS.contains(attributeId.toString())) {
                transferable.add(entry);
            } else {
                unsupported.add(entry);
            }
        }

        boolean exactTemplateSource = !templateRegistryId.isBlank()
                && BuiltInRegistries.ITEM.getKey(source.getItem()) != null
                && templateRegistryId.equals(BuiltInRegistries.ITEM.getKey(source.getItem()).toString())
                && findIngredientSlot(ingredients, source) >= 0;
        if (!exactTemplateSource) {
            recordTransferOutcome(target, ingredients, "attribute_modifiers", "PRESERVED_NOT_APPLIED", source,
                    sourceSnapshot, "Stored as sourceAttributeModifiers",
                    "Active modifiers are operationally transferable only from the exact selected template ingredient; this source was not that template.",
                    "aicraft:state_transfer");
        } else if (transferable.isEmpty()) {
            recordTransferOutcome(target, ingredients, "attribute_modifiers", "PRESERVED_NOT_APPLIED", source,
                    sourceSnapshot, "No approved utility modifier applied",
                    "The source modifiers are active but none belongs to the non-combat utility allowlist.",
                    "aicraft:state_transfer");
        } else {
            try {
                ItemAttributeModifiers outputModifiers = target.getAttributeModifiers();
                List<ItemAttributeModifiers.Entry> mergedEntries =
                        new ArrayList<>(outputModifiers.modifiers());
                for (ItemAttributeModifiers.Entry incoming : transferable) {
                    if (!mergedEntries.contains(incoming)) {
                        mergedEntries.add(incoming);
                    }
                }
                ItemAttributeModifiers merged = new ItemAttributeModifiers(
                        List.copyOf(mergedEntries),
                        outputModifiers.showInTooltip() || sourceModifiers.showInTooltip());
                target.set(DataComponents.ATTRIBUTE_MODIFIERS, merged);

                ItemAttributeModifiers applied = target.getAttributeModifiers();
                if (applied == null || !applied.modifiers().containsAll(transferable)) {
                    throw new IllegalStateException(
                            "The target ItemStack did not retain every approved utility modifier after application.");
                }
                recordTransferOutcome(target, ingredients, "attribute_modifiers", "APPLIED", source,
                        snapshotText(transferable.toString(), 512),
                        snapshotText(transferable.toString(), 512),
                        "Approved non-combat utility modifiers from the exact selected template were merged onto the fresh AICraft output and read back successfully.",
                        "aicraft:exact_template_utility_attributes");
            } catch (RuntimeException error) {
                recordTransferOutcome(target, ingredients, "attribute_modifiers", "UNKNOWN", source,
                        snapshotText(transferable.toString(), 512),
                        "No verified modifier application",
                        "The approved modifiers could not be read back from the target ItemStack: "
                                + error.getClass().getSimpleName(),
                        "aicraft:exact_template_utility_attributes");
            }
        }

        if (!unsupported.isEmpty()) {
            recordTransferOutcome(target, ingredients, "attribute_modifiers_unsupported",
                    "PRESERVED_NOT_APPLIED", source,
                    snapshotText(unsupported.toString(), 512),
                    "Stored as sourceAttributeModifiers only",
                    "Non-allowlisted modifiers are retained for inspection but are not operationally transferred.",
                    "aicraft:state_transfer");
        }
    }

    /**
     * Appends a bounded, field-level result for an attempted ingredient-state
     * transfer. APPLIED is reserved for data that is present on the live output;
     * provenance-only copies must use PRESERVED_NOT_APPLIED.
     */
    private static void recordTransferOutcome(
            ItemStack target, ItemStackArray ingredients, String field, String status,
            ItemStack source, String sourceValue, String outputValue, String reason, String adapterId) {
        if (target == null || target.isEmpty()) return;
        CompoundTag root = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        ListTag outcomes = aicraft.getList("transferOutcomes", net.minecraft.nbt.Tag.TAG_COMPOUND);
        if (outcomes.size() >= 128) {
            aicraft.putBoolean("transferOutcomesTruncated", true);
            root.put("aicraft", aicraft);
            target.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
            return;
        }

        CompoundTag entry = new CompoundTag();
        entry.putString("field", snapshotText(field, 96));
        entry.putString("status", status);
        entry.putString("adapterId", snapshotText(adapterId, 128));
        entry.putInt("sourceSlot", findIngredientSlot(ingredients, source));
        String sourceId = "UNKNOWN";
        if (source != null && !source.isEmpty()) {
            var key = BuiltInRegistries.ITEM.getKey(source.getItem());
            if (key != null) sourceId = key.toString();
        }
        entry.putString("sourceRegistryId", sourceId);
        entry.putString("sourceValue", snapshotText(sourceValue, 512));
        entry.putString("outputValue", snapshotText(outputValue, 512));
        entry.putString("reason", snapshotText(reason, 768));
        outcomes.add(entry);
        aicraft.put("transferOutcomes", outcomes);
        aicraft.putInt("transferOutcomeVersion", 1);
        root.put("aicraft", aicraft);
        target.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static int findIngredientSlot(ItemStackArray ingredients, ItemStack source) {
        if (ingredients == null || source == null || source.isEmpty()) return -1;
        for (int slot = 0; slot < ingredients.items.length; slot++) {
            ItemStack candidate = ingredients.items[slot];
            if (candidate == source) return slot;
        }
        return -1;
    }

    private static ItemStack findTemplateIngredient(ItemStackArray ingredients, String templateRegistryId) {
        if (ingredients == null || templateRegistryId == null || templateRegistryId.isBlank()) {
            return ItemStack.EMPTY;
        }
        for (ItemStack candidate : ingredients.items) {
            if (candidate == null || candidate.isEmpty()) continue;
            var key = BuiltInRegistries.ITEM.getKey(candidate.getItem());
            if (key != null && templateRegistryId.equals(key.toString())) return candidate;
        }
        return ItemStack.EMPTY;
    }

    /**
     * Selects energy only from the exact selected template stack, or from the
     * sole energy-bearing ingredient. Multiple unrelated energy inputs are
     * ambiguous and therefore UNKNOWN rather than silently summed.
     */
    private static void transferEnergyState(
            ItemStack target, ItemStackArray ingredients, String templateRegistryId) {
        // Duplicate exact template stacks are not an implicit priority rule.
        // Fall back to the unique energy-bearing ingredient or UNKNOWN instead.
        ItemStack selectedStack = findUniqueTemplateIngredient(ingredients, templateRegistryId);
        IEnergyStorage selectedStorage = null;
        boolean inspectionUnknown = false;

        if (!selectedStack.isEmpty()) {
            try {
                selectedStorage = selectedStack.getCapability(Capabilities.EnergyStorage.ITEM);
            } catch (RuntimeException error) {
                inspectionUnknown = true;
            }
        }

        if (selectedStorage == null) {
            ItemStack onlyStack = ItemStack.EMPTY;
            IEnergyStorage onlyStorage = null;
            int energySourceCount = 0;
            for (ItemStack candidate : ingredients.items) {
                if (candidate == null || candidate.isEmpty()) continue;
                try {
                    IEnergyStorage candidateStorage = candidate.getCapability(Capabilities.EnergyStorage.ITEM);
                    if (candidateStorage != null) {
                        energySourceCount++;
                        onlyStack = candidate;
                        onlyStorage = candidateStorage;
                    }
                } catch (RuntimeException error) {
                    inspectionUnknown = true;
                }
            }
            if (energySourceCount == 1) {
                selectedStack = onlyStack;
                selectedStorage = onlyStorage;
            } else if (energySourceCount > 1) {
                AICraftEnergyStorage.markUnknown(target,
                        "More than one energy-bearing ingredient was present and none matched the selected template.");
                writeEnergyProvenance(target, "UNKNOWN", "Ambiguous multiple energy inputs.", false);
                recordTransferOutcome(target, ingredients, "energy", "UNKNOWN", null,
                        "Multiple energy-bearing ingredients", "No charge applied",
                        "Multiple unrelated energy sources exist and none matches the selected template.",
                        "aicraft:energy_storage");
                return;
            }
        }

        // If the selected template itself exposes EnergyStorage but is not in
        // the recipe, use only its empty default capability to establish the
        // adapter's capacity. It never supplies a fabricated charge.
        if (selectedStorage == null && templateRegistryId != null && !templateRegistryId.isBlank()) {
            var templateKey = net.minecraft.resources.ResourceLocation.tryParse(templateRegistryId);
            var templateItem = templateKey == null ? null
                    : BuiltInRegistries.ITEM.getOptional(templateKey).orElse(null);
            if (templateItem != null) {
                try {
                    ItemStack templateProbe = new ItemStack(templateItem);
                    selectedStorage = templateProbe.getCapability(Capabilities.EnergyStorage.ITEM);
                    if (selectedStorage != null) selectedStack = templateProbe;
                } catch (RuntimeException error) {
                    inspectionUnknown = true;
                }
            }
        }

        if (selectedStorage == null) {
            if (inspectionUnknown) {
                AICraftEnergyStorage.markUnknown(target, "EnergyStorage capability inspection threw an exception.");
                writeEnergyProvenance(target, "UNKNOWN", "EnergyStorage capability inspection failed.", false);
                recordTransferOutcome(target, ingredients, "energy", "UNKNOWN", null,
                        "Capability inspection failed", "No charge applied",
                        "EnergyStorage capability inspection threw an exception.",
                        "aicraft:energy_storage");
            } else {
                AICraftEnergyStorage.markMissing(target, "No selected template or unambiguous recipe ingredient exposes EnergyStorage.");
                writeEnergyProvenance(target, "NO_CAPABILITY", "No EnergyStorage source was found.", false);
                recordTransferOutcome(target, ingredients, "energy", "MISSING", null,
                        "No EnergyStorage capability", "No energy capability",
                        "Neither the selected template nor an unambiguous ingredient exposes EnergyStorage.",
                        "aicraft:energy_storage");
            }
            return;
        }

        try {
            int capacity = Math.max(0, selectedStorage.getMaxEnergyStored());
            int stored = Math.max(0, Math.min(capacity, selectedStorage.getEnergyStored()));
            if (capacity <= 0) {
                AICraftEnergyStorage.markMissing(target, "The selected EnergyStorage reports zero capacity.");
                writeEnergyProvenance(target, "MISSING", "EnergyStorage capacity is zero.", false);
                recordTransferOutcome(target, ingredients, "energy", "MISSING", selectedStack,
                        "Capacity 0", "No EnergyStorage configured",
                        "The selected EnergyStorage reports zero capacity.",
                        "aicraft:energy_storage");
                return;
            }
            AICraftEnergyStorage.configure(
                    target, capacity, stored, selectedStorage.canReceive(), selectedStorage.canExtract());
            writeEnergyProvenance(target, "TRANSFERRED",
                    "Transferred from " + BuiltInRegistries.ITEM.getKey(selectedStack.getItem()),
                    true);
            boolean energyCameFromRecipeIngredient = findIngredientSlot(ingredients, selectedStack) >= 0;
            recordTransferOutcome(target, ingredients, "energy_capacity", "APPLIED", selectedStack,
                    String.valueOf(capacity), "Capacity " + capacity + " FE",
                    "The selected template capability capacity was configured on the new output ItemStack.",
                    "aicraft:energy_storage");
            recordTransferOutcome(target, ingredients, "energy_charge",
                    energyCameFromRecipeIngredient ? "APPLIED" : "MISSING",
                    selectedStack, stored + "/" + capacity + " FE",
                    energyCameFromRecipeIngredient ? "Stored " + stored + "/" + capacity + " FE"
                            : "No energy-bearing ingredient charge was present; template capability only",
                    energyCameFromRecipeIngredient
                            ? "Stored energy was copied from the exact selected recipe ingredient or sole unambiguous energy ingredient."
                            : "No recipe ingredient supplied charge. The template's default capability configured capacity only; there was no source charge to transfer.",
                    "aicraft:energy_storage");
        } catch (RuntimeException error) {
            AICraftEnergyStorage.markUnknown(target,
                    "EnergyStorage values could not be read: " + error.getClass().getSimpleName());
            writeEnergyProvenance(target, "UNKNOWN",
                    "Source capability value read failed.", false);
            recordTransferOutcome(target, ingredients, "energy", "UNKNOWN", selectedStack,
                    "Capability read failed", "No energy state applied",
                    "EnergyStorage values could not be read from the selected source.",
                    "aicraft:energy_storage");
        }
    }

    private static void writeEnergyProvenance(ItemStack target, String state, String source, boolean operational) {
        CompoundTag root = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        aicraft.putString("sourceEnergyState", state);
        aicraft.putString("sourceEnergyDescription", source == null ? "" : source);
        aicraft.putBoolean("sourceEnergyOperationallyTransferred", operational);
        root.put("aicraft", aicraft);
        target.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static void mergeCompatibleEnchantments(ItemStack target, ItemEnchantments incoming) {
        if (target == null || target.isEmpty() || incoming == null || incoming.isEmpty()) return;

        // Minecraft 1.21.1 has no ENCHANTABLE data component. A generated
        // AICraft tool becomes enchantable through its real tool flag,
        // MAX_STACK_SIZE=1 and MAX_DAMAGE set earlier in this method. If this
        // particular output cannot store enchants, retain provenance only.
        if (!EnchantmentHelper.canStoreEnchantments(target)) {
            storeEnchantmentsAsProvenance(target, incoming,
                    "Output adapter is not a damageable, single-stack enchantable item.");
            return;
        }

        ItemEnchantments.Mutable merged = new ItemEnchantments.Mutable(
                target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        boolean changed = false;
        for (Holder<Enchantment> enchantment : incoming.keySet()) {
            int level = incoming.getLevel(enchantment);
            // An enchantment already present must not conflict with itself.
            // Exclude the current key while checking compatibility so a higher
            // level can be merged rather than being reduced to provenance only.
            var otherEnchantments = merged.keySet().stream()
                    .filter(existing -> !existing.equals(enchantment))
                    .toList();
            if (level > 0 && target.supportsEnchantment(enchantment)
                    && EnchantmentHelper.isEnchantmentCompatible(otherEnchantments, enchantment)) {
                merged.upgrade(enchantment, level);
                changed = true;
            } else if (level > 0) {
                storeSingleEnchantmentAsProvenance(target, enchantment, level,
                        "The generated output does not support this enchantment.");
            }
        }
        if (changed) target.set(DataComponents.ENCHANTMENTS, merged.toImmutable());
    }

    private static void storeEnchantmentsAsProvenance(
            ItemStack target, ItemEnchantments enchantments, String reason) {
        if (enchantments == null || enchantments.isEmpty()) return;
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            int level = enchantments.getLevel(enchantment);
            if (level > 0) storeSingleEnchantmentAsProvenance(target, enchantment, level, reason);
        }
    }

    private static void storeSingleEnchantmentAsProvenance(
            ItemStack target, Holder<Enchantment> enchantment, int level, String reason) {
        CompoundTag root = target.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        ListTag snapshot = aicraft.getList("sourceEnchantments", net.minecraft.nbt.Tag.TAG_COMPOUND);
        CompoundTag entry = new CompoundTag();
        String id = enchantment.unwrapKey()
                .map(key -> key.location().toString()).orElse("UNKNOWN");
        entry.putString("id", id);
        entry.putInt("level", level);
        entry.putString("status", "PRESERVED_NOT_APPLIED");
        entry.putString("reason", reason == null ? "" : reason);
        snapshot.add(entry);
        aicraft.put("sourceEnchantments", snapshot);
        aicraft.putBoolean("sourceEnchantmentsOperational", false);
        root.put("aicraft", aicraft);
        target.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static void recordEnchantmentOutcomes(
            ItemStack target, ItemStackArray ingredients, ItemStack source,
            ItemEnchantments incoming, ItemEnchantments before, String fieldPrefix) {
        ItemEnchantments applied = target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (incoming == null || incoming.isEmpty()) return;
        for (Holder<Enchantment> enchantment : incoming.keySet()) {
            int level = incoming.getLevel(enchantment);
            if (level <= 0) continue;
            String enchantmentId = enchantment.unwrapKey()
                    .map(key -> key.location().toString()).orElse("UNKNOWN");
            int previousLevel = before == null ? 0 : before.getLevel(enchantment);
            int appliedLevel = applied.getLevel(enchantment);
            boolean newlyApplied = appliedLevel >= level && previousLevel < level;
            String outcome = newlyApplied ? "APPLIED" : "PRESERVED_NOT_APPLIED";
            String reason = newlyApplied
                    ? "The generated output gained this compatible enchantment from the selected source."
                    : appliedLevel >= level
                        ? "The output already had this enchantment at the same or a higher level; this source did not add it."
                        : "The output rejected this enchantment; its source record remains provenance-only.";
            recordTransferOutcome(target, ingredients, fieldPrefix + enchantmentId,
                    outcome, source, enchantmentId + " " + level,
                    appliedLevel > 0 ? enchantmentId + " " + appliedLevel : "Not applied to output",
                    reason, "aicraft:enchantments");
        }
    }

    private static void recordStoredEnchantmentsNotApplied(
            ItemStack target, ItemStackArray ingredients, ItemStack source, ItemEnchantments stored) {
        if (stored == null || stored.isEmpty()) return;
        for (Holder<Enchantment> enchantment : stored.keySet()) {
            int level = stored.getLevel(enchantment);
            if (level <= 0) continue;
            String enchantmentId = enchantment.unwrapKey()
                    .map(key -> key.location().toString()).orElse("UNKNOWN");
            recordTransferOutcome(target, ingredients, "stored_enchantment:" + enchantmentId,
                    "PRESERVED_NOT_APPLIED", source,
                    enchantmentId + " " + level,
                    "Not installed on output",
                    "Stored enchantments are not converted into active enchantments during an ordinary craft.",
                    "aicraft:enchantments");
        }
    }

    private static void transferEnchantments(ItemStack target, ItemStackArray ingredients) {
        if (target == null || target.isEmpty() || ingredients == null) return;

        if (ingredients.hasBookModifierWithTarget()) {
            ItemStack baseTarget = ingredients.getBookModifierTargetReference();
            if (!baseTarget.isEmpty()) {
                ItemEnchantments incoming = baseTarget.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                ItemEnchantments before = target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                mergeCompatibleEnchantments(target, incoming);
                recordEnchantmentOutcomes(target, ingredients, baseTarget, incoming, before, "enchantment:");
            }
            ItemStack book = ingredients.getEnchantedBookModifierReference();
            if (!book.isEmpty()) {
                ItemEnchantments stored = book.getOrDefault(
                        DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
                ItemEnchantments before = target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                mergeCompatibleEnchantments(target, stored);
                recordEnchantmentOutcomes(target, ingredients, book, stored, before, "stored_enchantment:");
            }
            return;
        }

        // An enchanted tool or item used as a crafting ingredient contributes
        // its compatible active enchantments to the new AICraft output.
        for (ItemStack source : ingredients.items) {
            if (source == null || source.isEmpty()) continue;
            ItemEnchantments stored = source.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
            recordStoredEnchantmentsNotApplied(target, ingredients, source, stored);
            ItemEnchantments incoming = source.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            if (incoming.isEmpty()) continue;
            ItemEnchantments before = target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            mergeCompatibleEnchantments(target, incoming);
            recordEnchantmentOutcomes(target, ingredients, source, incoming, before, "enchantment:");
        }
    }

    private static String inferMiningShapeFromTemplate(String templateRegistryId, String requestedName) {
        if (templateRegistryId == null || templateRegistryId.isBlank()
                || requestedName == null || requestedName.isBlank()) return null;
        for (String shape : List.of("Pickaxe", "Axe", "Shovel", "Hoe")) {
            if (RecipeShapeMatcher.matchesRequestedShape(shape, requestedName)
                    && isCompatibleMiningTemplate(templateRegistryId, shape)) {
                return shape;
            }
        }
        return null;
    }

    private static boolean isCompatibleMiningTemplate(String templateRegistryId, String shapeName) {
        if (templateRegistryId == null || templateRegistryId.isBlank() || shapeName == null) return false;
        ResourceLocation templateId = ResourceLocation.tryParse(templateRegistryId);
        Item template = templateId == null ? null
                : BuiltInRegistries.ITEM.getOptional(templateId).orElse(null);
        if (template == null) return false;
        return switch (shapeName) {
            case "Pickaxe" -> template instanceof net.minecraft.world.item.PickaxeItem;
            case "Axe" -> template instanceof net.minecraft.world.item.AxeItem;
            case "Shovel" -> template instanceof net.minecraft.world.item.ShovelItem;
            case "Hoe" -> template instanceof net.minecraft.world.item.HoeItem;
            default -> false;
        };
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
