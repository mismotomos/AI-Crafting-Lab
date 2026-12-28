package com.mismotomos.aicraft.composition;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Clean-room composition decision engine for AICraft.
 *
 * The engine chooses one already-registered behavior template and one trusted
 * fresh-output route. Recipe ingredients can improve material/role matching
 * and request only state transfers already supported by that route. This
 * class never combines executable behavior from multiple candidates.
 *
 * This domain layer is deliberately independent of provider SDKs, Minecraft
 * registries, and any external mod implementation. Platform-specific code
 * converts live registry/ItemStack facts into these immutable descriptions.
 */
public final class TemplateCompositionEngine {
    private static final Pattern REGISTRY_ID =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final Pattern ADAPTER_ID =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    private TemplateCompositionEngine() {
    }

    public enum TemplateKind {
        ITEM,
        BLOCK
    }

    public enum OutputFamily {
        ITEM,
        BLOCK,
        FOOD,
        BRUSH,
        ARMOR,
        TOOL,
        ELYTRA
    }

    public enum Evidence {
        VERIFIED,
        MISSING,
        UNKNOWN
    }

    public enum FitStatus {
        COMPATIBLE,
        UNKNOWN,
        MISSING,
        REJECTED
    }

    /**
     * A request is only a declaration of what the result needs. It does not
     * grant permission to execute a mechanic or transfer arbitrary data.
     */
    public record Request(
            OutputFamily outputFamily,
            Set<String> requiredMechanics,
            Set<String> requiredStateTransfers,
            Set<String> preferredIngredientRoles
    ) {
        public Request {
            Objects.requireNonNull(outputFamily, "outputFamily");
            requiredMechanics = normalized(requiredMechanics);
            requiredStateTransfers = normalized(requiredStateTransfers);
            preferredIngredientRoles = normalized(preferredIngredientRoles);
            if (outputFamily == OutputFamily.BLOCK && !requiredMechanics.isEmpty()) {
                // A block's special mechanics must be backed by an explicit
                // block adapter in the same selected template route.
            }
        }
    }

    /**
     * Facts for one exact registry entry. All evidence is scoped to this
     * candidate, so facts from different items can never be combined.
     */
    public record Candidate(
            String registryId,
            TemplateKind templateKind,
            Set<OutputFamily> outputFamilies,
            String freshOutputAdapterId,
            Set<String> verifiedMechanics,
            Set<String> missingMechanics,
            Set<String> unknownMechanics,
            Set<String> supportedStateTransfers,
            Set<String> unknownStateTransfers,
            Set<String> ingredientRoles,
            boolean placeable,
            boolean generationAllowed
    ) {
        public Candidate {
            if (registryId == null || !REGISTRY_ID.matcher(registryId).matches()) {
                throw new IllegalArgumentException("Candidate requires an exact lowercase namespaced registry ID.");
            }
            Objects.requireNonNull(templateKind, "templateKind");
            outputFamilies = immutableEnumSet(outputFamilies);
            freshOutputAdapterId = freshOutputAdapterId == null ? "" : freshOutputAdapterId.trim();
            if (!freshOutputAdapterId.isEmpty() && !ADAPTER_ID.matcher(freshOutputAdapterId).matches()) {
                throw new IllegalArgumentException("Fresh output adapter must be an exact lowercase namespaced ID.");
            }
            verifiedMechanics = normalized(verifiedMechanics);
            missingMechanics = normalized(missingMechanics);
            unknownMechanics = normalized(unknownMechanics);
            supportedStateTransfers = normalized(supportedStateTransfers);
            unknownStateTransfers = normalized(unknownStateTransfers);
            ingredientRoles = normalized(ingredientRoles);
        }
    }

    public record Evaluation(
            Candidate candidate,
            FitStatus status,
            int matchedIngredientRoles,
            Set<String> missingRequirements,
            Set<String> unknownRequirements,
            String reason
    ) {
        public Evaluation {
            Objects.requireNonNull(candidate, "candidate");
            Objects.requireNonNull(status, "status");
            missingRequirements = Set.copyOf(missingRequirements);
            unknownRequirements = Set.copyOf(unknownRequirements);
            reason = reason == null ? "" : reason;
        }
    }

    public record Decision(
            Optional<Candidate> selected,
            List<Evaluation> evaluations,
            String explanation
    ) {
        public Decision {
            selected = selected == null ? Optional.empty() : selected;
            evaluations = List.copyOf(evaluations == null ? List.of() : evaluations);
            explanation = explanation == null ? "" : explanation;
        }
    }

    /**
     * Evaluates every candidate independently. Only COMPATIBLE candidates can
     * be selected. An UNKNOWN or MISSING candidate is never used as a fallback.
     */
    public static Decision choose(Request request, Collection<Candidate> candidates) {
        Objects.requireNonNull(request, "request");
        if (candidates == null || candidates.isEmpty()) {
            return new Decision(Optional.empty(), List.of(),
                    "No registered templates were supplied; result remains MISSING.");
        }

        List<Evaluation> evaluations = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (candidate == null) continue;
            evaluations.add(evaluate(request, candidate));
        }

        evaluations.sort(Comparator
                .comparingInt((Evaluation value) -> statusOrder(value.status()))
                .thenComparing(Comparator.comparingInt(Evaluation::matchedIngredientRoles).reversed())
                .thenComparing(value -> value.candidate().registryId()));

        Optional<Candidate> selected = evaluations.stream()
                .filter(value -> value.status() == FitStatus.COMPATIBLE)
                .map(Evaluation::candidate)
                .findFirst();

        String explanation = selected
                .map(value -> "Selected exactly one compatible template: " + value.registryId()
                        + " via " + value.freshOutputAdapterId() + ".")
                .orElseGet(() -> summarizeFailure(evaluations));
        return new Decision(selected, evaluations, explanation);
    }

    public static Evaluation evaluate(Request request, Candidate candidate) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(candidate, "candidate");

        if (!candidate.generationAllowed()) {
            return rejected(candidate, "Template is not approved for AICraft generation.");
        }
        TemplateKind expectedKind = request.outputFamily() == OutputFamily.BLOCK
                ? TemplateKind.BLOCK : TemplateKind.ITEM;
        if (candidate.templateKind() != expectedKind) {
            return rejected(candidate, "Template registry kind does not match the requested output family.");
        }
        if (!candidate.outputFamilies().contains(request.outputFamily())) {
            return rejected(candidate, "No fresh-output route declares support for the requested family.");
        }
        if (candidate.freshOutputAdapterId().isBlank()) {
            return rejected(candidate, "No trusted fresh-output adapter is registered for this template.");
        }
        if (request.outputFamily() == OutputFamily.BLOCK && !candidate.placeable()) {
            return rejected(candidate, "The selected block template has no placeable registered item.");
        }

        Set<String> missing = new LinkedHashSet<>();
        Set<String> unknown = new LinkedHashSet<>();
        for (String required : request.requiredMechanics()) {
            if (candidate.verifiedMechanics().contains(required)) continue;
            if (candidate.unknownMechanics().contains(required)) unknown.add("mechanic:" + required);
            else missing.add("mechanic:" + required);
        }
        for (String required : request.requiredStateTransfers()) {
            if (candidate.supportedStateTransfers().contains(required)) continue;
            if (candidate.unknownStateTransfers().contains(required)) unknown.add("transfer:" + required);
            else missing.add("transfer:" + required);
        }

        int roleMatches = (int) request.preferredIngredientRoles().stream()
                .filter(candidate.ingredientRoles()::contains)
                .count();

        if (!unknown.isEmpty()) {
            return new Evaluation(candidate, FitStatus.UNKNOWN, roleMatches, missing, unknown,
                    "At least one required fact is unknown on this exact candidate; it cannot be selected as verified.");
        }
        if (!missing.isEmpty()) {
            return new Evaluation(candidate, FitStatus.MISSING, roleMatches, missing, unknown,
                    "The exact candidate does not provide every required mechanic/state transfer.");
        }
        return new Evaluation(candidate, FitStatus.COMPATIBLE, roleMatches, Set.of(), Set.of(),
                "All requested mechanics and transfers are verified on this one candidate and its fresh-output route.");
    }

    private static Evaluation rejected(Candidate candidate, String reason) {
        return new Evaluation(candidate, FitStatus.REJECTED, 0, Set.of(), Set.of(), reason);
    }

    private static int statusOrder(FitStatus status) {
        return switch (status) {
            case COMPATIBLE -> 0;
            case UNKNOWN -> 1;
            case MISSING -> 2;
            case REJECTED -> 3;
        };
    }

    private static String summarizeFailure(List<Evaluation> evaluations) {
        boolean unknown = evaluations.stream().anyMatch(value -> value.status() == FitStatus.UNKNOWN);
        boolean missing = evaluations.stream().anyMatch(value -> value.status() == FitStatus.MISSING);
        if (unknown) return "No fully compatible template was proven; at least one candidate has UNKNOWN evidence.";
        if (missing) return "No single candidate supplies all required features; result remains MISSING.";
        return "No candidate has a permitted fresh-output route for the requested family.";
    }

    private static Set<String> normalized(Collection<String> values) {
        if (values == null || values.isEmpty()) return Set.of();
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String raw : values) {
            if (raw == null) continue;
            String value = raw.trim().toLowerCase(Locale.ROOT);
            if (!value.isEmpty()) result.add(value);
        }
        return Set.copyOf(result);
    }

    private static Set<OutputFamily> immutableEnumSet(Collection<OutputFamily> values) {
        if (values == null || values.isEmpty()) return Set.of();
        return Set.copyOf(values);
    }

    /**
     * Deterministic contract tests for the clean-room engine. These fixtures
     * encode product rules, not copied tests or implementation details.
     */
    public static boolean selfTest() {
        Candidate generic = candidate(
                "minecraft:stick", TemplateKind.ITEM, Set.of(OutputFamily.ITEM),
                "aicraft:generic_fresh_item", Set.of(), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of("handle"), false, true);
        Candidate realBrush = candidate(
                "minecraft:brush", TemplateKind.ITEM, Set.of(OutputFamily.BRUSH),
                "aicraft:fresh_brush", Set.of("archaeology_brushing"), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of("brush_bristle", "handle"), false, true);
        Candidate fakeBrushByName = candidate(
                "example:brush_block", TemplateKind.BLOCK, Set.of(OutputFamily.BLOCK),
                "aicraft:fresh_block", Set.of(), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of("brush_bristle"), true, true);

        Request brushRequest = new Request(OutputFamily.BRUSH,
                Set.of("archaeology_brushing"), Set.of(),
                Set.of("brush_bristle", "handle"));
        Decision brushChoice = choose(brushRequest,
                List.of(generic, fakeBrushByName, realBrush));
        if (brushChoice.selected().isEmpty()
                || !"minecraft:brush".equals(brushChoice.selected().get().registryId())) return false;

        Candidate flightOnly = candidate(
                "moda:wing_core", TemplateKind.ITEM, Set.of(OutputFamily.ELYTRA),
                "aicraft:fresh_elytra", Set.of("flight"), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of(), false, true);
        Candidate energyOnly = candidate(
                "modb:power_cell", TemplateKind.ITEM, Set.of(OutputFamily.ELYTRA),
                "aicraft:fresh_elytra", Set.of("energy_storage"), Set.of(), Set.of(),
                Set.of("energy_transfer"), Set.of(), Set.of(), false, true);
        Request impossibleMerge = new Request(OutputFamily.ELYTRA,
                Set.of("flight", "energy_storage"), Set.of("energy_transfer"), Set.of());
        Decision noFusion = choose(impossibleMerge, List.of(flightOnly, energyOnly));
        if (noFusion.selected().isPresent()) return false;

        Candidate unknownFlight = candidate(
                "modc:uninspected_wings", TemplateKind.ITEM, Set.of(OutputFamily.ELYTRA),
                "aicraft:fresh_elytra", Set.of(), Set.of(), Set.of("flight"),
                Set.of("energy_transfer"), Set.of(), Set.of(), false, true);
        Decision unknownDecision = choose(
                new Request(OutputFamily.ELYTRA, Set.of("flight"), Set.of(), Set.of()),
                List.of(unknownFlight));
        if (unknownDecision.selected().isPresent()
                || unknownDecision.evaluations().get(0).status() != FitStatus.UNKNOWN) return false;

        Candidate nonPlaceable = candidate(
                "modd:decorative_block", TemplateKind.BLOCK, Set.of(OutputFamily.BLOCK),
                "aicraft:fresh_block", Set.of(), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of(), false, true);
        Decision blockDecision = choose(
                new Request(OutputFamily.BLOCK, Set.of(), Set.of(), Set.of()),
                List.of(nonPlaceable));
        if (blockDecision.selected().isPresent()
                || blockDecision.evaluations().get(0).status() != FitStatus.REJECTED) return false;

        Candidate tieB = candidate(
                "modz:brush", TemplateKind.ITEM, Set.of(OutputFamily.BRUSH),
                "aicraft:fresh_brush", Set.of("archaeology_brushing"), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of("handle"), false, true);
        Candidate tieA = candidate(
                "moda:brush", TemplateKind.ITEM, Set.of(OutputFamily.BRUSH),
                "aicraft:fresh_brush", Set.of("archaeology_brushing"), Set.of(), Set.of(),
                Set.of(), Set.of(), Set.of("handle"), false, true);
        Decision stableTie = choose(
                new Request(OutputFamily.BRUSH, Set.of("archaeology_brushing"), Set.of(), Set.of()),
                List.of(tieB, tieA));
        return stableTie.selected().isPresent()
                && "moda:brush".equals(stableTie.selected().get().registryId())
                && brushChoice.evaluations().stream()
                        .noneMatch(value -> value.candidate().registryId().equals("minecraft:stick")
                                && value.status() == FitStatus.COMPATIBLE);
    }

    private static Candidate candidate(
            String id, TemplateKind kind, Set<OutputFamily> families, String adapter,
            Set<String> verified, Set<String> missing, Set<String> unknown,
            Set<String> transfers, Set<String> unknownTransfers, Set<String> roles,
            boolean placeable, boolean allowed) {
        return new Candidate(id, kind, families, adapter, verified, missing, unknown,
                transfers, unknownTransfers, roles, placeable, allowed);
    }
}
