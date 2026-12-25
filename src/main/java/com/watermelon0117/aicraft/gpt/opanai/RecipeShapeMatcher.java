package com.watermelon0117.aicraft.gpt.opanai;

import com.watermelon0117.aicraft.common.ItemStackArray;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.ItemAbilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class RecipeShapeMatcher {
    private static final String[] MATERIAL_TAGS = {
            "c:ingots", "forge:ingots", "c:ores", "forge:ores",
            "c:gems", "forge:gems", "c:raw_materials", "forge:raw_materials",
            "c:nuggets", "forge:nuggets", "c:dusts", "forge:dusts",
            "c:storage_blocks", "forge:storage_blocks", "c:plates", "forge:plates",
            "c:materials", "forge:materials", "c:stones", "forge:stones"
    };

    private static final List<Map.Entry<String, String>> PATTERNS = List.of(
            Map.entry("Pickaxe", "III S  S "),
            Map.entry("Axe", "II IS  S "),
            Map.entry("Axe", " II SI S "),
            // Name-constrained magic tool archetypes. They intentionally use a
            // focus + shaft layout; request-aware matching distinguishes these
            // from a visually similar shovel recipe.
            Map.entry("Staff", "C   S   S"),
            Map.entry("Wand", " C  S    "),
            Map.entry("Shovel", " I  S  S "),
            // Vanilla archaeology brush: feather/bristle, copper-like core, stick handle.
            Map.entry("Brush", " F  I  S "),
            Map.entry("Hoe", "II  S  S "),
            Map.entry("Hoe", " II S  S "),
            Map.entry("Helmet", "IIII I   "),
            Map.entry("Chestplate", "I IIIIIII"),
            Map.entry("Leggings", "IIII II I"),
            Map.entry("Boots", "I II I   ")
    );

    public record Match(String shapeName, String material) {}

    private RecipeShapeMatcher() {}

    /** Stack-aware matcher used by generation. Material identity and tags
     * are read from real ItemStacks instead of guessing from display names. */
    public static Match match(ItemStackArray recipe) {
        return recipe == null ? null : match(recipe.items);
    }

    /**
     * Match a structural pattern only when it also agrees with the requested
     * result concept. A visually tool-shaped recipe is not automatically a
     * tool when the player asks for a book, decoration, or another item.
     */
    public static Match match(ItemStackArray recipe, String requestedResultName) {
        return recipe == null ? null : match(recipe.items, requestedResultName);
    }

    public static Match match(ItemStack[] grid, String requestedResultName) {
        if (grid == null || grid.length != 9) return null;

        // Search the requested family first. This prevents a staff recipe that
        // shares a silhouette with a shovel from being misclassified by pattern
        // declaration order. The result name must explicitly request the family.
        for (Map.Entry<String, String> entry : PATTERNS) {
            if (!matchesRequestedShape(entry.getKey(), requestedResultName)) continue;
            for (String shifted : shiftPattern(entry.getValue())) {
                String material = tryMatchStacks(grid, shifted);
                if (!material.isEmpty()) return new Match(entry.getKey(), material);
            }
        }
        Match structural = match(grid);
        return structural != null && matchesRequestedShape(structural.shapeName(), requestedResultName)
                ? structural : null;
    }

    /**
     * Describes the semantic role of one exact 3x3 ingredient slot for the
     * already matched recipe shape. Unknown/unmatched slots are not guessed.
     */
    public static String roleForSlot(ItemStack[] grid, Match match, int slot) {
        if (grid == null || grid.length != 9 || slot < 0 || slot >= 9 || match == null) {
            return "UNCLASSIFIED";
        }
        ItemStack stack = grid[slot];
        if (stack == null || stack.isEmpty()) return "EMPTY";

        String shape = match.shapeName();
        if (shape.equals("Helmet") || shape.equals("Chestplate")
                || shape.equals("Leggings") || shape.equals("Boots")) {
            return "ARMOR_MATERIAL";
        }
        if (shape.equals("Staff") || shape.equals("Wand")) {
            return switch (patternCharacterForSlot(grid, shape, slot)) {
                case 'C' -> shape.equals("Staff") ? "STAFF_FOCUS" : "WAND_FOCUS";
                case 'S' -> shape.equals("Staff") ? "STAFF_SHAFT" : "WAND_HANDLE";
                default -> "INGREDIENT";
            };
        }
        if (shape.equals("Brush")) {
            return switch (patternCharacterForSlot(grid, shape, slot)) {
                case 'F' -> "BRUSH_BRISTLE";
                case 'I' -> "BRUSH_CORE_MATERIAL";
                case 'S' -> "HANDLE";
                default -> "INGREDIENT";
            };
        }

        if (shape.equals("Pickaxe") && matchMixedMaterialPickaxe(grid) != null) {
            if (slot == 0 || slot == 1 || slot == 2) return "TOOL_HEAD_MATERIAL";
            if (slot == 4 || slot == 7) return "HANDLE";
        }

        for (Map.Entry<String, String> entry : PATTERNS) {
            if (!entry.getKey().equals(shape)) continue;
            for (String shifted : shiftPattern(entry.getValue())) {
                if (!tryMatchStacks(grid, shifted).isEmpty()) {
                    return switch (shifted.charAt(slot)) {
                        case 'F' -> "BRUSH_BRISTLE";
                        case 'I' -> shape.equals("Brush") ? "BRUSH_CORE_MATERIAL" : "TOOL_MATERIAL";
                        case 'S' -> "HANDLE";
                        default -> "INGREDIENT";
                    };
                }
            }
        }
        return "INGREDIENT";
    }

    public static String roleForSlot(String[] grid, Match match, int slot) {
        if (grid == null || grid.length != 9 || slot < 0 || slot >= 9 || match == null) {
            return "UNCLASSIFIED";
        }
        if (isEmpty(grid[slot])) return "EMPTY";

        String shape = match.shapeName();
        if (shape.equals("Helmet") || shape.equals("Chestplate")
                || shape.equals("Leggings") || shape.equals("Boots")) {
            return "ARMOR_MATERIAL";
        }
        if (shape.equals("Staff") || shape.equals("Wand")) {
            return switch (patternCharacterForSlot(grid, shape, slot)) {
                case 'C' -> shape.equals("Staff") ? "STAFF_FOCUS" : "WAND_FOCUS";
                case 'S' -> shape.equals("Staff") ? "STAFF_SHAFT" : "WAND_HANDLE";
                default -> "INGREDIENT";
            };
        }
        if (shape.equals("Brush")) {
            return switch (patternCharacterForSlot(grid, shape, slot)) {
                case 'F' -> "BRUSH_BRISTLE";
                case 'I' -> "BRUSH_CORE_MATERIAL";
                case 'S' -> "HANDLE";
                default -> "INGREDIENT";
            };
        }

        if (shape.equals("Pickaxe") && matchMixedMaterialPickaxe(grid) != null) {
            if (slot == 0 || slot == 1 || slot == 2) return "TOOL_HEAD_MATERIAL";
            if (slot == 4 || slot == 7) return "HANDLE";
        }

        for (Map.Entry<String, String> entry : PATTERNS) {
            if (!entry.getKey().equals(shape)) continue;
            for (String shifted : shiftPattern(entry.getValue())) {
                if (!tryMatch(grid, shifted).isEmpty()) {
                    return switch (shifted.charAt(slot)) {
                        case 'I' -> "TOOL_MATERIAL";
                        case 'S' -> "HANDLE";
                        default -> "INGREDIENT";
                    };
                }
            }
        }
        return "INGREDIENT";
    }

    public static String roleForSlot(ItemStackArray recipe, Match match, int slot) {
        return recipe == null ? "UNCLASSIFIED" : roleForSlot(recipe.items, match, slot);
    }

    public static boolean matchesRequestedShape(String shapeName, String requestedResultName) {
        String shape = normalizeIntent(shapeName);
        String requested = normalizeIntent(requestedResultName);
        if (shape.isBlank() || requested.isBlank()) return false;
        String[] tokens = requested.split("\\s+");
        return switch (shape) {
            case "pickaxe" -> hasAnyPrefix(tokens, "pickaxe", "кирк");
            case "axe" -> hasAnyPrefix(tokens, "axe", "hatchet", "топор");
            case "shovel" -> hasAnyPrefix(tokens, "shovel", "spade", "лопат");
            case "hoe" -> hasAnyPrefix(tokens, "hoe", "мотыг");
            case "brush" -> hasAnyPrefix(tokens, "brush", "кист", "щетк");
            case "staff" -> hasAnyPrefix(tokens, "staff", "stave", "посох");
            case "wand" -> hasAnyPrefix(tokens, "wand", "magicrod", "жезл", "волшебнаяпалоч");
            case "helmet" -> hasAnyPrefix(tokens, "helmet", "helm", "headgear", "шлем", "каск");
            case "chestplate" -> hasAnyPrefix(tokens, "chestplate", "breastplate", "нагруд");
            case "leggings" -> hasAnyPrefix(tokens, "leggings", "pants", "greaves", "понож", "штаны");
            case "boots" -> hasAnyPrefix(tokens, "boots", "boot", "shoes", "сапог", "ботин", "обув");
            default -> false;
        };
    }

    private static boolean hasAnyPrefix(String[] tokens, String... prefixes) {
        for (String token : tokens) {
            for (String prefix : prefixes) {
                if (token.startsWith(prefix)) return true;
            }
        }
        return false;
    }

    private static String normalizeIntent(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replace('ё', 'е')
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }

    public static Match match(ItemStack[] grid) {
        if (grid == null || grid.length != 9) return null;

        Match mixedPickaxe = matchMixedMaterialPickaxe(grid);
        if (mixedPickaxe != null) return mixedPickaxe;

        for (Map.Entry<String, String> entry : PATTERNS) {
            for (String shifted : shiftPattern(entry.getValue())) {
                String material = tryMatchStacks(grid, shifted);
                if (!material.isEmpty()) return new Match(entry.getKey(), material);
            }
        }
        return null;
    }

    public static Match match(String[] grid, String requestedResultName) {
        if (grid == null || grid.length != 9) return null;
        for (Map.Entry<String, String> entry : PATTERNS) {
            if (!matchesRequestedShape(entry.getKey(), requestedResultName)) continue;
            for (String shifted : shiftPattern(entry.getValue())) {
                String material = tryMatch(grid, shifted);
                if (!material.isEmpty()) return new Match(entry.getKey(), material);
            }
        }
        Match structural = match(grid);
        return structural != null && matchesRequestedShape(structural.shapeName(), requestedResultName)
                ? structural : null;
    }

    public static Match match(String[] grid) {
        if (grid == null || grid.length != 9) return null;

        // A mixed-material pickaxe is valid: top row may contain three
        // different ores/metals/gems, while the two handle slots may use
        // any registered stick/rod/shaft/handle-like item.
        Match mixedPickaxe = matchMixedMaterialPickaxe(grid);
        if (mixedPickaxe != null) return mixedPickaxe;

        for (Map.Entry<String, String> entry : PATTERNS) {
            for (String shifted : shiftPattern(entry.getValue())) {
                String material = tryMatch(grid, shifted);
                if (!material.isEmpty()) return new Match(entry.getKey(), material);
            }
        }
        return null;
    }

    private static Match matchMixedMaterialPickaxe(String[] grid) {
        if (!isMaterialCandidate(grid[0]) || !isMaterialCandidate(grid[1]) || !isMaterialCandidate(grid[2])) return null;
        if (normalize(grid[0]).equals(normalize(grid[1]))
                || normalize(grid[0]).equals(normalize(grid[2]))
                || normalize(grid[1]).equals(normalize(grid[2]))) return null;
        if (!isEmpty(grid[3]) || !isStickLike(grid[4]) || !isEmpty(grid[5])
                || !isEmpty(grid[6]) || !isStickLike(grid[7]) || !isEmpty(grid[8])) {
            return null;
        }
        return new Match("Pickaxe", grid[0] + " + " + grid[1] + " + " + grid[2]);
    }

    private static Match matchMixedMaterialPickaxe(ItemStack[] grid) {
        if (!isMaterialCandidate(grid[0]) || !isMaterialCandidate(grid[1]) || !isMaterialCandidate(grid[2])) {
            return null;
        }
        Item first = grid[0].getItem();
        Item second = grid[1].getItem();
        Item third = grid[2].getItem();
        if (first == second || first == third || second == third) return null;

        if (!isEmpty(grid[3]) || !isStickLike(grid[4]) || !isEmpty(grid[5])
                || !isEmpty(grid[6]) || !isStickLike(grid[7]) || !isEmpty(grid[8])) {
            return null;
        }
        return new Match("Pickaxe", materialLabel(grid[0]) + " + "
                + materialLabel(grid[1]) + " + " + materialLabel(grid[2]));
    }

    private static String tryMatchStacks(ItemStack[] grid, String pattern) {
        Item firstMaterial = null;
        String firstLabel = "";
        for (int i = 0; i < 9; i++) {
            char expected = pattern.charAt(i);
            ItemStack actual = grid[i] == null ? ItemStack.EMPTY : grid[i];
            switch (expected) {
                case ' ' -> {
                    if (!actual.isEmpty()) return "";
                }
                case 'S' -> {
                    if (!isStickLike(actual)) return "";
                }
                case 'F' -> {
                    if (!isBrushBristle(actual)) return "";
                }
                case 'C' -> {
                    if (!isStaffFocusCandidate(actual)) return "";
                    if (firstMaterial == null) {
                        firstMaterial = actual.getItem();
                        firstLabel = materialLabel(actual);
                    }
                }
                case 'I' -> {
                    if (!isMaterialCandidate(actual)) return "";
                    if (firstMaterial == null) {
                        firstMaterial = actual.getItem();
                        firstLabel = materialLabel(actual);
                    } else if (actual.getItem() != firstMaterial) {
                        return "";
                    }
                }
            }
        }
        return firstLabel;
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.isEmpty();
    }

    private static String materialLabel(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        // Production stacks are registered; the class fallback also lets the
        // debug suite exercise arbitrary untagged Item implementations.
        return id == null ? stack.getItem().getClass().getName() : id.toString();
    }

    public record StaffWandPatternDiagnostics(
            String staffMatch, String staffFocusRole, String staffFirstShaftRole,
            String staffSecondShaftRole, boolean staffFocusAccepted, boolean staffShaftsAccepted,
            boolean staffRejectedAsShovel,
            String wandMatch, String wandFocusRole, String wandHandleRole,
            boolean wandFocusAccepted, boolean wandHandleAccepted, boolean wandRejectedAsShovel,
            boolean ordinaryFocusRejected, boolean activeAttributeFocusRejected,
            boolean focusHasAttributeComponent, boolean focusHasActiveAttributes) {
        public boolean passed() {
            return "Staff".equals(staffMatch)
                    && "STAFF_FOCUS".equals(staffFocusRole)
                    && "STAFF_SHAFT".equals(staffFirstShaftRole)
                    && "STAFF_SHAFT".equals(staffSecondShaftRole)
                    && staffFocusAccepted && staffShaftsAccepted && staffRejectedAsShovel
                    && "Wand".equals(wandMatch)
                    && "WAND_FOCUS".equals(wandFocusRole)
                    && "WAND_HANDLE".equals(wandHandleRole)
                    && wandFocusAccepted && wandHandleAccepted && wandRejectedAsShovel
                    && ordinaryFocusRejected && activeAttributeFocusRejected
                    && !focusHasActiveAttributes;
        }

        public String summary() {
            return "staff=" + staffMatch + "/" + staffFocusRole + "/"
                    + staffFirstShaftRole + "/" + staffSecondShaftRole
                    + "/focusAccepted=" + staffFocusAccepted
                    + "/shaftsAccepted=" + staffShaftsAccepted
                    + "/shovelRejected=" + staffRejectedAsShovel
                    + "; wand=" + wandMatch + "/" + wandFocusRole + "/" + wandHandleRole
                    + "/focusAccepted=" + wandFocusAccepted
                    + "/handleAccepted=" + wandHandleAccepted
                    + "/shovelRejected=" + wandRejectedAsShovel
                    + "; ordinaryFocusRejected=" + ordinaryFocusRejected
                    + "; activeAttributeFocusRejected=" + activeAttributeFocusRejected
                    + "; focusHasAttributeComponent=" + focusHasAttributeComponent
                    + "; focusHasActiveAttributes=" + focusHasActiveAttributes;
        }
    }

    /**
     * Live fixtures for the name-constrained staff and wand families.
     * A focus must be a recognized gem/crystal/metal, not an arbitrary item.
     * Empty default attribute components are allowed; effective modifiers and
     * unknown modifier reads remain rejected. Every negative case is exposed.
     */
    public static StaffWandPatternDiagnostics inspectStaffWandPatterns() {
        ItemStack[] staff = {
                new ItemStack(Items.AMETHYST_SHARD), ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.STICK)
        };
        Match staffMatch = match(staff, "Arcane Staff");
        String staffName = staffMatch == null ? "NONE" : staffMatch.shapeName();
        String staffFocus = staffMatch == null ? "NONE" : roleForSlot(staff, staffMatch, 0);
        String staffShaftA = staffMatch == null ? "NONE" : roleForSlot(staff, staffMatch, 4);
        String staffShaftB = staffMatch == null ? "NONE" : roleForSlot(staff, staffMatch, 8);
        boolean staffFocusAccepted = isStaffFocusCandidate(staff[0]);
        boolean staffShaftsAccepted = isStickLike(staff[4]) && isStickLike(staff[8]);
        boolean staffNotShovel = match(staff, "Iron Shovel") == null;

        ItemStack[] wand = {
                ItemStack.EMPTY, new ItemStack(Items.AMETHYST_SHARD), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        };
        Match wandMatch = match(wand, "Arcane Wand");
        String wandName = wandMatch == null ? "NONE" : wandMatch.shapeName();
        String wandFocus = wandMatch == null ? "NONE" : roleForSlot(wand, wandMatch, 1);
        String wandHandle = wandMatch == null ? "NONE" : roleForSlot(wand, wandMatch, 4);
        boolean wandFocusAccepted = isStaffFocusCandidate(wand[1]);
        boolean wandHandleAccepted = isStickLike(wand[4]);
        boolean wandNotShovel = match(wand, "Iron Shovel") == null;

        ItemStack[] invalidFocus = staff.clone();
        invalidFocus[0] = new ItemStack(Items.OAK_PLANKS);
        boolean rejectsOrdinaryFocus = match(invalidFocus, "Arcane Staff") == null;

        ItemStack activeAttributeFocus = new ItemStack(Items.AMETHYST_SHARD);
        activeAttributeFocus.set(DataComponents.ATTRIBUTE_MODIFIERS,
                ItemAttributeModifiers.builder().add(Attributes.MOVEMENT_SPEED,
                        new AttributeModifier(ResourceLocation.fromNamespaceAndPath(
                                "aicraft", "staff_focus_probe"), 0.05,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND).build());
        boolean rejectsActiveAttributeFocus = !isStaffFocusCandidate(activeAttributeFocus);

        return new StaffWandPatternDiagnostics(
                staffName, staffFocus, staffShaftA, staffShaftB,
                staffFocusAccepted, staffShaftsAccepted, staffNotShovel,
                wandName, wandFocus, wandHandle,
                wandFocusAccepted, wandHandleAccepted, wandNotShovel,
                rejectsOrdinaryFocus, rejectsActiveAttributeFocus,
                staff[0].has(DataComponents.ATTRIBUTE_MODIFIERS),
                hasActiveAttributeModifiers(staff[0]));
    }

    public static boolean selfTestStaffWandPatterns() {
        return inspectStaffWandPatterns().passed();
    }

    /** Explain which live ItemStack caused a mixed-material pickaxe fixture to fail. */
    public static String describeMixedMaterialPickaxeFixture(ItemStack[] grid) {
        if (grid == null || grid.length != 9) return "invalid-grid";
        StringBuilder report = new StringBuilder();
        for (int slot : new int[]{0, 1, 2, 4, 7}) {
            ItemStack stack = grid[slot] == null ? ItemStack.EMPTY : grid[slot];
            ResourceLocation id = stack.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!report.isEmpty()) report.append("; ");
            report.append("slot").append(slot).append('=')
                    .append(id == null ? "empty-or-unregistered" : id)
                    .append(stack.isEmpty() ? "" : (slot == 4 || slot == 7
                            ? " handle=" + isStickLike(stack)
                            : " head=" + isMaterialCandidate(stack)
                            + "|maxDamage=" + stack.getMaxDamage()
                            + "|tool=" + stack.has(DataComponents.TOOL)
                            + "|food=" + stack.has(DataComponents.FOOD)
                            + "|container=" + stack.has(DataComponents.CONTAINER)
                            + "|bundle=" + stack.has(DataComponents.BUNDLE_CONTENTS)
                            + "|attributeComponent=" + stack.has(DataComponents.ATTRIBUTE_MODIFIERS)
                            + "|activeAttributes=" + hasActiveAttributeModifiers(stack)));
        }
        report.append("; matched=").append(matchMixedMaterialPickaxe(grid) != null);
        return report.toString();
    }

    /**
     * Live registry-backed fixture for the vanilla archaeology brush recipe.
     * Called only after Minecraft registries and ItemStacks are initialized.
     */
    public static boolean selfTestBrushPattern() {
        ItemStack[] grid = {
                ItemStack.EMPTY, new ItemStack(Items.FEATHER), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.COPPER_INGOT), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY
        };
        Match match = match(grid, "Turquoise Brush");
        return match != null && "Brush".equals(match.shapeName())
                && "BRUSH_BRISTLE".equals(roleForSlot(grid, match, 1))
                && "BRUSH_CORE_MATERIAL".equals(roleForSlot(grid, match, 4))
                && "HANDLE".equals(roleForSlot(grid, match, 7))
                && match(grid, "Iron Shovel") == null;
    }

    /**
     * Staff/wand focus is intentionally narrower than a generic tool material.
     * A random ordinary item, food, tool or handle must not satisfy the focus
     * slot just because it occupies a one-cell pattern position.
     */
    private static boolean isStaffFocusCandidate(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isStickLike(stack)
                || stack.getMaxDamage() > 0
                || stack.has(DataComponents.TOOL)
                || stack.has(DataComponents.FOOD)
                || stack.has(DataComponents.CONTAINER)
                || stack.has(DataComponents.BUNDLE_CONTENTS)
                || hasActiveAttributeModifiers(stack)
                || stack.canPerformAction(ItemAbilities.PICKAXE_DIG)
                || stack.canPerformAction(ItemAbilities.AXE_DIG)
                || stack.canPerformAction(ItemAbilities.SHOVEL_DIG)
                || stack.canPerformAction(ItemAbilities.HOE_DIG)) {
            return false;
        }

        if (stack.is(Items.AMETHYST_SHARD)
                || stack.is(Items.DIAMOND)
                || stack.is(Items.EMERALD)
                || stack.is(Items.ENDER_PEARL)
                || stack.is(Items.QUARTZ)
                || stack.is(Items.PRISMARINE_CRYSTALS)
                || stack.is(Items.ECHO_SHARD)
                || stack.is(Items.BLAZE_POWDER)
                || hasAnyItemTag(stack, "c:gems", "forge:gems", "c:crystals", "forge:crystals",
                        "c:ingots", "forge:ingots", "c:plates", "forge:plates",
                        "c:raw_materials", "forge:raw_materials")) {
            return true;
        }

        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String identity = id == null ? "" : normalize(id.getPath());
        if (isStaffFocusMaterialName(identity)) return true;

        for (Class<?> type = stack.getItem().getClass();
                type != null && type != Item.class; type = type.getSuperclass()) {
            if (isStaffFocusMaterialName(normalize(type.getSimpleName()))) return true;
        }
        return false;
    }

    private static boolean isStaffFocusCandidate(String value) {
        String normalized = normalize(value);
        return !isEmpty(normalized) && !isStickLike(normalized)
                && isStaffFocusMaterialName(normalized);
    }

    private static boolean isStaffFocusMaterialName(String value) {
        return containsAny(value,
                "gem", "crystal", "shard", "pearl", "ingot", "alloy", "metal",
                "steel", "bronze", "copper", "iron", "gold", "silver",
                "diamond", "emerald", "amethyst", "quartz", "lapis", "ruby", "sapphire",
                "netherite", "titanium", "cobalt", "tin", "nickel", "zinc",
                "adamant", "mythril", "mithril", "orichalcum", "uranium",
                "cinnabar", "prismarine", "echo", "blaze_powder",
                "самоцвет", "кристалл", "осколок", "жемчуг", "слиток",
                "сплав", "металл", "сталь", "бронз", "мед", "желез",
                "золот", "серебр", "алмаз", "изумруд", "аметист", "лазур",
                "рубин", "сапфир", "незерит", "титан", "кобальт", "олов");
    }

    private static boolean isBrushBristle(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(Items.FEATHER)
                || hasAnyItemTag(stack, "c:feathers", "forge:feathers")) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) return false;
        String path = normalize(id.getPath());
        return containsAny(path, "feather", "bristle", "brush_head", "перо", "щетин");
    }

    private static boolean isBrushBristle(String value) {
        String normalized = normalize(value);
        return containsAny(normalized, "feather", "bristle", "brushhead", "перо", "щетин");
    }

    private static char patternCharacterForSlot(ItemStack[] grid, String shape, int slot) {
        if (grid == null || grid.length != 9 || slot < 0 || slot >= 9) return ' ';
        for (Map.Entry<String, String> entry : PATTERNS) {
            if (!entry.getKey().equals(shape)) continue;
            for (String shifted : shiftPattern(entry.getValue())) {
                if (!tryMatchStacks(grid, shifted).isEmpty()) return shifted.charAt(slot);
            }
        }
        return ' ';
    }

    private static char patternCharacterForSlot(String[] grid, String shape, int slot) {
        if (grid == null || grid.length != 9 || slot < 0 || slot >= 9) return ' ';
        for (Map.Entry<String, String> entry : PATTERNS) {
            if (!entry.getKey().equals(shape)) continue;
            for (String shifted : shiftPattern(entry.getValue())) {
                if (!tryMatch(grid, shifted).isEmpty()) return shifted.charAt(slot);
            }
        }
        return ' ';
    }

    private static boolean hasActiveAttributeModifiers(ItemStack stack) {
        try {
            var modifiers = stack.getAttributeModifiers();
            return modifiers != null && !modifiers.modifiers().isEmpty();
        } catch (RuntimeException error) {
            // Unknown attribute state is not safe evidence for a generic material.
            return true;
        }
    }

    private static boolean isMaterialCandidate(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isStickLike(stack)) return false;
        if (hasAnyItemTag(stack, MATERIAL_TAGS)) return true;

        if (stack.getItem() instanceof BlockItem blockItem) {
            var state = blockItem.getBlock().defaultBlockState();
            if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                    || state.is(BlockTags.MINEABLE_WITH_AXE)
                    || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                    || state.is(BlockTags.MINEABLE_WITH_HOE)
                    || state.is(BlockTags.NEEDS_STONE_TOOL)
                    || state.is(BlockTags.NEEDS_IRON_TOOL)
                    || state.is(BlockTags.NEEDS_DIAMOND_TOOL)) {
                return true;
            }
        }

        // If a mod does not publish common tags, accept material-like IDs only
        // when the stack itself is not a tool, food, wearable or storage item.
        if (stack.getMaxDamage() > 0 || stack.has(DataComponents.TOOL)
                || stack.has(DataComponents.FOOD)
                || stack.has(DataComponents.CONTAINER) || stack.has(DataComponents.BUNDLE_CONTENTS)
                || hasActiveAttributeModifiers(stack)
                || stack.canPerformAction(ItemAbilities.PICKAXE_DIG)
                || stack.canPerformAction(ItemAbilities.AXE_DIG)
                || stack.canPerformAction(ItemAbilities.SHOVEL_DIG)
                || stack.canPerformAction(ItemAbilities.HOE_DIG)) {
            return false;
        }

        // Three distinct registered Item identities in the exact pickaxe
        // head shape are stronger evidence than item-name heuristics. Modded
        // materials often use arbitrary IDs and publish no common tags.
        // Obvious tools, food, wearables, containers and handle items were
        // excluded above; other real registered stacks may be head materials.
        return true;
    }

    private static boolean isStickLike(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.is(Items.STICK)
                || hasAnyItemTag(stack, "c:rods", "forge:rods", "c:wooden_rods", "forge:wooden_rods")) {
            return true;
        }
        // Use tags, registered ID and implementation class only. A custom
        // display name must never turn an unrelated item into a crafting handle.
        String identity = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        String normalized = normalize(identity);
        if (containsAny(normalized, "stick", "rod", "shaft", "handle",
                "staff", "pole", "haft", "stave",
                "палк", "стерж", "древк", "рукоят", "жезл", "посох")) {
            return true;
        }
        for (Class<?> type = stack.getItem().getClass();
             type != null && type != Item.class; type = type.getSuperclass()) {
            String simpleName = normalize(type.getSimpleName());
            if (containsAny(simpleName, "stick", "rod", "shaft", "handle",
                    "staff", "pole", "haft", "stave")) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAnyItemTag(ItemStack stack, String... ids) {
        for (String id : ids) {
            int separator = id.indexOf(':');
            if (separator <= 0 || separator == id.length() - 1) continue;
            TagKey<Item> tag = TagKey.create(Registries.ITEM,
                    ResourceLocation.fromNamespaceAndPath(id.substring(0, separator), id.substring(separator + 1)));
            if (stack.is(tag)) return true;
        }
        return false;
    }

    private static String tryMatch(String[] grid, String pattern) {
        String firstMaterial = "";
        for (int i = 0; i < 9; i++) {
            char expected = pattern.charAt(i);
            String actual = grid[i] == null ? "empty" : grid[i];
            switch (expected) {
                case ' ' -> {
                    if (!isEmpty(actual)) return "";
                }
                case 'S' -> {
                    if (!isStickLike(actual)) return "";
                }
                case 'F' -> {
                    if (!isBrushBristle(actual)) return "";
                }
                case 'C' -> {
                    if (!isStaffFocusCandidate(actual)) return "";
                    if (firstMaterial.isEmpty()) firstMaterial = actual;
                }
                case 'I' -> {
                    if (!isMaterialLike(actual) || isStickLike(actual)) return "";
                    if (firstMaterial.isEmpty()) firstMaterial = actual;
                    else if (!actual.equals(firstMaterial)) return "";
                }
            }
        }
        return firstMaterial;
    }

    public static boolean isStickLike(String value) {
        String normalized = normalize(value);
        return normalized.contains("stick") || normalized.contains("rod")
                || normalized.contains("shaft") || normalized.contains("handle")
                || normalized.contains("staff") || normalized.contains("pole")
                || normalized.contains("haft");
    }


    /**
     * Modded materials have arbitrary names. The exact pickaxe silhouette is
     * strong enough evidence to accept any three different non-handle items.
     * Known material names remain supported, but are no longer a whitelist.
     */
    private static boolean isMaterialCandidate(String value) {
        return !isEmpty(value) && !isStickLike(value) && isMaterialLike(value);
    }

    public static boolean isMaterialLike(String value) {
        String normalized = normalize(value);
        if (isEmpty(normalized)) return false;
        return containsAny(normalized,
                "ingot", "ore", "gem", "diamond", "iron", "gold", "copper", "netherite",
                "crystal", "alloy", "metal", "steel", "bronze", "stone", "flint", "obsidian",
                "quartz", "wood", "plank", "bone", "emerald", "lapis", "amethyst", "ruby",
                "sapphire", "titanium", "silver", "cobalt", "tin", "lead", "ingot", "nugget",
                "dust", "raw", "material", "adamant", "mythril", "mithril", "orichalcum",
                "uranium", "nickel", "zinc", "cinnabar", "желез", "мед", "сталь", "камень",
                "дерев", "руд", "слиток", "самоцвет", "кристалл", "алмаз", "золот", "бронз",
                "титан", "серебр", "кобальт", "олов", "свинец");
    }

    private static boolean containsAny(String value, String... words) {
        for (String word : words) if (value.contains(word)) return true;
        return false;
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isBlank() || value.equalsIgnoreCase("empty");
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace('_', ' ').replace(':', ' ');
    }

    private static List<String> shiftPattern(String pattern) {
        List<String> output = new ArrayList<>(9);
        char[][] source = new char[3][3];
        for (int i = 0; i < 9; i++) source[i / 3][i % 3] = pattern.charAt(i);

        int minX = 3, minY = 3, maxX = -1, maxY = -1;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                if (source[y][x] != ' ') {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }

        int width = maxX - minX + 1;
        int height = maxY - minY + 1;
        char[][] shape = new char[height][width];
        for (int y = 0; y < height; y++) System.arraycopy(source[minY + y], minX, shape[y], 0, width);

        for (int dy = 0; dy <= 3 - height; dy++) {
            for (int dx = 0; dx <= 3 - width; dx++) {
                StringBuilder shifted = new StringBuilder("         ");
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        shifted.setCharAt((y + dy) * 3 + (x + dx), shape[y][x]);
                    }
                }
                output.add(shifted.toString());
            }
        }
        return output;
    }
}
