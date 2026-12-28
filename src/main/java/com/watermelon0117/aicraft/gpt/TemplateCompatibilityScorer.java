package com.watermelon0117.aicraft.gpt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ranks existing registered templates by how closely their real, inspectable
 * implementation matches the requested output family.
 *
 * This class does not invent or implement mechanics. Its score is a catalogue
 * ordering hint only; the selected template/output adapter and the fresh
 * AICraft result are still validated by the authoritative runtime checks.
 */
public final class TemplateCompatibilityScorer {
    private TemplateCompatibilityScorer() {
    }

    public record Fit(int score, List<String> reasons) {
        public Fit {
            reasons = List.copyOf(reasons == null ? List.of() : reasons);
        }

        public String summary() {
            return reasons.isEmpty() ? "no family-specific evidence" : String.join("; ", reasons);
        }
    }

    /**
     * Scores one ITEM template from registry-derived facts. All arguments are
     * metadata captured from the live Item implementation; display names and
     * generated artwork are deliberately not accepted as mechanic evidence.
     */
    public static Fit itemFit(
            String requestedOutputKind,
            String recipeShape,
            String classHierarchy,
            String components,
            String tags,
            String inspectedFeatures,
            String trustedOutputAdapters
    ) {
        String kind = normalize(requestedOutputKind);
        String shape = normalize(recipeShape);
        String classes = normalize(classHierarchy);
        String componentFacts = normalize(components);
        String tagFacts = normalize(tags);
        String features = normalize(inspectedFeatures);
        String adapters = normalize(trustedOutputAdapters);

        int score = 0;
        List<String> reasons = new ArrayList<>();

        switch (kind) {
            case "block" -> {
                score -= 80;
                reasons.add("BLOCK requested; this entry is an ITEM template");
            }
            case "food" -> {
                if (containsAny(componentFacts, "food", "consumable")) {
                    score += 35;
                    reasons.add("registered stack has food/consumption component");
                }
                if (containsAny(features, "real food", "consumption", "consumed")) {
                    score += 35;
                    reasons.add("runtime inspection found consumption behavior");
                }
                if (containsAny(tagFacts, "c foods", "forge foods", "foods")) {
                    score += 15;
                    reasons.add("registered food tag");
                }
                if (score == 0) {
                    score -= 20;
                    reasons.add("no food behavior evidence on this template");
                }
            }
            case "brush" -> {
                if (classes.contains("brushitem")) {
                    score += 75;
                    reasons.add("native BrushItem implementation");
                }
                if (features.contains("archaeology brushing")) {
                    score += 30;
                    reasons.add("runtime inspection found archaeology brushing");
                }
                if (score == 0) {
                    score -= 35;
                    reasons.add("no native brush behavior evidence");
                }
            }
            case "armor" -> {
                if (classes.contains("armoritem")) {
                    score += 75;
                    reasons.add("native ArmorItem implementation");
                }
                if (classes.contains("equipable") || features.contains("can be equipped")) {
                    score += 25;
                    reasons.add("equipment-slot behavior is present");
                }
                if (score == 0) {
                    score -= 35;
                    reasons.add("no equipment behavior evidence");
                }
            }
            case "elytra" -> {
                boolean elytraClass = classes.contains("elytraitem");
                boolean activation = features.contains("can activate elytra flight");
                boolean flightTick = features.contains("can continue elytra flight");
                if (elytraClass) {
                    score += 70;
                    reasons.add("native ElytraItem implementation");
                }
                if (activation) {
                    score += 25;
                    reasons.add("native flight activation hook detected");
                }
                if (flightTick) {
                    score += 25;
                    reasons.add("native flight-tick hook detected");
                }
                if (!activation || !flightTick) {
                    score -= 20;
                    reasons.add("flight behavior evidence is incomplete");
                }
                if (score == 0) {
                    score -= 35;
                    reasons.add("no native flight behavior evidence");
                }
            }
            case "tool" -> {
                String expected = expectedToolClass(shape);
                if (!expected.isBlank() && classes.contains(expected)) {
                    score += 85;
                    reasons.add("native " + shape + " implementation matches recipe shape");
                } else if (containsAny(classes,
                        "pickaxeitem", "axeitem", "shovelitem", "hoeitem", "diggeritem")) {
                    score += 45;
                    reasons.add("native mining-tool implementation");
                }
                int nativeMiningFacts = countMiningFacts(features);
                if (nativeMiningFacts > 0) {
                    score += Math.min(30, nativeMiningFacts * 10);
                    reasons.add(nativeMiningFacts + " mining/tilling behavior fact(s) detected");
                }
                if (score == 0) {
                    score -= 25;
                    reasons.add("no native mining/tilling behavior evidence");
                }
            }
            case "", "item" -> reasons.add("generic item family; no specialized family bias");
            default -> reasons.add("unrecognized family; no compatibility bonus applied");
        }

        // Adapters are routing capabilities, not proof of mechanics. They are
        // exposed as a reason only when a registered adapter is actually present.
        if (!adapters.isBlank() && !adapters.equals("none") && !adapters.equals("unknown")) {
            score += 12;
            reasons.add("registered AICraft output route is available (routing only, not mechanic proof)");
        }

        return new Fit(score, reasons);
    }

    /** Ranks a registered BLOCK template without conflating Block and BlockItem. */
    public static Fit blockFit(
            String requestedOutputKind,
            boolean placeable,
            boolean hasBlockEntity,
            String tags,
            String classHierarchy
    ) {
        String kind = normalize(requestedOutputKind);
        int score = 0;
        List<String> reasons = new ArrayList<>();
        if ("block".equals(kind)) {
            score += placeable ? 70 : -60;
            reasons.add(placeable ? "registered block has a placeable item" : "block has no placeable item");
            if (hasBlockEntity) {
                score += 10;
                reasons.add("block has a BlockEntity implementation");
            }
            if (tags != null && !tags.isBlank() && !"unknown".equalsIgnoreCase(tags)) {
                score += 2;
                reasons.add("registered BlockState tags are available");
            }
        } else if (!kind.isBlank() && !"item".equals(kind)) {
            score -= 45;
            reasons.add("requested output family is not BLOCK");
        }
        if (classHierarchy != null && classHierarchy.toLowerCase(Locale.ROOT).contains("entityblock")
                && hasBlockEntity && !reasons.contains("block has a BlockEntity implementation")) {
            reasons.add("EntityBlock implementation");
        }
        return new Fit(score, reasons);
    }

    private static String expectedToolClass(String shape) {
        return switch (shape) {
            case "pickaxe" -> "pickaxeitem";
            case "axe" -> "axeitem";
            case "shovel" -> "shovelitem";
            case "hoe" -> "hoeitem";
            default -> "";
        };
    }

    private static int countMiningFacts(String features) {
        int count = 0;
        if (features.contains("can mine with pickaxe")) count++;
        if (features.contains("can mine with axe")) count++;
        if (features.contains("can mine with shovel")) count++;
        if (features.contains("can mine with hoe")) count++;
        if (features.contains("can till hoe")) count++;
        return count;
    }

    private static boolean containsAny(String value, String... fragments) {
        for (String fragment : fragments) {
            if (value.contains(fragment)) return true;
        }
        return false;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replace('_', ' ').replace('-', ' ').replace(':', ' ')
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    /** Pure regression fixtures; requires no world, network, or mutable registry. */
    public static boolean selfTest() {
        Fit generic = itemFit("brush", "", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "none");
        Fit brush = itemFit("brush", "Brush", "net.minecraft.world.item.BrushItem",
                "", "", "Can perform archaeology brushing", "none");
        Fit genericArmor = itemFit("armor", "Helmet", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "none");
        Fit armor = itemFit("armor", "Helmet", "net.minecraft.world.item.ArmorItem>net.minecraft.world.item.Equipable",
                "", "", "Can be equipped", "none");
        Fit genericTool = itemFit("tool", "Pickaxe", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "none");
        Fit pickaxe = itemFit("tool", "Pickaxe", "net.minecraft.world.item.PickaxeItem>net.minecraft.world.item.DiggerItem",
                "", "", "Can mine with pickaxe rules", "none");
        Fit genericFlight = itemFit("elytra", "", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "none");
        Fit elytra = itemFit("elytra", "", "net.minecraft.world.item.ElytraItem",
                "", "", "Can activate elytra flight (canElytraFly hook override); "
                        + "Can continue elytra flight (elytraFlightTick hook override)", "none");
        Fit genericFood = itemFit("food", "", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "none");
        Fit food = itemFit("food", "", "net.minecraft.world.item.Item",
                "minecraft:food", "", "Has real food/consumption behavior", "none");
        Fit adapterRoute = itemFit("item", "", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "aicraft:registered_adapter");
        Fit noAdapterRoute = itemFit("item", "", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "none");
        Fit brushWithGenericRoute = itemFit("brush", "Brush", "net.minecraft.world.item.Item",
                "", "", "No verifiable gameplay behavior was found", "aicraft:generic_item_route");
        Fit placeableBlock = blockFit("block", true, false, "mineable/pickaxe",
                "net.minecraft.world.level.block.Block");
        Fit nonPlaceableBlock = blockFit("block", false, false, "unknown",
                "net.minecraft.world.level.block.Block");

        return brush.score() > generic.score()
                && armor.score() > genericArmor.score()
                && pickaxe.score() > genericTool.score()
                && elytra.score() > genericFlight.score()
                && food.score() > genericFood.score()
                && adapterRoute.score() > noAdapterRoute.score()
                && adapterRoute.summary().contains("routing only, not mechanic proof")
                && brush.score() > brushWithGenericRoute.score()
                && brushWithGenericRoute.summary().contains("no native brush behavior evidence")
                && placeableBlock.score() > nonPlaceableBlock.score();
    }
}
