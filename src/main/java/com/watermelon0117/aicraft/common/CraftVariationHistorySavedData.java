package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.items.MainItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.saveddata.SavedData;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Persistent per-player history for repeat crafts of the same concept and
 * exact 3x3 ingredient layout. The history guides visual/design variation only;
 * it never changes the required mechanics or selected template validation.
 */
public final class CraftVariationHistorySavedData extends SavedData {
    private static final String NAME = "aicraft_variation_history";
    private static final int MAX_RECORDS = 512;
    private static final int MAX_VARIANTS_PER_CONCEPT = 8;
    private static final int MAX_DESCRIPTION_LENGTH = 384;

    private final List<VariantRecord> records = new ArrayList<>();

    public static CraftVariationHistorySavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CraftVariationHistorySavedData::new,
                        CraftVariationHistorySavedData::load),
                NAME);
    }

    /**
     * Produces an immutable prompt context. The same player, normalized
     * concept and exact positioned recipe are required to share a variation set.
     */
    public VariationContext createContext(UUID playerId, String concept, ItemStackArray recipe) {
        if (playerId == null || recipe == null || recipe.isEmpty()) {
            return VariationContext.none();
        }

        String normalizedConcept = normalizeConcept(concept);
        String fingerprint = recipeFingerprint(recipe);
        if (normalizedConcept.isBlank() || fingerprint.isBlank()) {
            return VariationContext.none();
        }

        List<VariantRecord> matching = records.stream()
                .filter(record -> record.playerId().equals(playerId.toString()))
                .filter(record -> record.concept().equals(normalizedConcept))
                .filter(record -> record.recipeFingerprint().equals(fingerprint))
                .sorted(Comparator.comparingLong(VariantRecord::createdAt))
                .toList();

        List<PreviousVariant> previous = matching.stream()
                .skip(Math.max(0, matching.size() - MAX_VARIANTS_PER_CONCEPT))
                .map(record -> new PreviousVariant(
                        record.variationIndex(), record.generatedId(), record.displayName(),
                        record.templateId(), record.outputItemId(), record.visualSummary(), record.seed()))
                .toList();

        long seed = UUID.randomUUID().getMostSignificantBits()
                ^ UUID.randomUUID().getLeastSignificantBits();
        int nextVariationIndex = nextVariationIndex(matching);
        return new VariationContext(
                normalizedConcept, fingerprint, nextVariationIndex, seed, previous);
    }

    private static int nextVariationIndex(List<VariantRecord> matching) {
        return matching == null ? 1 : matching.stream()
                .mapToInt(VariantRecord::variationIndex)
                .max()
                .orElse(0) + 1;
    }

    /**
     * Live registry-backed fixture for exact position-sensitive recipe identity.
     */
    public static boolean selfTestRecipeFingerprint() {
        ItemStack[] first = new ItemStack[9];
        java.util.Arrays.fill(first, ItemStack.EMPTY);
        first[1] = new ItemStack(net.minecraft.world.item.Items.FEATHER);
        first[4] = new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT);
        first[7] = new ItemStack(net.minecraft.world.item.Items.STICK);
        ItemStackArray original = new ItemStackArray(first);
        ItemStackArray copy = ItemStackArray.deepCopy(original);
        if (!recipeFingerprint(original).equals(recipeFingerprint(copy))) return false;

        ItemStack[] moved = new ItemStack[9];
        java.util.Arrays.fill(moved, ItemStack.EMPTY);
        moved[0] = new ItemStack(net.minecraft.world.item.Items.FEATHER);
        moved[4] = new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT);
        moved[7] = new ItemStack(net.minecraft.world.item.Items.STICK);
        if (recipeFingerprint(original).equals(recipeFingerprint(new ItemStackArray(moved)))) return false;

        ItemStack[] damaged = first.clone();
        damaged[1] = new ItemStack(net.minecraft.world.item.Items.FEATHER, 2);
        if (recipeFingerprint(original).equals(recipeFingerprint(new ItemStackArray(damaged)))) return false;

        List<VariantRecord> retained = List.of(
                new VariantRecord("p", "concept", "fp", "v1", "one", "t", "o", "", 1, 1L, 1L),
                new VariantRecord("p", "concept", "fp", "v8", "eight", "t", "o", "", 8, 8L, 8L));
        return nextVariationIndex(retained) == 9
                && nextVariationIndex(List.of()) == 1;
    }

    /** Recent accepted variations for the current player, newest first. */
    public List<PreviousVariant> historyFor(UUID playerId) {
        if (playerId == null) return List.of();
        return records.stream()
                .filter(record -> record.playerId().equals(playerId.toString()))
                .sorted(Comparator.comparingLong(VariantRecord::createdAt).reversed())
                .limit(32)
                .map(record -> new PreviousVariant(
                        record.variationIndex(), record.generatedId(), record.displayName(),
                        record.templateId(), record.outputItemId(), record.visualSummary(), record.seed()))
                .toList();
    }

    /**
     * Stamps the proposed variation metadata before the output is installed.
     * This does not write history; callers must commit the record only after
     * the crafting table has accepted and armed the generated result.
     */
    public static void attachVariationMetadata(ItemStack output, VariationContext context) {
        if (output == null || output.isEmpty() || context == null || !context.enabled()) return;
        CompoundTag root = output.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag aicraft = root.getCompound("aicraft").copy();
        aicraft.putString("variationConcept", context.concept());
        aicraft.putString("variationRecipeFingerprint", context.recipeFingerprint());
        aicraft.putInt("variationIndex", context.variationIndex());
        aicraft.putLong("variationSeed", context.seed());
        aicraft.putInt("previousVariationCount", context.previous().size());
        root.put("aicraft", aicraft);
        output.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    /**
     * Stores metadata on the exact generated output and commits the successful
     * variant to world SavedData. Call only after the crafting block accepts it.
     */
    public void recordAcceptedVariant(
            UUID playerId, String concept, ItemStackArray recipe,
            ItemStack output, VariationContext context) {
        if (playerId == null || output == null || output.isEmpty()
                || context == null || !context.enabled()) {
            return;
        }

        String normalizedConcept = normalizeConcept(concept);
        String fingerprint = recipeFingerprint(recipe);
        if (!normalizedConcept.equals(context.concept())
                || !fingerprint.equals(context.recipeFingerprint())) {
            throw new IllegalStateException("Variation context does not match the accepted craft.");
        }

        CompoundTag aicraft = MainItem.getAICraftData(output);
        String generatedId = aicraft.getString("id");
        String displayName = output.getHoverName().getString();
        String templateId = aicraft.getString("templateRegistryId");
        if (templateId.isBlank()) templateId = aicraft.getString("itemClass");
        String outputItemId = BuiltInRegistries.ITEM.getKey(output.getItem()).toString();
        String visualSummary = aicraft.getString("visualDescription");
        if (visualSummary.isBlank()) visualSummary = aicraft.getString("visual_description");

        if (!normalizedConcept.equals(aicraft.getString("variationConcept"))
                || !fingerprint.equals(aicraft.getString("variationRecipeFingerprint"))
                || context.variationIndex() != aicraft.getInt("variationIndex")
                || context.seed() != aicraft.getLong("variationSeed")) {
            throw new IllegalStateException("Accepted output is missing its prepared variation metadata.");
        }

        records.removeIf(record -> record.playerId().equals(playerId.toString())
                && record.concept().equals(normalizedConcept)
                && record.recipeFingerprint().equals(fingerprint)
                && record.seed() == context.seed());

        records.add(new VariantRecord(
                playerId.toString(), normalizedConcept, fingerprint,
                generatedId, limit(displayName, 128), limit(templateId, 128),
                limit(outputItemId, 128), limit(visualSummary, MAX_DESCRIPTION_LENGTH),
                context.variationIndex(), context.seed(), System.currentTimeMillis()));

        trimHistory();
        setDirty();
    }

    private void trimHistory() {
        while (records.size() > MAX_RECORDS) {
            records.remove(0);
        }
        // Keep only the most recent bounded set for each player/concept/recipe.
        List<String> groups = records.stream()
                .map(record -> record.playerId() + "|" + record.concept() + "|" + record.recipeFingerprint())
                .distinct()
                .toList();
        for (String group : groups) {
            List<VariantRecord> same = records.stream()
                    .filter(value -> group.equals(value.playerId() + "|" + value.concept()
                            + "|" + value.recipeFingerprint()))
                    .sorted(Comparator.comparingLong(VariantRecord::createdAt))
                    .toList();
            int excess = Math.max(0, same.size() - MAX_VARIANTS_PER_CONCEPT);
            for (int i = 0; i < excess; i++) {
                records.remove(same.get(i));
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (VariantRecord record : records) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Player", record.playerId());
            entry.putString("Concept", record.concept());
            entry.putString("RecipeFingerprint", record.recipeFingerprint());
            entry.putString("GeneratedId", record.generatedId());
            entry.putString("DisplayName", record.displayName());
            entry.putString("TemplateId", record.templateId());
            entry.putString("OutputItemId", record.outputItemId());
            entry.putString("VisualSummary", record.visualSummary());
            entry.putInt("VariationIndex", record.variationIndex());
            entry.putLong("Seed", record.seed());
            entry.putLong("CreatedAt", record.createdAt());
            list.add(entry);
        }
        tag.put("Variants", list);
        tag.putInt("SchemaVersion", 1);
        return tag;
    }

    private static CraftVariationHistorySavedData load(
            CompoundTag tag, HolderLookup.Provider registries) {
        CraftVariationHistorySavedData data = new CraftVariationHistorySavedData();
        if (!tag.contains("Variants", Tag.TAG_LIST)) return data;
        ListTag list = tag.getList("Variants", Tag.TAG_COMPOUND);
        int start = Math.max(0, list.size() - MAX_RECORDS);
        for (int i = start; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            String player = entry.getString("Player");
            String concept = entry.getString("Concept");
            String fingerprint = entry.getString("RecipeFingerprint");
            String generatedId = entry.getString("GeneratedId");
            if (player.isBlank() || concept.isBlank() || fingerprint.isBlank() || generatedId.isBlank()) {
                continue;
            }
            data.records.add(new VariantRecord(
                    player, concept, fingerprint, generatedId,
                    limit(entry.getString("DisplayName"), 128),
                    limit(entry.getString("TemplateId"), 128),
                    limit(entry.getString("OutputItemId"), 128),
                    limit(entry.getString("VisualSummary"), MAX_DESCRIPTION_LENGTH),
                    Math.max(1, entry.getInt("VariationIndex")),
                    entry.getLong("Seed"), Math.max(0L, entry.getLong("CreatedAt"))));
        }
        data.trimHistory();
        return data;
    }

    public static String recipeFingerprint(ItemStackArray recipe) {
        if (recipe == null || recipe.items == null || recipe.items.length != 9) return "";
        StringBuilder canonical = new StringBuilder(1024);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = recipe.items[slot];
            canonical.append(slot).append('=');
            if (stack == null || stack.isEmpty()) {
                canonical.append("EMPTY;");
                continue;
            }
            canonical.append(BuiltInRegistries.ITEM.getKey(stack.getItem())).append('|')
                    .append(stack.getCount()).append('|')
                    .append(stack.getDamageValue()).append('|')
                    .append(stack.getComponentsPatch()).append(';');
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable.", impossible);
        }
    }

    private static String normalizeConcept(String concept) {
        if (concept == null) return "";
        return concept.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private static String limit(String value, int maxLength) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    private record VariantRecord(
            String playerId, String concept, String recipeFingerprint,
            String generatedId, String displayName, String templateId,
            String outputItemId, String visualSummary, int variationIndex,
            long seed, long createdAt) {
    }

    public record PreviousVariant(
            int variationIndex, String generatedId, String displayName,
            String templateId, String outputItemId, String visualSummary, long seed) {
    }

    public record VariationContext(
            String concept, String recipeFingerprint, int variationIndex,
            long seed, List<PreviousVariant> previous) {
        public VariationContext {
            previous = List.copyOf(previous == null ? List.of() : previous);
        }

        public boolean enabled() {
            return concept != null && !concept.isBlank()
                    && recipeFingerprint != null && !recipeFingerprint.isBlank();
        }

        public boolean isRepeat() {
            return !previous.isEmpty();
        }

        public static VariationContext none() {
            return new VariationContext("", "", 1, 0L, List.of());
        }
    }
}
