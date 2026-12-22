package com.watermelon0117.aicraft.gpt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Immutable, lazily-built snapshot of every registered Item and Block.
 *
 * Registry identity is always the full namespaced ID. Names and class names
 * are catalogue/search hints only; mechanic evidence is gathered from real
 * ItemStacks, item components/capabilities/actions, and BlockStates.
 */
public final class RuntimeImplementationCatalog {
    private static volatile Snapshot snapshot;

    private RuntimeImplementationCatalog() {
    }

    private static Snapshot snapshot() {
        Snapshot current = snapshot;
        if (current != null) {
            return current;
        }

        synchronized (RuntimeImplementationCatalog.class) {
            current = snapshot;
            if (current == null) {
                current = buildSnapshot();
                snapshot = current;
            }
        }
        return current;
    }

    private static Snapshot buildSnapshot() {
        List<ItemDescriptor> items = new ArrayList<>();
        Map<String, ItemDescriptor> itemsById = new LinkedHashMap<>();

        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (key == null) {
                continue;
            }

            boolean generationAllowed = GeneratedItemClassRegistry.isAllowedItemImplementation(item);
            ItemStack probe = new ItemStack(item);
            ItemMechanicValidator.Inspection inspection;
            try {
                inspection = ItemMechanicValidator.inspect(probe);
            } catch (RuntimeException error) {
                inspection = new ItemMechanicValidator.Inspection(
                        false, List.of("UNKNOWN: " + error.getClass().getSimpleName()),
                        "Mechanic inspection is UNKNOWN");
            }

            String components = abbreviate(String.valueOf(probe.getComponents()), 220);
            String attributes;
            try {
                attributes = abbreviate(
                        "effective=" + String.valueOf(probe.get(DataComponents.ATTRIBUTE_MODIFIERS))
                                + "|default=" + String.valueOf(item.getDefaultAttributeModifiers(probe)),
                        360);
            } catch (RuntimeException error) {
                attributes = "UNKNOWN";
            }

            boolean blockItem = item instanceof BlockItem;
            ItemDescriptor descriptor = new ItemDescriptor(
                    key.toString(),
                    item,
                    item.getClass().getName(),
                    item.getDescriptionId(),
                    components,
                    attributes,
                    blockItem,
                    generationAllowed,
                    inspection
            );
            items.add(descriptor);
            itemsById.put(key.toString(), descriptor);
        }

        items.sort(Comparator.comparing(ItemDescriptor::registryId));

        List<BlockDescriptor> blocks = new ArrayList<>();
        Map<String, BlockDescriptor> blocksById = new LinkedHashMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
            if (key == null) {
                continue;
            }

            boolean generationAllowed = GeneratedItemClassRegistry.isAllowedBlockImplementation(block);
            BlockState state;
            String properties;
            String tags;
            String destroySpeed;
            String fluid;
            String soundType;
            String renderShape;
            int lightEmission;
            boolean canOcclude;
            try {
                state = block.defaultBlockState();
                properties = abbreviate(String.valueOf(state.getValues()), 240);
                try {
                    destroySpeed = String.valueOf(state.getDestroySpeed(null, BlockPos.ZERO));
                } catch (RuntimeException error) {
                    destroySpeed = "UNKNOWN";
                }
                fluid = String.valueOf(state.getFluidState().getType());
                soundType = String.valueOf(state.getSoundType());
                renderShape = String.valueOf(state.getRenderShape());
                lightEmission = state.getLightEmission();
                canOcclude = state.canOcclude();
                List<String> tagEvidence = new ArrayList<>();
                if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) tagEvidence.add("mineable_pickaxe");
                if (state.is(BlockTags.MINEABLE_WITH_AXE)) tagEvidence.add("mineable_axe");
                if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) tagEvidence.add("mineable_shovel");
                if (state.is(BlockTags.MINEABLE_WITH_HOE)) tagEvidence.add("mineable_hoe");
                if (state.is(BlockTags.NEEDS_STONE_TOOL)) tagEvidence.add("needs_stone_tool");
                if (state.is(BlockTags.NEEDS_IRON_TOOL)) tagEvidence.add("needs_iron_tool");
                if (state.is(BlockTags.NEEDS_DIAMOND_TOOL)) tagEvidence.add("needs_diamond_tool");
                tags = tagEvidence.isEmpty() ? "none" : String.join(",", tagEvidence);
            } catch (RuntimeException error) {
                properties = "UNKNOWN";
                tags = "UNKNOWN";
                destroySpeed = "UNKNOWN";
                fluid = "UNKNOWN";
                soundType = "UNKNOWN";
                renderShape = "UNKNOWN";
                lightEmission = -1;
                canOcclude = false;
            }

            Item placeableItem = block.asItem();
            boolean placeable = placeableItem != null && placeableItem != Items.AIR;
            BlockDescriptor descriptor = new BlockDescriptor(
                    key.toString(),
                    block,
                    block.getClass().getName(),
                    block.getDescriptionId(),
                    properties,
                    tags,
                    destroySpeed,
                    fluid,
                    soundType,
                    renderShape,
                    lightEmission,
                    canOcclude,
                    placeable,
                    block instanceof EntityBlock,
                    placeable ? String.valueOf(BuiltInRegistries.ITEM.getKey(placeableItem)) : "none",
                    generationAllowed
            );
            blocks.add(descriptor);
            blocksById.put(key.toString(), descriptor);
        }

        blocks.sort(Comparator.comparing(BlockDescriptor::registryId));
        return new Snapshot(List.copyOf(items), List.copyOf(blocks),
                Map.copyOf(itemsById), Map.copyOf(blocksById));
    }

    private static String abbreviate(String value, int maxLength) {
        if (value == null) {
            return "unknown";
        }
        return value.length() <= maxLength
                ? value
                : value.substring(0, maxLength) + "…";
    }

    public static List<ItemDescriptor> items() {
        return snapshot().items;
    }

    public static List<BlockDescriptor> blocks() {
        return snapshot().blocks;
    }

    public static Optional<ItemDescriptor> findItem(String namespacedId) {
        return Optional.ofNullable(snapshot().itemsById.get(namespacedId));
    }

    public static Optional<BlockDescriptor> findBlock(String namespacedId) {
        return Optional.ofNullable(snapshot().blocksById.get(namespacedId));
    }

    public static int itemCount() {
        return snapshot().items.size();
    }

    public static int blockCount() {
        return snapshot().blocks.size();
    }

    /**
     * Provides the complete loaded-registry catalogue to the model. The
     * per-entry evidence is concise; server-side validation remains decisive.
     */
    public static String promptDescription(
            List<GeneratedItemClassRegistry.Implementation> legacyImplementations) {
        Snapshot current = snapshot();
        StringBuilder prompt = new StringBuilder(64_000);
        prompt.append("LIVE REGISTERED IMPLEMENTATION CATALOGUE\n")
                .append("Items and blocks from every loaded mod are listed automatically.\n")
                .append("IDs and class names locate candidates; they are NOT proof of mechanics.\n")
                .append("Only the attached runtime evidence may be used as evidence, and final output is revalidated server-side.\n")
                .append("ITEMS (exact namespaced IDs; implementation_type=item):\n");

        for (ItemDescriptor item : current.items) {
            if (!item.generationAllowed()) {
                continue;
            }
            prompt.append(item.registryId)
                    .append("|class=").append(item.javaClass)
                    .append("|components=").append(item.components)
                    .append("|attributes=").append(item.attributes)
                    .append("|evidence=").append(item.inspection.features().isEmpty()
                            ? "none detected"
                            : String.join(",", item.inspection.features()));
            if (item.blockItem) {
                prompt.append("|kind=block_item");
            }
            prompt.append('\n');
        }

        prompt.append("BLOCKS (exact namespaced IDs; implementation_type=block; all registered blocks included):\n");
        for (BlockDescriptor block : current.blocks) {
            if (!block.generationAllowed()) {
                continue;
            }
            prompt.append(block.registryId)
                    .append("|class=").append(block.javaClass)
                    .append("|state=").append(block.properties)
                    .append("|tags=").append(block.tags)
                    .append("|destroy_speed=").append(block.destroySpeed)
                    .append("|fluid=").append(block.fluid)
                    .append("|sound_type=").append(block.soundType)
                    .append("|render_shape=").append(block.renderShape)
                    .append("|light_emission=").append(block.lightEmission)
                    .append("|can_occlude=").append(block.canOcclude)
                    .append("|block_entity=").append(block.hasBlockEntity)
                    .append("|placeable=").append(block.placeable)
                    .append("|block_item=").append(block.blockItemId)
                    .append('\n');
        }

        prompt.append("TRUSTED LEGACY FACTORIES (explicitly registered code only):\n");
        for (GeneratedItemClassRegistry.Implementation implementation : legacyImplementations) {
            prompt.append(implementation.id())
                    .append("|").append(implementation.description().replace('\n', ' '))
                    .append('\n');
        }

        prompt.append("\nSELECTION RULES:\n")
                .append("- Select only an exact Item or Block ID from this catalogue, or a listed trusted legacy factory.\n")
                .append("- Prefer the implementation whose real evidence matches the requested mechanics.\n")
                .append("- All requested mechanics must be present on the SAME output implementation.\n")
                .append("- An absent/unknown evidence field is not verified. Do not invent capabilities, IDs, classes, or Java code.\n")
                .append("- Energy values in the actual crafting stack override any default catalogue snapshot.\n")
                .append("- Select implementation_type=item for an Item ID, block for a Block ID, or legacy for a trusted factory.\n")
                .append("- For a block, select its Block ID, and ensure it is marked placeable when a placed result is required.\n");
        return prompt.toString();
    }

    public record ItemDescriptor(
            String registryId,
            Item item,
            String javaClass,
            String descriptionKey,
            String components,
            String attributes,
            boolean blockItem,
            boolean generationAllowed,
            ItemMechanicValidator.Inspection inspection
    ) {
    }

    public record BlockDescriptor(
            String registryId,
            Block block,
            String javaClass,
            String descriptionKey,
            String properties,
            String tags,
            String destroySpeed,
            String fluid,
            String soundType,
            String renderShape,
            int lightEmission,
            boolean canOcclude,
            boolean placeable,
            boolean hasBlockEntity,
            String blockItemId,
            boolean generationAllowed
    ) {
    }

    private record Snapshot(
            List<ItemDescriptor> items,
            List<BlockDescriptor> blocks,
            Map<String, ItemDescriptor> itemsById,
            Map<String, BlockDescriptor> blocksById
    ) {
    }
}
