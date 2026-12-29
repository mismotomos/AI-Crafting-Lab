package com.mismotomos.aicraft.runtime;

import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Live bridge from the fully loaded Minecraft/NeoForge registries into the
 * independently authored, paged Stage 1 catalogue.
 *
 * Every registered Item and Block stays discoverable, including entries
 * without an output adapter. Discovery is deliberately separate from support:
 * unsupported templates remain visible with UNKNOWN/MISSING evidence and are
 * never silently removed from the candidate universe.
 */
public final class LiveTemplateCatalogBridge {
    private static final AtomicLong GENERATION = new AtomicLong();
    private static volatile Snapshot current;
    private static final Set<String> GAMEPLAY_OVERRIDE_METHODS = Set.of(
            "use", "useOn", "finishUsingItem", "inventoryTick", "onUseTick", "releaseUsing",
            "hurtEnemy", "mineBlock", "isCorrectToolForDrops", "getDestroySpeed", "canPerformAction",
            "interactLivingEntity", "onEntityItemUpdate", "canEquip", "canAttackBlock",
            "getFoodProperties", "getUseDuration", "getUseAnimation", "getEquipmentSlot",
            "onCraftedBy", "onDestroyed", "isDamageable", "getMaxDamage",
            "isRepairable", "isValidRepairItem");

    private LiveTemplateCatalogBridge() {
    }

    public static Snapshot current() {
        Snapshot value = current;
        if (value != null) return value;
        synchronized (LiveTemplateCatalogBridge.class) {
            value = current;
            if (value == null) current = value = build();
        }
        return value;
    }

    /** Rebuilds the registry snapshot after all mods have registered. */
    public static synchronized Snapshot refresh() {
        current = build();
        return current;
    }

    private static Snapshot build() {
        List<ExtensibleTemplateCatalog.Template> templates = new ArrayList<>();
        List<ExtensibleTemplateCatalog.Adapter> adapters = new ArrayList<>();
        List<ItemEvidence> items = new ArrayList<>();
        List<BlockEvidence> blocks = new ArrayList<>();
        Set<String> namespaces = new LinkedHashSet<>();
        List<String> genericItemTemplates = new ArrayList<>();

        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id == null || item == Items.AIR) continue;
            ItemStack probe = new ItemStack(item);
            Set<String> lineage = classLineage(item.getClass());
            Set<String> tags = itemTags(probe);
            Set<String> verified = itemSourceEvidence(item, probe);
            Set<String> unknown = itemUnknownEvidence(item, verified, tags);
            Set<String> roles = ingredientRoles(tags, id, item instanceof BlockItem);
            // Subclass identity alone is not proof of specialized gameplay:
            // many simple items only override display metadata. The generic
            // route accepts a registered item only when live components,
            // capabilities and known gameplay callbacks show no extra behavior.
            if (!(item instanceof BlockItem) && !(item instanceof Stage1GeneratedItem)
                    && (isKnownNeutralStage1Template(item)
                    || verified.isEmpty() && unknown.isEmpty()
                        && !hasCustomGameplayOverrides(item))) {
                genericItemTemplates.add(id.toString());
            }
            boolean placeable = item instanceof BlockItem blockItem
                    && blockItem.getBlock() != null
                    && blockItem.getBlock() != Blocks.AIR;

            templates.add(new ExtensibleTemplateCatalog.Template(
                    id.toString(), ExtensibleTemplateCatalog.RegistryKind.ITEM,
                    lineage, tags, verified, unknown, Set.of(), roles, false));

            items.add(new ItemEvidence(
                    id.toString(), id.getNamespace(), item.getClass().getName(), lineage,
                    tags, componentKeys(probe), safeComponents(probe),
                    safeAttributes(item, probe), probe.getMaxStackSize(),
                    probe.getMaxDamage(), probe.getDamageValue(),
                    probe.has(DataComponents.FOOD), verified, unknown));
            namespaces.add(id.getNamespace());
        }

        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (id == null || block == Blocks.AIR) continue;
            BlockState state = block.defaultBlockState();
            Item blockItem = block.asItem();
            boolean placeable = blockItem instanceof BlockItem && blockItem != Items.AIR;
            Set<String> lineage = classLineage(block.getClass());
            Set<String> tags = blockTags(state);
            Set<String> verified = blockSourceEvidence(block, state, placeable);
            Set<String> unknown = blockUnknownEvidence(block, verified);
            Set<String> roles = ingredientRoles(tags, id, placeable);

            templates.add(new ExtensibleTemplateCatalog.Template(
                    id.toString(), ExtensibleTemplateCatalog.RegistryKind.BLOCK,
                    lineage, tags, verified, unknown, Set.of(), roles, placeable));

            blocks.add(new BlockEvidence(
                    id.toString(), id.getNamespace(), block.getClass().getName(), lineage,
                    tags, state.toString(), state.getDestroySpeed(EmptyBlockGetter.INSTANCE, BlockPos.ZERO),
                    state.getLightEmission(), state.getSoundType().toString(),
                    state.getRenderShape().toString(), state.canOcclude(),
                    block instanceof EntityBlock, placeable,
                    placeable ? BuiltInRegistries.ITEM.getKey(blockItem).toString() : ""));
            namespaces.add(id.getNamespace());
        }

        // The adapter carries only ordinary Item behavior. It may use vanilla
        // or modded entries whose components/capabilities and gameplay callbacks
        // show no specialized mechanic; all other implementations remain visible.
        if (!genericItemTemplates.isEmpty()) {
            adapters.add(new ExtensibleTemplateCatalog.Adapter(
                    "aicraft:adapter/basic_item",
                    ExtensibleTemplateCatalog.RegistryKind.ITEM,
                    Set.copyOf(genericItemTemplates),
                    Set.of(),
                    Set.of("aicraft:item/standard"),
                    Set.of(), Set.of(), Set.of(),
                    Set.of(), Set.of(),
                    true, false));
        }

        templates.sort(Comparator.comparing(ExtensibleTemplateCatalog.Template::kind)
                .thenComparing(ExtensibleTemplateCatalog.Template::registryId));
        items.sort(Comparator.comparing(ItemEvidence::registryId));
        blocks.sort(Comparator.comparing(BlockEvidence::registryId));
        adapters.sort(Comparator.comparing(ExtensibleTemplateCatalog.Adapter::id));

        ExtensibleTemplateCatalog catalogue = new ExtensibleTemplateCatalog(templates, adapters);
        return new Snapshot(GENERATION.incrementAndGet(), catalogue,
                List.copyOf(items), List.copyOf(blocks), Set.copyOf(namespaces),
                Set.copyOf(genericItemTemplates));
    }

    private static Set<String> itemSourceEvidence(Item item, ItemStack probe) {
        Set<String> result = new LinkedHashSet<>();
        if (item instanceof BlockItem) result.add("minecraft:block/placeable_item");
        if (item instanceof BrushItem) result.add("minecraft:utility/archaeology_brushing");
        if (item instanceof PickaxeItem) result.add("minecraft:tool/pickaxe_mining");
        if (item instanceof AxeItem) result.add("minecraft:tool/axe_chopping");
        else if (item instanceof ShovelItem) result.add("minecraft:tool/shovel_mining");
        else if (item instanceof HoeItem) result.add("minecraft:tool/hoe_tilling");
        else if (item instanceof DiggerItem) result.add("minecraft:tool/digger_base");
        if (item instanceof ArmorItem) result.add("minecraft:equipment/wearable");
        if (item instanceof ElytraItem) {
            result.add("minecraft:equipment/wearable");
            result.add("minecraft:movement/elytra_flight");
        }
        if (probe.has(DataComponents.FOOD)) result.add("minecraft:consumable/eat");
        if (probe.has(DataComponents.ENCHANTMENTS)) result.add("minecraft:item/enchantable");
        if (probe.has(DataComponents.STORED_ENCHANTMENTS)) result.add("minecraft:item/stored_enchantments");
        if (probe.has(DataComponents.CUSTOM_DATA)) result.add("minecraft:item/custom_data_state");
        if (probe.has(DataComponents.CONTAINER)) result.add("minecraft:item/container_state");
        try {
            var modifiers = probe.get(DataComponents.ATTRIBUTE_MODIFIERS);
            if (modifiers != null && !modifiers.modifiers().isEmpty()) {
                result.add("minecraft:item/attribute_modifiers");
            }
        } catch (RuntimeException error) {
            result.add("aicraft:inspection/attribute_modifiers_unknown");
        }
        try {
            if (probe.getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM) != null) {
                result.add("neoforge:energy/storage_source");
            }
        } catch (RuntimeException ignored) {
            // The evidence descriptor below records uncertainty instead of failing
            // the complete registry scan because one mod capability throws.
            result.add("aicraft:inspection/energy_unknown");
        }
        return Set.copyOf(result);
    }

    private static Set<String> itemUnknownEvidence(Item item, Set<String> verified, Set<String> tags) {
        Set<String> unknown = new LinkedHashSet<>();
        if (!(item instanceof BlockItem) && !verified.contains("minecraft:consumable/eat")
                && hasCustomGameplayOverrides(item)) {
            unknown.add("minecraft:item/class_specific_gameplay_behavior");
        }
        if (verified.contains("aicraft:inspection/energy_unknown")) {
            unknown.add("neoforge:energy/storage_source");
        }
        if (verified.contains("aicraft:inspection/attribute_modifiers_unknown")) {
            unknown.add("minecraft:item/attribute_modifiers");
        }
        String classNames = String.join(" ", classLineage(item.getClass())).toLowerCase(Locale.ROOT);
        if (classNames.contains("staff") || classNames.contains("stave")) {
            // Class identity is only a discovery hint; use behavior remains UNKNOWN.
            unknown.add("minecraft:magic/staff_use");
        }
        if (classNames.contains("wand")) {
            // Class identity is only a discovery hint; casting remains UNKNOWN.
            unknown.add("minecraft:magic/wand_casting");
        }
        return Set.copyOf(unknown);
    }

    /**
     * A non-base Item subclass is not automatically rejected: a number of
     * classes only provide display/name metadata. Reject it from the generic
     * adapter only when it overrides a known gameplay callback. If reflection
     * fails, fail closed and keep the template discoverable as UNKNOWN.
     */
    private static boolean hasCustomGameplayOverrides(Item item) {
        try {
            for (Class<?> type = item.getClass(); type != null && type != Item.class;
                 type = type.getSuperclass()) {
                for (java.lang.reflect.Method method : type.getDeclaredMethods()) {
                    if (GAMEPLAY_OVERRIDE_METHODS.contains(method.getName())) return true;
                }
            }
            return false;
        } catch (RuntimeException | LinkageError inspectionFailure) {
            return true;
        }
    }

    /**
     * Exact first-party neutral template: its final class adds no gameplay
     * overrides, and its base Item properties are deliberately limited to
     * stack size. This explicit contract is stronger than inference from class
     * names and provides a stable generic fallback in every modpack.
     */
    private static boolean isKnownNeutralStage1Template(Item item) {
        return item != null && item.getClass() == Stage1GenericBaseItem.class
                && !hasCustomGameplayOverrides(item);
    }

    /** Live safety check shared by the generic output service and runtime tests. */
    public static boolean supportsGenericItemAdapter(Item item) {
        if (item == null || item == Items.AIR || item instanceof BlockItem
                || item instanceof Stage1GeneratedItem) return false;
        try {
            if (isKnownNeutralStage1Template(item)) {
                ItemStack neutral = new ItemStack(item);
                return !neutral.has(DataComponents.FOOD)
                        && !neutral.has(DataComponents.ENCHANTMENTS)
                        && !neutral.has(DataComponents.STORED_ENCHANTMENTS)
                        && !neutral.has(DataComponents.CUSTOM_DATA)
                        && !neutral.has(DataComponents.CONTAINER)
                        && !neutral.has(DataComponents.ATTRIBUTE_MODIFIERS)
                        && neutral.getCapability(
                                net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM) == null;
            }
            ItemStack probe = new ItemStack(item);
            Set<String> verified = itemSourceEvidence(item, probe);
            Set<String> unknown = itemUnknownEvidence(item, verified, itemTags(probe));
            return verified.isEmpty() && unknown.isEmpty() && !hasCustomGameplayOverrides(item);
        } catch (RuntimeException | LinkageError error) {
            return false;
        }
    }

    private static Set<String> blockSourceEvidence(Block block, BlockState state, boolean placeable) {
        Set<String> result = new LinkedHashSet<>();
        if (placeable) result.add("minecraft:block/placement");
        if (block instanceof StairBlock) result.add("minecraft:block/stair_geometry");
        if (block instanceof SlabBlock) result.add("minecraft:block/slab_geometry");
        if (block instanceof FenceBlock) result.add("minecraft:block/fence_connections");
        if (block instanceof WallBlock) result.add("minecraft:block/wall_connections");
        if (block instanceof DoorBlock) result.add("minecraft:block/door_open_close");
        if (block instanceof TrapDoorBlock) result.add("minecraft:block/trapdoor_open_close");
        if (block instanceof FenceGateBlock) result.add("minecraft:block/fence_gate_open_close");
        if (block instanceof ButtonBlock) result.add("minecraft:block/redstone_button");
        if (block instanceof PressurePlateBlock) result.add("minecraft:block/redstone_pressure_plate");
        if (block instanceof AnvilBlock) result.add("minecraft:block/anvil_operations");
        if (block instanceof EntityBlock) result.add("minecraft:block/entity");
        if (state.getLightEmission() > 0) result.add("minecraft:block/light_emission");
        return Set.copyOf(result);
    }

    private static Set<String> blockUnknownEvidence(Block block, Set<String> verified) {
        Set<String> unknown = new LinkedHashSet<>();
        if (block instanceof EntityBlock) unknown.add("minecraft:block/block_entity_mechanics");
        if (block.getClass() != Block.class && verified.isEmpty()) {
            unknown.add("minecraft:block/class_specific_behavior");
        }
        return Set.copyOf(unknown);
    }

    private static Set<String> ingredientRoles(Set<String> tags, ResourceLocation id, boolean placeable) {
        Set<String> roles = new LinkedHashSet<>();
        String corpus = (id + " " + String.join(" ", tags)).toLowerCase(Locale.ROOT);
        if (placeable || corpus.contains("block")) roles.add("block_material");
        if (corpus.contains("ingot") || corpus.contains("gems/") || corpus.contains("nugget")) {
            roles.add("tool_head_material");
            roles.add("armor_material");
            roles.add("anvil_metal_ingot");
        }
        if (corpus.contains("stick") || corpus.contains("rods/") || corpus.contains("rods")) {
            roles.add("handle");
            roles.add("staff_shaft");
            roles.add("wand_handle");
        }
        if (corpus.contains("feather") || corpus.contains("bristle")) roles.add("brush_bristle");
        if (corpus.contains("book") || corpus.contains("paper")) roles.add("book_base");
        if (roles.isEmpty()) roles.add("general_material");
        return Set.copyOf(roles);
    }

    private static Set<String> classLineage(Class<?> concrete) {
        Set<String> result = new LinkedHashSet<>();
        result.add("exact:" + concrete.getName());
        Set<Class<?>> visited = new LinkedHashSet<>();
        appendClass(concrete, result, visited);
        return Set.copyOf(result);
    }

    private static void appendClass(Class<?> type, Set<String> result, Set<Class<?>> visited) {
        if (type == null || !visited.add(type)) return;
        result.add(type.getName());
        for (Class<?> iface : type.getInterfaces()) appendClass(iface, result, visited);
        appendClass(type.getSuperclass(), result, visited);
    }

    private static Set<String> itemTags(ItemStack stack) {
        return stack.getTags().map(TagKey::location)
                .map(ResourceLocation::toString)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private static Set<String> blockTags(BlockState state) {
        return state.getTags().map(TagKey::location)
                .map(ResourceLocation::toString)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    private static Set<String> componentKeys(ItemStack stack) {
        Set<String> keys = new LinkedHashSet<>();
        if (stack.has(DataComponents.DAMAGE)) keys.add("minecraft:damage");
        if (stack.has(DataComponents.MAX_DAMAGE)) keys.add("minecraft:max_damage");
        if (stack.has(DataComponents.MAX_STACK_SIZE)) keys.add("minecraft:max_stack_size");
        if (stack.has(DataComponents.CUSTOM_NAME)) keys.add("minecraft:custom_name");
        if (stack.has(DataComponents.CUSTOM_DATA)) keys.add("minecraft:custom_data");
        if (stack.has(DataComponents.ENCHANTMENTS)) keys.add("minecraft:enchantments");
        if (stack.has(DataComponents.STORED_ENCHANTMENTS)) keys.add("minecraft:stored_enchantments");
        if (stack.has(DataComponents.ATTRIBUTE_MODIFIERS)) keys.add("minecraft:attribute_modifiers");
        if (stack.has(DataComponents.FOOD)) keys.add("minecraft:food");
        if (stack.has(DataComponents.CONTAINER)) keys.add("minecraft:container");
        return Set.copyOf(keys);
    }

    private static String safeComponents(ItemStack stack) {
        try {
            return stack.getComponents().toString();
        } catch (RuntimeException error) {
            return "UNKNOWN:" + error.getClass().getSimpleName();
        }
    }

    private static String safeAttributes(Item item, ItemStack probe) {
        try {
            return "component=" + String.valueOf(probe.get(DataComponents.ATTRIBUTE_MODIFIERS))
                    + "|default=" + String.valueOf(item.getDefaultAttributeModifiers(probe));
        } catch (RuntimeException error) {
            return "UNKNOWN:" + error.getClass().getSimpleName();
        }
    }

    public record Snapshot(
            long generation,
            ExtensibleTemplateCatalog catalogue,
            List<ItemEvidence> items,
            List<BlockEvidence> blocks,
            Set<String> modNamespaces,
            Set<String> genericItemTemplateIds
    ) {
        public Snapshot {
            if (generation < 1) throw new IllegalArgumentException("Catalogue generation must be positive.");
            items = List.copyOf(items);
            blocks = List.copyOf(blocks);
            modNamespaces = Set.copyOf(modNamespaces);
            genericItemTemplateIds = Set.copyOf(genericItemTemplateIds);
        }

        public int itemCount() {
            return items.size();
        }

        public int blockCount() {
            return blocks.size();
        }

        public int searchableTemplateCount() {
            return catalogue.allTemplates().size();
        }

        public int unsupportedTemplateCount() {
            return (int) catalogue.allTemplates().stream()
                    .filter(template -> catalogue.choose(new ExtensibleTemplateCatalog.Request(
                            "aicraft:item/standard",
                            template.kind(), Set.of(), Set.of(), Set.of(), false))
                            .evaluations().stream().noneMatch(value ->
                                    value.status() == ExtensibleTemplateCatalog.Status.SELECTED))
                    .count();
        }
    }

    public record ItemEvidence(
            String registryId,
            String modId,
            String concreteClass,
            Set<String> classLineage,
            Set<String> tags,
            Set<String> componentKeys,
            String componentSummary,
            String attributeSummary,
            int maxStackSize,
            int maxDamage,
            int currentDamage,
            boolean food,
            Set<String> verifiedSourceFacts,
            Set<String> unknownSourceFacts
    ) {
        public ItemEvidence {
            classLineage = Set.copyOf(classLineage);
            tags = Set.copyOf(tags);
            componentKeys = Set.copyOf(componentKeys);
            verifiedSourceFacts = Set.copyOf(verifiedSourceFacts);
            unknownSourceFacts = Set.copyOf(unknownSourceFacts);
        }
    }

    public record BlockEvidence(
            String registryId,
            String modId,
            String concreteClass,
            Set<String> classLineage,
            Set<String> tags,
            String defaultState,
            float destroySpeed,
            int lightEmission,
            String soundType,
            String renderShape,
            boolean occludes,
            boolean hasBlockEntity,
            boolean placeable,
            String blockItemId
    ) {
        public BlockEvidence {
            classLineage = Set.copyOf(classLineage);
            tags = Set.copyOf(tags);
        }
    }
}
