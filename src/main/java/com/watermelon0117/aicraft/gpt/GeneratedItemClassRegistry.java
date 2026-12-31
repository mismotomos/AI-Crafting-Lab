package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.gpt.opanai.ItemResult;
import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.init.ItemInit;
import com.watermelon0117.aicraft.items.MainItem;
import com.watermelon0117.aicraft.items.AICraftGeneratedOutput;
import com.watermelon0117.aicraft.items.MainBrushItem;
import com.watermelon0117.aicraft.items.MainFoodItem;
import com.watermelon0117.aicraft.items.AICraftArmorItem;
import com.watermelon0117.aicraft.items.AICraftFireworkRocketItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ItemAbilities;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Discovers every registered Item and Block implementation after all mods have
 * completed registration. The AI selects registry IDs, never Java bytecode.
 *
 * The small factory registry remains for backwards compatibility and for
 * optional integrations which want to expose a custom ItemStack factory.
 */
public final class GeneratedItemClassRegistry {
    public static final String STANDARD = "standard";
    public static final String FOOD = "food";
    public static final String BRUSH = "brush";

    private static final Map<String, Implementation> IMPLEMENTATIONS = new LinkedHashMap<>();
    private static final Map<String, TrustedItemTemplateOutputAdapter> TEMPLATE_OUTPUT_ADAPTERS = new LinkedHashMap<>();
    private static final Set<String> DISALLOWED_CLASS_NAMES = Set.of(
            "sworditem", "bowitem", "crossbowitem", "tridentitem", "maceitem",
            "shielditem", "fireworkrocketitem", "tntminecart", "projectileweaponitem",
            "rangedweaponitem", "gunitem", "rifleitem", "pistolitem", "ammoitem",
            "nuclearbombitem", "nukeitem", "warheaditem", "missileitem", "launcheritem"
    );
    private static final String[] DISALLOWED_ID_PARTS = {
            "_sword", "_bow", "_crossbow", "_trident", "_mace", "_shield",
            "_gun", "_rifle", "_pistol", "_ammo", "_bullet", "_projectile",
            "weapon", "tnt", "explosive", "dynamite", "grenade", "rocket",
            "nuclear", "nuke", "warhead", "missile", "launcher"
    };

    static {
        register(STANDARD,
                "General generated item. Uses the mod's dynamic item implementation and generated texture.",
                result -> new ItemStack(ItemInit.MAIN_ITEM.get()));

        register(FOOD,
                "Generated food or drink. Uses the mod's dynamic food implementation.",
                result -> new ItemStack(ItemInit.MAIN_FOOD_ITEM.get()));

        register(BRUSH,
                "A genuine brush item. Preserves Minecraft archaeology brushing behavior.",
                result -> new ItemStack(ItemInit.MAIN_BRUSH_ITEM.get()));

        registerTemplateOutputAdapter(new TrustedItemTemplateOutputAdapter() {
            @Override
            public String id() {
                return "aicraft:firework_rocket";
            }

            @Override
            public boolean supports(Item template) {
                return template == Items.FIREWORK_ROCKET;
            }

            @Override
            public ItemStack createOutput(Item template, ItemResult design) {
                if (template != Items.FIREWORK_ROCKET) {
                    throw new IllegalArgumentException(
                            "The native AICraft FireworkRocketItem adapter accepts only minecraft:firework_rocket.");
                }
                return new ItemStack(ItemInit.MAIN_FIREWORK_ROCKET.get());
            }

            @Override
            public String description() {
                return "Fresh AICraft FireworkRocketItem output. Keeps Minecraft's native rocket use/useOn projectile path; flight and star-explosion state are derived from the actual recipe ingredients.";
            }
        });

        registerTemplateOutputAdapter(new TrustedItemTemplateOutputAdapter() {
            @Override
            public String id() {
                return "aicraft:elytra_gliding";
            }

            @Override
            public boolean supports(Item template) {
                return template == Items.ELYTRA;
            }

            @Override
            public ItemStack createOutput(Item template, ItemResult design) {
                if (template != Items.ELYTRA) {
                    throw new IllegalArgumentException("The native AICraft Elytra adapter accepts only minecraft:elytra.");
                }
                return new ItemStack(ItemInit.MAIN_ELYTRA_ITEM.get());
            }

            @Override
            public String description() {
                return "Fresh AICraft ElytraItem output. Preserves vanilla chest equipment, gliding activation, flight tick and durability behavior.";
            }

            @Override
            public boolean allowUnselectedLegacyFallback() {
                return true;
            }
        });
    }

    private GeneratedItemClassRegistry() {
    }

    /**
     * Registers a compiled mapping from an exact source template class to a
     * fresh AICraft output implementation. The AI may select only this stable
     * adapter ID; it cannot provide code or arbitrary class-loading requests.
     */
    public static synchronized boolean registerTemplateOutputAdapter(
            TrustedItemTemplateOutputAdapter adapter) {
        Objects.requireNonNull(adapter, "adapter");
        String rawId = adapter.id();
        ResourceLocation parsed = rawId == null ? null : ResourceLocation.tryParse(rawId);
        if (parsed == null || !parsed.toString().equals(rawId)) {
            throw new IllegalArgumentException("Template output adapter ID must be a lowercase namespaced resource ID.");
        }
        if (adapter.description() == null || adapter.description().isBlank()) {
            throw new IllegalArgumentException("Template output adapter description cannot be blank.");
        }
        return TEMPLATE_OUTPUT_ADAPTERS.putIfAbsent(rawId, adapter) == null;
    }

    public static synchronized List<String> templateOutputAdapterIdsFor(Item template) {
        if (template == null) return List.of();
        return TEMPLATE_OUTPUT_ADAPTERS.values().stream()
                .filter(adapter -> safelySupportsTemplate(adapter, template))
                .map(TrustedItemTemplateOutputAdapter::id)
                .sorted()
                .toList();
    }

    public static synchronized List<TrustedItemTemplateOutputAdapter> templateOutputAdaptersFor(Item template) {
        if (template == null) return List.of();
        return TEMPLATE_OUTPUT_ADAPTERS.values().stream()
                .filter(adapter -> safelySupportsTemplate(adapter, template))
                .sorted(java.util.Comparator.comparing(TrustedItemTemplateOutputAdapter::id))
                .toList();
    }

    public static synchronized List<TrustedItemTemplateOutputAdapter> getTemplateOutputAdapters() {
        return TEMPLATE_OUTPUT_ADAPTERS.values().stream()
                .sorted(java.util.Comparator.comparing(TrustedItemTemplateOutputAdapter::id))
                .toList();
    }

    private static boolean safelySupportsTemplate(TrustedItemTemplateOutputAdapter adapter, Item template) {
        try {
            return adapter.supports(template);
        } catch (RuntimeException error) {
            return false;
        }
    }

    /** Register an optional implementation supplied by trusted mod code. */
    public static synchronized void register(
            String id,
            String description,
            Function<ItemResult, ItemStack> factory
    ) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(factory, "factory");

        String key = id.trim().toLowerCase(Locale.ROOT);
        if (!key.matches("[a-z0-9_.-]+(:[a-z0-9_.-]+)?")) {
            throw new IllegalArgumentException("Invalid generated item class id: " + id);
        }
        if (description.isBlank()) {
            throw new IllegalArgumentException("Generated item class description cannot be blank");
        }

        Implementation implementation = new Implementation(key, description.trim(), factory);
        if (IMPLEMENTATIONS.putIfAbsent(key, implementation) != null) {
            throw new IllegalStateException("Generated item class already registered: " + key);
        }
    }


    /**
     * Only non-combat implementations may be generated as outputs. The
     * complete registry is still available to the game, but the AI catalogue
     * and resolver reject known combat/explosive item classes and IDs.
     */
    public static boolean isAllowedItemImplementation(Item item) {
        if (item == null || item == Items.AIR) return false;
        // AICraft's own dynamic output bases are adapters, not templates.
        // Excluding them prevents the model from selecting an adapter as its
        // own implementation template on later crafts.
        if (item instanceof AICraftGeneratedOutput
                || item instanceof MainItem || item instanceof MainFoodItem
                || item instanceof MainBrushItem || item instanceof AICraftArmorItem) return false;
        // BlockItem entries belong exclusively to the BLOCK template catalogue.
        // Their separate registered Block identity is the source of truth.
        if (item instanceof BlockItem) return false;
        // Exact vanilla Minecraft firework rockets are a narrowly trusted
        // in-game template exception. Other IDs/classes containing "rocket"
        // remain excluded by the general safety filter below.
        if (item == Items.FIREWORK_ROCKET) {
            return templateOutputAdaptersFor(item).size() == 1
                    && "aicraft:firework_rocket".equals(templateOutputAdaptersFor(item).get(0).id());
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (id == null || containsDisallowedIdPart(id.getPath())) return false;
        try {
            if (new ItemStack(item).canPerformAction(ItemAbilities.SWORD_SWEEP)) return false;
        } catch (RuntimeException ignored) {
            // Unknown action state is not admitted as a generation candidate.
            return false;
        }

        for (Class<?> type = item.getClass(); type != null && type != Item.class;
             type = type.getSuperclass()) {
            String simpleName = type.getSimpleName().toLowerCase(Locale.ROOT);
            if (DISALLOWED_CLASS_NAMES.contains(simpleName)
                    || simpleName.contains("explosive")
                    || simpleName.contains("dynamite")
                    || simpleName.contains("grenade")
                    || simpleName.contains("bomb")
                    || simpleName.contains("weapon")
                    || simpleName.contains("projectile")
                    || simpleName.contains("firearm")
                    || simpleName.contains("gun")
                    || simpleName.contains("rifle")
                    || simpleName.contains("pistol")
                    || simpleName.contains("ammo")
                    || simpleName.contains("bullet")
                    || simpleName.contains("nuke")
                    || simpleName.contains("warhead")
                    || simpleName.contains("missile")
                    || simpleName.contains("launcher")) {
                return false;
            }
        }
        return true;
    }

    /** Rejects known explosive block adapters while retaining ordinary building blocks. */
    public static boolean isAllowedBlockImplementation(Block block) {
        if (block == null || block == Blocks.AIR) return false;
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id == null || containsDisallowedIdPart(id.getPath())) return false;
        String simpleName = block.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        return !simpleName.contains("tnt")
                && !simpleName.contains("explosive")
                && !simpleName.contains("dynamite")
                && !simpleName.contains("grenade")
                && !simpleName.contains("bomb")
                && !simpleName.contains("weapon")
                && !simpleName.contains("projectile")
                && !simpleName.contains("nuke")
                && !simpleName.contains("warhead")
                && !simpleName.contains("missile")
                && !simpleName.contains("launcher");
    }

    private static boolean containsDisallowedIdPart(String path) {
        String normalized = path.toLowerCase(Locale.ROOT);
        for (String part : DISALLOWED_ID_PARTS) {
            if (normalized.contains(part)) return true;
        }
        return false;
    }

    public static synchronized boolean isRegistered(String id) {
        return id != null && IMPLEMENTATIONS.containsKey(normalizeKey(id));
    }

    public static synchronized List<Implementation> getImplementations() {
        return Collections.unmodifiableList(new ArrayList<>(IMPLEMENTATIONS.values()));
    }

    public static synchronized String normalize(String requestedClass, boolean edible) {
        String key = requestedClass == null ? "" : normalizeKey(requestedClass);

        if ("brush_item".equals(key) || "minecraft:brush".equals(key)) {
            key = BRUSH;
        } else if ("food_item".equals(key)) {
            key = FOOD;
        } else if ("item".equals(key) || "main_item".equals(key) || "tool".equals(key)) {
            key = STANDARD;
        }

        if (IMPLEMENTATIONS.containsKey(key)) {
            return key;
        }

        String fallback = edible ? FOOD : STANDARD;
        return IMPLEMENTATIONS.containsKey(fallback) ? fallback : IMPLEMENTATIONS.keySet().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No generated item implementations registered"));
    }

    public static ItemStack createStack(String requestedClass, ItemResult result) {
        return createLegacyStack(requestedClass, result);
    }

    /**
     * Ensures registered BlockItem wrappers are discoverable only through the
     * BLOCK registry, while ordinary item templates remain available.
     */
    public record ItemBlockSeparationDiagnostics(
            boolean stoneIsBlockItem,
            boolean stoneAllowedAsItem,
            boolean stoneAllowedAsBlock,
            boolean stickAllowedAsItem,
            boolean stoneDescriptorPresent,
            boolean stoneDescriptorAllowed,
            boolean stoneAppearsInItemSearch,
            boolean stoneAppearsInBlockSearch) {
        public boolean passed() {
            return stoneIsBlockItem && !stoneAllowedAsItem && stoneAllowedAsBlock
                    && stickAllowedAsItem && stoneDescriptorPresent && stoneDescriptorAllowed
                    && !stoneAppearsInItemSearch && stoneAppearsInBlockSearch;
        }

        public String summary() {
            return "stoneIsBlockItem=" + stoneIsBlockItem
                    + ", stoneAllowedAsItem=" + stoneAllowedAsItem
                    + ", stoneAllowedAsBlock=" + stoneAllowedAsBlock
                    + ", stickAllowedAsItem=" + stickAllowedAsItem
                    + ", stoneDescriptorPresent=" + stoneDescriptorPresent
                    + ", stoneDescriptorAllowed=" + stoneDescriptorAllowed
                    + ", stoneAppearsInItemSearch=" + stoneAppearsInItemSearch
                    + ", stoneAppearsInBlockSearch=" + stoneAppearsInBlockSearch;
        }
    }

    public static ItemBlockSeparationDiagnostics inspectItemBlockTemplateSeparation() {
        boolean stoneIsBlockItem = Items.STONE instanceof BlockItem;
        boolean stoneAllowedAsItem = isAllowedItemImplementation(Items.STONE);
        boolean stoneAllowedAsBlock = isAllowedBlockImplementation(Blocks.STONE);
        boolean stickAllowedAsItem = isAllowedItemImplementation(Items.STICK);
        RuntimeImplementationCatalog.BlockDescriptor stoneDescriptor =
                RuntimeImplementationCatalog.findBlock("minecraft:stone").orElse(null);
        boolean stoneDescriptorPresent = stoneDescriptor != null;
        boolean stoneDescriptorAllowed = stoneDescriptor != null && stoneDescriptor.generationAllowed();
        boolean stoneAppearsInItemSearch = RuntimeImplementationCatalog.searchItems("minecraft:stone", 0, 100)
                .entries().stream().anyMatch(entry -> "minecraft:stone".equals(entry.registryId()));
        boolean stoneAppearsInBlockSearch = RuntimeImplementationCatalog.searchBlocks("minecraft:stone", 0, 100)
                .entries().stream().anyMatch(entry -> "minecraft:stone".equals(entry.registryId()));
        return new ItemBlockSeparationDiagnostics(
                stoneIsBlockItem, stoneAllowedAsItem, stoneAllowedAsBlock, stickAllowedAsItem,
                stoneDescriptorPresent, stoneDescriptorAllowed, stoneAppearsInItemSearch, stoneAppearsInBlockSearch);
    }

    public static boolean selfTestItemBlockTemplateSeparation() {
        return inspectItemBlockTemplateSeparation().passed();
    }

    /** The vanilla firework is allowed only through its exact fresh AICraft output adapter. */
    public static boolean selfTestFireworkRocketAdapter() {
        if (!isAllowedItemImplementation(Items.FIREWORK_ROCKET)
                || isAllowedItemImplementation(Items.CROSSBOW)
                || isAllowedItemImplementation(Items.TNT_MINECART)) {
            return false;
        }
        ItemResult request = new ItemResult();
        request.implementation_type = "item";
        request.implementation_id = "minecraft:firework_rocket";
        request.output_adapter_id = "aicraft:firework_rocket";
        ResolvedImplementation resolved = resolve(request);
        return resolved.stack() != null
                && resolved.stack().getItem() instanceof AICraftFireworkRocketItem
                && resolved.stack().getItem() instanceof net.minecraft.world.item.FireworkRocketItem
                && resolved.stack().getItem() != Items.FIREWORK_ROCKET
                && "minecraft:firework_rocket".equals(resolved.templateRegistryId())
                && "trusted_output:aicraft:firework_rocket".equals(resolved.adapterId());
    }

    /**
     * Confirms compatibility with old 2.0.0 responses which omit a usable
     * item_class, while still rejecting an explicitly unknown legacy factory.
     */
    public static boolean selfTestLegacySelectionCompatibility() {
        try {
            ItemResult oldBasic = new ItemResult();
            ResolvedImplementation basic = resolve(oldBasic);
            if (basic.stack().getItem() != ItemInit.MAIN_ITEM.get()
                    || !STANDARD.equals(basic.id())) {
                return false;
            }

            ItemResult oldFood = new ItemResult();
            oldFood.is_edible = true;
            ResolvedImplementation food = resolve(oldFood);
            if (food.stack().getItem() != ItemInit.MAIN_FOOD_ITEM.get()
                    || !FOOD.equals(food.id())) {
                return false;
            }

            ItemResult invalid = new ItemResult();
            invalid.implementation_type = "legacy";
            invalid.implementation_id = "aicraft:unregistered_legacy_fixture";
            invalid.item_class = STANDARD;
            try {
                resolve(invalid);
                return false;
            } catch (IllegalArgumentException expected) {
                return expected.getMessage().contains("unregistered legacy implementation");
            }
        } catch (RuntimeException error) {
            return false;
        }
    }

    /**
     * Runtime fixture for explicit output-adapter routing. It registers a
     * temporary compiled adapter for the vanilla brush template, verifies a
     * new AICraft BrushItem is returned, and always restores the adapter map.
     */
    public static boolean selfTestTemplateOutputAdapterSelection() {
        final String adapterId = "aicraft:debug_template_output_fixture";
        final String invalidAdapterId = "aicraft:debug_invalid_template_output_fixture";
        TrustedItemTemplateOutputAdapter fixture = new TrustedItemTemplateOutputAdapter() {
            @Override public String id() { return adapterId; }
            @Override public boolean supports(Item template) { return template == Items.BRUSH; }
            @Override public ItemStack createOutput(Item template, ItemResult design) {
                return new ItemStack(ItemInit.MAIN_BRUSH_ITEM.get());
            }
            @Override public String description() { return "Temporary debug fixture only."; }
        };
        TrustedItemTemplateOutputAdapter invalidFixture = new TrustedItemTemplateOutputAdapter() {
            @Override public String id() { return invalidAdapterId; }
            @Override public boolean supports(Item template) { return template == Items.BRUSH; }
            @Override public ItemStack createOutput(Item template, ItemResult design) {
                // A registered non-AICraft item is enough to prove the output
                // contract. Never construct an unregistered Item after the
                // BuiltInRegistries have frozen during a live server test.
                return new ItemStack(Items.STICK);
            }
            @Override public String description() { return "Temporary invalid debug fixture."; }
        };

        TrustedItemTemplateOutputAdapter previous;
        TrustedItemTemplateOutputAdapter previousInvalid;
        synchronized (GeneratedItemClassRegistry.class) {
            previous = TEMPLATE_OUTPUT_ADAPTERS.put(adapterId, fixture);
            previousInvalid = TEMPLATE_OUTPUT_ADAPTERS.put(invalidAdapterId, invalidFixture);
        }
        try {
            ItemResult requested = new ItemResult();
            requested.implementation_type = "item";
            requested.implementation_id = "minecraft:brush";
            requested.output_adapter_id = adapterId;
            ResolvedImplementation resolved = resolve(requested);
            boolean selectedFreshOutput = resolved.stack().getItem() == ItemInit.MAIN_BRUSH_ITEM.get()
                    && resolved.stack().getItem() != Items.BRUSH
                    && resolved.adapterId().equals("trusted_output:" + adapterId)
                    && resolved.adapterMechanicsVerified();

            ItemStack finalizedOutput = GeneratedItem.makeItem(
                    requested, "debug_adapter_output", "Debug Brush", null);
            net.minecraft.nbt.CompoundTag finalizedData = MainItem.getAICraftData(finalizedOutput);
            boolean identityInitialized = finalizedOutput.getItem() instanceof AICraftGeneratedOutput
                    && "debug_adapter_output".equals(finalizedData.getString("id"))
                    && "Debug Brush".equals(finalizedData.getString("name"))
                    && finalizedData.getBoolean("mechanicRequired")
                    && finalizedData.getBoolean("mechanicVerified");

            requested.output_adapter_id = invalidAdapterId;
            boolean unrelatedNewItemRejected = false;
            try {
                resolve(requested);
            } catch (IllegalStateException expected) {
                unrelatedNewItemRejected = expected.getMessage().contains("AICraftGeneratedOutput");
            }

            requested.output_adapter_id = "aicraft:missing_output_adapter";
            boolean unknownAdapterRejected = false;
            try {
                resolve(requested);
            } catch (IllegalArgumentException expected) {
                unknownAdapterRejected = true;
            }
            return selectedFreshOutput && identityInitialized
                    && unrelatedNewItemRejected && unknownAdapterRejected;
        } finally {
            synchronized (GeneratedItemClassRegistry.class) {
                if (previous == null) TEMPLATE_OUTPUT_ADAPTERS.remove(adapterId, fixture);
                else TEMPLATE_OUTPUT_ADAPTERS.put(adapterId, previous);
                if (previousInvalid == null) TEMPLATE_OUTPUT_ADAPTERS.remove(invalidAdapterId, invalidFixture);
                else TEMPLATE_OUTPUT_ADAPTERS.put(invalidAdapterId, previousInvalid);
            }
        }
    }

    /**
     * Resolve the exact AI selection against live Minecraft registries.
     * Unknown IDs are errors: silently substituting another implementation
     * would create a result whose behavior does not match the request.
     */
    public static ResolvedImplementation resolve(ItemResult result) {
        return resolve(result, true);
    }

    /**
     * Resolves a registered Item/Block template. Special-book modifier
     * operations pass false because they preserve an existing AICraft target
     * and must not instantiate an unrelated template-output adapter.
     */
    public static ResolvedImplementation resolve(
            ItemResult result, boolean allowTrustedTemplateOutputAdapters) {
        if (result == null) {
            throw new IllegalArgumentException("AI returned no implementation selection.");
        }

        String requestedType = normalizeKey(result.implementation_type);
        // Original 2.0.0 provider responses predate implementation_type and
        // carry only item_class. Treat those as trusted legacy AICraft output
        // factories, never as registry Item/Block outputs.
        if (requestedType.isBlank()) {
            requestedType = "legacy";
        }
        String requestedId = result.implementation_id == null ? "" : result.implementation_id.trim();

        if ("item".equals(requestedType)) {
            ResourceLocation id = ResourceLocation.tryParse(requestedId);
            Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item == null || item == Items.AIR) {
                throw new IllegalArgumentException("AI selected an unknown item implementation: " + requestedId);
            }
            if (!isAllowedItemImplementation(item)) {
                throw new IllegalArgumentException("Selected implementation is outside the safe generation catalogue: " + requestedId);
            }
            ItemStack templateProbe = new ItemStack(item);
            ItemStack output;
            String adapterId;
            boolean adapterVerified = true;
            String adapterFailureReason = "";

            String requestedOutputAdapterId = normalizeKey(result.output_adapter_id);
            if ("none".equals(requestedOutputAdapterId)) requestedOutputAdapterId = "";
            if (!allowTrustedTemplateOutputAdapters && !requestedOutputAdapterId.isBlank()) {
                throw new IllegalArgumentException(
                        "Trusted template output adapters are disabled for identity-preserving special-book recipes.");
            }
            List<TrustedItemTemplateOutputAdapter> matchingOutputAdapters = allowTrustedTemplateOutputAdapters
                    ? templateOutputAdaptersFor(item) : List.of();
            TrustedItemTemplateOutputAdapter selectedOutputAdapter = null;
            if (!requestedOutputAdapterId.isBlank()) {
                synchronized (GeneratedItemClassRegistry.class) {
                    selectedOutputAdapter = TEMPLATE_OUTPUT_ADAPTERS.get(requestedOutputAdapterId);
                }
                if (selectedOutputAdapter == null || !safelySupportsTemplate(selectedOutputAdapter, item)) {
                    throw new IllegalArgumentException(
                            "AI selected an unregistered or incompatible trusted output adapter: "
                                    + requestedOutputAdapterId + " for " + requestedId);
                }
            } else if (!matchingOutputAdapters.isEmpty()
                    && (matchingOutputAdapters.size() != 1
                    || !matchingOutputAdapters.get(0).allowUnselectedLegacyFallback())) {
                throw new IllegalArgumentException(
                        "This template has trusted output adapters; AI must explicitly select one exact output_adapter_id: "
                                + matchingOutputAdapters.stream().map(TrustedItemTemplateOutputAdapter::id).toList());
            }

            if (selectedOutputAdapter != null) {
                output = selectedOutputAdapter.createOutput(item, result);
                if (output == null || output.isEmpty() || output.getItem() == item) {
                    throw new IllegalStateException(
                            "Trusted output adapter must return a non-empty, fresh output ItemStack distinct from the source template: "
                                    + selectedOutputAdapter.id());
                }
                if (!(output.getItem() instanceof AICraftGeneratedOutput)) {
                    throw new IllegalStateException(
                            "Trusted output adapter must return an Item implementing AICraftGeneratedOutput; "
                                    + "an unrelated vanilla/mod Item is not a generated AICraft result: "
                                    + selectedOutputAdapter.id());
                }
                output.setCount(1);
                adapterId = "trusted_output:" + selectedOutputAdapter.id();
                // Adapter registration proves a trusted fresh-output route,
                // not that every requested mechanic exists. Exact output
                // mechanics are checked by ItemMechanicValidator below.
                adapterVerified = true;
                adapterFailureReason = "";
            } else if (item instanceof ArmorItem armorTemplate) {
                EquipmentSlot slot = armorTemplate.getEquipmentSlot();
                output = switch (slot) {
                    case HEAD -> new ItemStack(ItemInit.MAIN_HELMET.get());
                    case CHEST -> new ItemStack(ItemInit.MAIN_CHESTPLATE.get());
                    case LEGS -> new ItemStack(ItemInit.MAIN_LEGGINGS.get());
                    case FEET -> new ItemStack(ItemInit.MAIN_BOOTS.get());
                    default -> ItemStack.EMPTY;
                };
                if (output.isEmpty()) {
                    throw new IllegalArgumentException(
                            "Unsupported armor equipment slot on template " + requestedId + ": " + slot);
                }
                adapterId = "aicraft:armor:" + slot.getName();
                // This becomes verified only after GeneratedItem copies the
                // exact template's armor attributes/durability and validates
                // the requested recipe slot on the fresh AICraft output.
                adapterVerified = false;
                adapterFailureReason =
                        "MISSING — the selected armor template has not passed the AICraft equipment transfer checks.";
            } else if (item instanceof net.minecraft.world.item.BrushItem) {
                output = new ItemStack(ItemInit.MAIN_BRUSH_ITEM.get());
                adapterId = "aicraft:brush";
            } else if (templateProbe.has(net.minecraft.core.component.DataComponents.FOOD)) {
                output = new ItemStack(ItemInit.MAIN_FOOD_ITEM.get());
                adapterId = "aicraft:food";
            } else if (item instanceof BlockItem) {
                throw new IllegalArgumentException(
                        "A BlockItem is a block template, not an item output. Select its exact BLOCK registry entry.");
            } else {
                output = new ItemStack(ItemInit.MAIN_ITEM.get());
                if (item instanceof DiggerItem) {
                    adapterId = "aicraft:dynamic_mining_tool";
                    // Class family alone is not enough. GeneratedItem verifies
                    // the exact Pickaxe/Axe/Shovel/Hoe pattern against the
                    // corresponding native template subtype before going green.
                    adapterVerified = false;
                    adapterFailureReason = "UNKNOWN — the selected DiggerItem template must match a recognized 3x3 tool pattern before its mining mechanics can be verified.";
                } else if (item.getClass() == Item.class) {
                    // A plain Item has no subclass-specific use behavior to
                    // imitate. The generic AICraft item is the trusted base adapter.
                    adapterId = "aicraft:dynamic_basic_item";
                    adapterVerified = true;
                } else {
                    // Never silently claim that MainItem reproduces arbitrary
                    // mod/vanilla subclass behavior. The complete catalogue
                    // can still select this template, but a trusted adapter is
                    // required before its special mechanics can be green.
                    adapterId = "aicraft:dynamic_item_unverified_template";
                    adapterVerified = false;
                    adapterFailureReason = "UNKNOWN — the selected template uses a specialized Item subclass with no matching trusted AICraft adapter. Its class is indexed, but its unique behavior is not reproduced by a generic item.";
                }

                try {
                    if (templateProbe.getCapability(
                            net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.ITEM) != null) {
                        // The output can receive a real AICraft EnergyStorage
                        // capability even when other template mechanics remain unknown.
                        adapterId += "+energy_storage";
                    }
                } catch (RuntimeException error) {
                    adapterVerified = false;
                    adapterId += "+unknown_energy_capability";
                    adapterFailureReason = "UNKNOWN — the selected template EnergyStorage capability could not be inspected safely.";
                }
            }
            return new ResolvedImplementation("template_item", id.toString(),
                    output, item.getClass().getName(), id.toString(), adapterId,
                    adapterVerified, adapterFailureReason);
        }

        if ("block".equals(requestedType)) {
            ResourceLocation id = ResourceLocation.tryParse(requestedId);
            Block block = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (block == null || block == Blocks.AIR) {
                throw new IllegalArgumentException("AI selected an unknown block implementation: " + requestedId);
            }
            if (!isAllowedBlockImplementation(block)) {
                throw new IllegalArgumentException("Selected block is outside the safe generation catalogue: " + requestedId);
            }
            Item blockItem = block.asItem();
            if (!(blockItem instanceof BlockItem) || blockItem == Items.AIR) {
                throw new IllegalArgumentException("Selected block has no registered placeable BlockItem: " + requestedId);
            }
            // The registered block is descriptive template data only.
            // GPTBlockGenerator creates a distinct AICraft AIBlock/AIBlockItem.
            return new ResolvedImplementation("template_block", id.toString(),
                    ItemStack.EMPTY, block.getClass().getName(), id.toString(),
                    "aicraft:dynamic_block", true, "");
        }

        if (!"legacy".equals(requestedType)) {
            throw new IllegalArgumentException("AI must select implementation_type=item, block, or legacy; received: " + requestedType);
        }

        // Preserve the original 2.0.0 proxy compatibility path: when a legacy
        // response omits its implementation ID (or sends an unknown old class
        // label), normalize() selects the safe standard/food fallback. An
        // explicitly supplied implementation_id, however, must be registered.
        String legacyId;
        if (requestedId.isBlank()) {
            legacyId = normalize(result.item_class, result.is_edible);
        } else {
            legacyId = normalizeKey(requestedId);
            if ("brush_item".equals(legacyId) || "minecraft:brush".equals(legacyId)) legacyId = BRUSH;
            if ("food_item".equals(legacyId)) legacyId = FOOD;
            if ("item".equals(legacyId) || "main_item".equals(legacyId) || "tool".equals(legacyId)) legacyId = STANDARD;
        }

        Implementation implementation;
        synchronized (GeneratedItemClassRegistry.class) {
            implementation = IMPLEMENTATIONS.get(legacyId);
        }
        if (implementation == null) {
            throw new IllegalArgumentException("AI selected an unregistered legacy implementation: " + legacyId);
        }

        ItemStack stack = implementation.factory().apply(result);
        if (stack == null || stack.isEmpty()) {
            throw new IllegalStateException("Generated item implementation returned an empty stack: " + legacyId);
        }
        return new ResolvedImplementation("legacy", legacyId, stack,
                stack.getItem().getClass().getName(), "", "aicraft:" + legacyId, true, "");
    }

    /**
     * Every registered BLOCK selection is a template for an AICraft-generated
     * block. No external Block or BlockItem can become the crafting output.
     */
    public static boolean isGeneratedBlockAdapter(ItemResult result) {
        return result != null && "block".equalsIgnoreCase(result.implementation_type);
    }

    public static boolean usesGeneratedTexture(ItemResult result) {
        return usesGeneratedTexture(result, true);
    }

    public static boolean usesGeneratedTexture(
            ItemResult result, boolean allowTrustedTemplateOutputAdapters) {
        ResolvedImplementation resolved = resolve(result, allowTrustedTemplateOutputAdapters);
        if (resolved.adapterId().startsWith("trusted_output:")) {
            String adapterId = resolved.adapterId().substring("trusted_output:".length());
            TrustedItemTemplateOutputAdapter adapter;
            synchronized (GeneratedItemClassRegistry.class) {
                adapter = TEMPLATE_OUTPUT_ADAPTERS.get(adapterId);
            }
            return adapter != null && adapter.usesGeneratedTexture();
        }
        ItemStack output = resolved.stack();
        return !output.isEmpty()
                && (output.getItem() instanceof MainItem
                || output.getItem() instanceof MainBrushItem
                || output.getItem() instanceof com.watermelon0117.aicraft.items.AICraftArmorItem);
    }

    /**
     * The complete catalogue is built on demand after mod loading. Every
     * registered entry is included, regardless of which mods the AI prompt
     * explicitly names or which mods are declared as dependencies.
     */
    public static String promptDescription() {
        return RuntimeImplementationCatalog.promptDescription(getImplementations());
    }

    public static String promptDescription(
            String requestedResult, ItemStackArray recipe,
            com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher.Match shape,
            String requiredImplementationId) {
        return RuntimeImplementationCatalog.promptDescription(
                getImplementations(), requestedResult, recipe, shape, requiredImplementationId);
    }

    private static ItemStack createLegacyStack(String requestedClass, ItemResult result) {
        boolean edible = result != null && result.is_edible;
        String key = normalize(requestedClass, edible);
        Implementation implementation;
        synchronized (GeneratedItemClassRegistry.class) {
            implementation = IMPLEMENTATIONS.get(key);
        }

        ItemStack stack = implementation.factory().apply(result);
        if (stack == null || stack.isEmpty()) {
            throw new IllegalStateException("Generated item implementation returned an empty stack: " + key);
        }
        return stack;
    }

    private static String normalizeKey(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public record Implementation(
            String id,
            String description,
            Function<ItemResult, ItemStack> factory
    ) {
    }

    /**
     * A registry selection is a template identity. stack is always a fresh
     * AICraft output adapter, except the dedicated generated-item factories.
     * For a block template, stack is EMPTY because the block generator creates
     * the new AICraft block result.
     */
    public record ResolvedImplementation(
            String type,
            String id,
            ItemStack stack,
            String javaClass,
            String templateRegistryId,
            String adapterId,
            boolean adapterMechanicsVerified,
            String adapterFailureReason
    ) {
        public ResolvedImplementation {
            type = type == null ? "" : type;
            id = id == null ? "" : id;
            stack = stack == null ? ItemStack.EMPTY : stack;
            javaClass = javaClass == null ? "" : javaClass;
            templateRegistryId = templateRegistryId == null ? "" : templateRegistryId;
            adapterId = adapterId == null ? "" : adapterId;
            adapterFailureReason = adapterFailureReason == null ? "" : adapterFailureReason;
        }
    }
}
