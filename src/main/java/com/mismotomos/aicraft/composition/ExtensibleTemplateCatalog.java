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
 * Extensible, evidence-first catalogue for any registered ITEM or BLOCK
 * implementation. Output kinds and capabilities are namespaced strings,
 * deliberately not closed enums: a new modded class, block form or mechanic
 * can be added by registering a reviewed first-party adapter without changing
 * this catalogue's decision algorithm.
 *
 * A discovered template is never returned as the crafted result. A route is
 * eligible only when it declares that it creates a fresh AICraft output.
 * Mechanics are selected only when both the exact source template and the
 * adapter's output-side evidence support every requested capability.
 *
 * This class is a clean-room domain component. It does not reflectively load
 * arbitrary classes, copy object fields, execute generated code or call a
 * source mod's Item/Block as the result.
 */
public final class ExtensibleTemplateCatalog {
    private static final Pattern REGISTRY_ID =
            Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    public enum RegistryKind {
        ITEM,
        BLOCK
    }

    public enum Status {
        SELECTED,
        UNKNOWN,
        MISSING,
        REJECTED
    }

    public record Template(
            String registryId,
            RegistryKind kind,
            Set<String> classLineage,
            Set<String> tags,
            Set<String> verifiedCapabilities,
            Set<String> unknownCapabilities,
            Set<String> missingCapabilities,
            Set<String> ingredientRoles,
            boolean placeable
    ) {
        public Template {
            registryId = normalizeId(registryId);
            requireId(registryId, "template registry ID");
            Objects.requireNonNull(kind, "kind");
            classLineage = normalized(classLineage);
            tags = normalized(tags);
            verifiedCapabilities = normalized(verifiedCapabilities);
            unknownCapabilities = normalized(unknownCapabilities);
            missingCapabilities = normalized(missingCapabilities);
            ingredientRoles = normalized(ingredientRoles);
            if (kind == RegistryKind.ITEM && placeable) {
                throw new IllegalArgumentException("Only a BLOCK template can be marked placeable.");
            }
        }
    }

    /**
     * Adapter IDs are first-party AICraft integration points. supported kinds
     * are exact template classes/IDs; outputKinds and capability IDs are
     * extensible namespaced values, not a hard-coded vanilla-only list.
     */
    public record Adapter(
            String id,
            RegistryKind sourceKind,
            Set<String> supportedTemplateIds,
            Set<String> supportedClassNames,
            Set<String> outputKinds,
            Set<String> verifiedCapabilities,
            Set<String> unknownCapabilities,
            Set<String> missingCapabilities,
            Set<String> supportedStateTransfers,
            Set<String> unknownStateTransfers,
            boolean createsFreshAICraftOutput,
            boolean createsPlaceableOutput
    ) {
        public Adapter {
            id = normalizeId(id);
            requireId(id, "adapter ID");
            Objects.requireNonNull(sourceKind, "sourceKind");
            supportedTemplateIds = normalized(supportedTemplateIds);
            supportedClassNames = normalized(supportedClassNames);
            outputKinds = normalized(outputKinds);
            verifiedCapabilities = normalized(verifiedCapabilities);
            unknownCapabilities = normalized(unknownCapabilities);
            missingCapabilities = normalized(missingCapabilities);
            supportedStateTransfers = normalized(supportedStateTransfers);
            unknownStateTransfers = normalized(unknownStateTransfers);
            if (supportedTemplateIds.isEmpty() && supportedClassNames.isEmpty()) {
                throw new IllegalArgumentException("An adapter must target an exact template ID or class name.");
            }
        }

        public boolean supports(Template template) {
            if (template == null || template.kind() != sourceKind) return false;
            if (supportedTemplateIds.contains(template.registryId())) return true;
            return template.classLineage().stream().anyMatch(supportedClassNames::contains);
        }
    }

    public record Request(
            String outputKind,
            RegistryKind sourceKind,
            Set<String> requiredCapabilities,
            Set<String> requiredStateTransfers,
            Set<String> preferredIngredientRoles,
            boolean requirePlaceableOutput
    ) {
        public Request {
            outputKind = normalizeId(outputKind);
            requireId(outputKind, "requested output kind");
            Objects.requireNonNull(sourceKind, "sourceKind");
            requiredCapabilities = normalized(requiredCapabilities);
            requiredStateTransfers = normalized(requiredStateTransfers);
            preferredIngredientRoles = normalized(preferredIngredientRoles);
            if (requirePlaceableOutput && sourceKind != RegistryKind.BLOCK) {
                throw new IllegalArgumentException("Placeable output requires a BLOCK source template.");
            }
        }
    }

    public record Evaluation(
            Template template,
            Optional<Adapter> adapter,
            Status status,
            int matchedIngredientRoles,
            Set<String> missingRequirements,
            Set<String> unknownRequirements,
            String reason
    ) {
        public Evaluation {
            Objects.requireNonNull(template, "template");
            adapter = adapter == null ? Optional.empty() : adapter;
            Objects.requireNonNull(status, "status");
            missingRequirements = Set.copyOf(missingRequirements == null ? Set.of() : missingRequirements);
            unknownRequirements = Set.copyOf(unknownRequirements == null ? Set.of() : unknownRequirements);
            reason = reason == null ? "" : reason;
        }
    }

    public record Decision(Optional<Template> selected, Optional<Adapter> selectedAdapter,
                           List<Evaluation> evaluations, String explanation) {
        public Decision {
            selected = selected == null ? Optional.empty() : selected;
            selectedAdapter = selectedAdapter == null ? Optional.empty() : selectedAdapter;
            evaluations = List.copyOf(evaluations == null ? List.of() : evaluations);
            explanation = explanation == null ? "" : explanation;
            if (selected.isPresent() != selectedAdapter.isPresent()) {
                throw new IllegalArgumentException("A selected template and its exact adapter must be returned together.");
            }
        }
    }

    public record Page<T>(List<T> entries, int offset, int pageSize, int total,
                          boolean hasMore, int nextOffset) {
        public Page {
            entries = List.copyOf(entries == null ? List.of() : entries);
            if (offset < 0 || pageSize < 1 || total < 0 || nextOffset < 0) {
                throw new IllegalArgumentException("Invalid catalogue page metadata.");
            }
            if (entries.size() > pageSize || offset + entries.size() > total) {
                throw new IllegalArgumentException("Catalogue page exceeds its declared bounds.");
            }
            if (hasMore != (offset + entries.size() < total)) {
                throw new IllegalArgumentException("hasMore must reflect actual remaining catalogue entries.");
            }
        }
    }

    private final List<Template> templates;
    private final List<Adapter> adapters;

    public ExtensibleTemplateCatalog(Collection<Template> templates, Collection<Adapter> adapters) {
        List<Template> templateCopy = new ArrayList<>(templates == null ? List.of() : templates);
        List<Adapter> adapterCopy = new ArrayList<>(adapters == null ? List.of() : adapters);
        // Item and Block are separate Minecraft registries. A BlockItem and
        // its corresponding Block may legitimately share the same namespaced
        // ID, so catalogue identity must include the registry kind.
        templateCopy.sort(Comparator.comparing(Template::kind)
                .thenComparing(Template::registryId));
        adapterCopy.sort(Comparator.comparing(Adapter::id));
        ensureUnique(templateCopy.stream()
                .map(template -> template.kind().name() + "|" + template.registryId())
                .toList(), "template registry key");
        ensureUnique(adapterCopy.stream().map(Adapter::id).toList(), "adapter ID");
        this.templates = List.copyOf(templateCopy);
        this.adapters = List.copyOf(adapterCopy);
    }

    /** Complete local index. No adapter-less class is silently removed. */
    public List<Template> allTemplates() {
        return templates;
    }

    public List<Adapter> allAdapters() {
        return adapters;
    }

    public int itemCount() {
        return (int) templates.stream().filter(value -> value.kind() == RegistryKind.ITEM).count();
    }

    public int blockCount() {
        return (int) templates.stream().filter(value -> value.kind() == RegistryKind.BLOCK).count();
    }

    /**
     * Search is paginated over the complete index, including candidates that
     * are presently unsupported. A missing adapter changes selection status,
     * never discoverability.
     */
    public Page<Template> search(String query, RegistryKind kind, int offset, int pageSize) {
        if (offset < 0) throw new IllegalArgumentException("offset cannot be negative.");
        if (pageSize < 1 || pageSize > 100) throw new IllegalArgumentException("pageSize must be 1..100.");
        String needle = normalizeText(query);
        List<Template> matches = templates.stream()
                .filter(value -> kind == null || value.kind() == kind)
                .filter(value -> needle.isEmpty() || searchCorpus(value).contains(needle))
                .toList();
        int safeOffset = Math.min(offset, matches.size());
        int end = Math.min(matches.size(), safeOffset + pageSize);
        List<Template> entries = matches.subList(safeOffset, end);
        boolean hasMore = end < matches.size();
        return new Page<>(entries, safeOffset, pageSize, matches.size(), hasMore,
                hasMore ? end : matches.size());
    }

    public Decision choose(Request request) {
        Objects.requireNonNull(request, "request");
        List<Evaluation> evaluations = new ArrayList<>();
        for (Template template : templates) {
            if (template.kind() != request.sourceKind()) continue;
            List<Adapter> matches = adapters.stream()
                    .filter(adapter -> adapter.outputKinds().contains(request.outputKind()))
                    .filter(adapter -> adapter.supports(template))
                    .toList();
            if (matches.isEmpty()) {
                evaluations.add(evaluateWithoutAdapter(request, template));
            } else {
                for (Adapter adapter : matches) {
                    evaluations.add(evaluate(request, template, adapter));
                }
            }
        }

        evaluations.sort(Comparator
                .comparingInt((Evaluation value) -> statusOrder(value.status()))
                .thenComparing(Comparator.comparingInt(Evaluation::matchedIngredientRoles).reversed())
                .thenComparing(value -> value.template().registryId())
                .thenComparing(value -> value.adapter().map(Adapter::id).orElse("")));

        Optional<Evaluation> best = evaluations.stream()
                .filter(value -> value.status() == Status.SELECTED)
                .findFirst();
        if (best.isPresent()) {
            Evaluation value = best.get();
            return new Decision(Optional.of(value.template()), value.adapter(), evaluations,
                    "Selected " + value.template().registryId() + " via " + value.adapter().orElseThrow().id()
                            + " for extensible output kind " + request.outputKind() + ".");
        }
        boolean unknown = evaluations.stream().anyMatch(value -> value.status() == Status.UNKNOWN);
        boolean missing = evaluations.stream().anyMatch(value -> value.status() == Status.MISSING);
        String explanation = unknown
                ? "No verified route yet: at least one requested fact is UNKNOWN. Keep the candidate visible; do not mark it green."
                : missing
                    ? "Templates were discovered, but no exact adapter proves all requested capabilities/transfers."
                    : "No template of the requested registry kind matched this request.";
        return new Decision(Optional.empty(), Optional.empty(), evaluations, explanation);
    }

    private static Evaluation evaluateWithoutAdapter(Request request, Template template) {
        int roles = roleMatches(request, template);
        Set<String> missing = new LinkedHashSet<>();
        Set<String> unknown = new LinkedHashSet<>();
        for (String capability : request.requiredCapabilities()) {
            if (template.unknownCapabilities().contains(capability)) {
                unknown.add("template_capability:" + capability);
            } else {
                missing.add("output_adapter:" + capability);
            }
        }
        for (String transfer : request.requiredStateTransfers()) {
            missing.add("output_transfer_adapter:" + transfer);
        }
        return new Evaluation(template, Optional.empty(), unknown.isEmpty() ? Status.MISSING : Status.UNKNOWN,
                roles, missing, unknown, "Template remains discoverable, but no fresh AICraft adapter supports it.");
    }

    private static Evaluation evaluate(Request request, Template template, Adapter adapter) {
        int roles = roleMatches(request, template);
        if (!adapter.createsFreshAICraftOutput()) {
            return new Evaluation(template, Optional.of(adapter), Status.REJECTED, roles,
                    Set.of("fresh_aicraft_output"), Set.of(),
                    "Adapter does not promise a fresh AICraft result; the source template can never be the output.");
        }
        if (request.requirePlaceableOutput()
                && (!template.placeable() || !adapter.createsPlaceableOutput())) {
            return new Evaluation(template, Optional.of(adapter), Status.REJECTED, roles,
                    Set.of("placeable_aicraft_block_output"), Set.of(),
                    "The selected route cannot prove a fresh placeable block and its item representation.");
        }

        Set<String> missing = new LinkedHashSet<>();
        Set<String> unknown = new LinkedHashSet<>();
        for (String capability : request.requiredCapabilities()) {
            classifyCapability(capability, template.verifiedCapabilities(), template.unknownCapabilities(),
                    template.missingCapabilities(), adapter.verifiedCapabilities(),
                    adapter.unknownCapabilities(), adapter.missingCapabilities(), missing, unknown);
        }
        for (String transfer : request.requiredStateTransfers()) {
            if (adapter.supportedStateTransfers().contains(transfer)) continue;
            if (adapter.unknownStateTransfers().contains(transfer)) unknown.add("transfer:" + transfer);
            else missing.add("transfer:" + transfer);
        }

        Status status = !unknown.isEmpty() ? Status.UNKNOWN
                : !missing.isEmpty() ? Status.MISSING : Status.SELECTED;
        String reason = switch (status) {
            case SELECTED -> "Every required capability and transfer is supported by this exact template and its fresh-output adapter.";
            case UNKNOWN -> "Some requested behavior or state transfer cannot yet be verified on this exact route.";
            case MISSING -> "The exact template/output adapter does not provide every required behavior or transfer.";
            case REJECTED -> "The adapter is not allowed for this output.";
        };
        return new Evaluation(template, Optional.of(adapter), status, roles, missing, unknown, reason);
    }

    private static void classifyCapability(String capability,
                                           Set<String> templateVerified, Set<String> templateUnknown,
                                           Set<String> templateMissing, Set<String> outputVerified,
                                           Set<String> outputUnknown, Set<String> outputMissing,
                                           Set<String> missing, Set<String> unknown) {
        if (templateMissing.contains(capability) || outputMissing.contains(capability)) {
            missing.add("capability:" + capability);
            return;
        }
        if (templateUnknown.contains(capability) || outputUnknown.contains(capability)) {
            unknown.add("capability:" + capability);
            return;
        }
        if (!templateVerified.contains(capability) || !outputVerified.contains(capability)) {
            missing.add("capability:" + capability);
        }
    }

    private static int roleMatches(Request request, Template template) {
        return (int) request.preferredIngredientRoles().stream()
                .filter(template.ingredientRoles()::contains).count();
    }

    private static int statusOrder(Status status) {
        return switch (status) {
            case SELECTED -> 0;
            case UNKNOWN -> 1;
            case MISSING -> 2;
            case REJECTED -> 3;
        };
    }

    private static String searchCorpus(Template template) {
        return normalizeText(template.registryId() + " " + template.classLineage()
                + " " + template.tags() + " " + template.verifiedCapabilities()
                + " " + template.unknownCapabilities() + " " + template.ingredientRoles());
    }

    private static String normalizeText(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
    }

    private static String normalizeId(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static Set<String> normalized(Collection<String> values) {
        if (values == null || values.isEmpty()) return Set.of();
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String value : values) {
            String normalized = normalizeId(value);
            if (!normalized.isBlank()) result.add(normalized);
        }
        return Set.copyOf(result);
    }

    private static void requireId(String value, String label) {
        if (value == null || !REGISTRY_ID.matcher(value.trim().toLowerCase(Locale.ROOT)).matches()) {
            throw new IllegalArgumentException(label + " must be an exact lowercase namespaced ID.");
        }
    }

    private static void ensureUnique(List<String> values, String label) {
        Set<String> unique = new LinkedHashSet<>();
        for (String value : values) {
            if (!unique.add(value)) throw new IllegalArgumentException("Duplicate " + label + ": " + value);
        }
    }

    /** Regression fixtures for mace, block geometry, arbitrary mod families and evidence boundaries. */
    public static boolean selfTest() {
        Adapter brushRoute = adapter("aicraft:output/brush", RegistryKind.ITEM,
                Set.of("minecraft:brush"), Set.of("net.minecraft.world.item.BrushItem"),
                Set.of("aicraft:item/brush"), Set.of("minecraft:utility/archaeology_brushing"),
                Set.of(), Set.of(), Set.of(), Set.of(), true, false);
        Template brush = template("minecraft:brush", RegistryKind.ITEM,
                Set.of("net.minecraft.world.item.BrushItem"), Set.of("minecraft:tools"),
                Set.of("minecraft:utility/archaeology_brushing"), Set.of(), Set.of(),
                Set.of("brush_bristle", "handle"), false);

        Adapter stairsRoute = adapter("aicraft:block/stairs", RegistryKind.BLOCK,
                Set.of("minecraft:stone_stairs"), Set.of("net.minecraft.world.level.block.StairBlock"),
                Set.of("aicraft:block/stairs"),
                Set.of("minecraft:block/placement", "minecraft:block/stair_shape"),
                Set.of(), Set.of(), Set.of("minecraft:hardness", "minecraft:tool_rules"),
                Set.of(), true, true);
        Template stairs = template("minecraft:stone_stairs", RegistryKind.BLOCK,
                Set.of("net.minecraft.world.level.block.StairBlock"),
                Set.of("minecraft:mineable/pickaxe"),
                Set.of("minecraft:block/placement", "minecraft:block/stair_shape"),
                Set.of(), Set.of(), Set.of("block_material"), true);

        Adapter orbitalRoute = adapter("examplemod:aicraft_orb", RegistryKind.ITEM,
                Set.of(), Set.of("examplemod.items.OrbitingCoreItem"), Set.of("examplemod:item/orb"),
                Set.of("examplemod:orbiting", "examplemod:stored_energy"), Set.of(), Set.of(), Set.of(),
                Set.of(), true, false);
        Template orbitalCore = template("examplemod:orbiting_core", RegistryKind.ITEM,
                Set.of("examplemod.items.OrbitingCoreItem", "net.minecraft.world.item.Item"),
                Set.of("examplemod:cores"), Set.of("examplemod:orbiting", "examplemod:stored_energy"),
                Set.of(), Set.of(), Set.of("core_material"), false);

        Template unknownMachine = template("othermod:unknown_machine", RegistryKind.BLOCK,
                Set.of("othermod.block.MachineBlock"), Set.of("othermod:machines"), Set.of(),
                Set.of("othermod:energy_network"), Set.of(), Set.of("machine_body"), true);
        Adapter unknownMachineRoute = adapter("aicraft:block/unknown_machine", RegistryKind.BLOCK,
                Set.of("othermod:unknown_machine"), Set.of(), Set.of("aicraft:block/machine"),
                Set.of(), Set.of("othermod:energy_network"), Set.of(), Set.of(),
                Set.of("othermod:energy_network"), true, true);

        ExtensibleTemplateCatalog catalog = new ExtensibleTemplateCatalog(
                List.of(brush, stairs, orbitalCore, unknownMachine),
                List.of(brushRoute, stairsRoute, orbitalRoute, unknownMachineRoute));

        Decision brushDecision = catalog.choose(new Request("aicraft:item/brush", RegistryKind.ITEM,
                Set.of("minecraft:utility/archaeology_brushing"), Set.of(),
                Set.of("brush_bristle", "handle"), false));
        if (brushDecision.selected().isEmpty()
                || !"minecraft:brush".equals(brushDecision.selected().get().registryId())) return false;

        Decision stairsDecision = catalog.choose(new Request("aicraft:block/stairs", RegistryKind.BLOCK,
                Set.of("minecraft:block/placement", "minecraft:block/stair_shape"),
                Set.of("minecraft:hardness"), Set.of("block_material"), true));
        if (stairsDecision.selected().isEmpty()
                || !"aicraft:block/stairs".equals(stairsDecision.selectedAdapter().orElseThrow().id())) return false;

        Decision customDecision = catalog.choose(new Request("examplemod:item/orb", RegistryKind.ITEM,
                Set.of("examplemod:orbiting", "examplemod:stored_energy"), Set.of(),
                Set.of("core_material"), false));
        if (customDecision.selected().isEmpty()
                || !"examplemod:orbiting_core".equals(customDecision.selected().get().registryId())) return false;

        Decision unknownDecision = catalog.choose(new Request("aicraft:block/machine", RegistryKind.BLOCK,
                Set.of("othermod:energy_network"), Set.of(), Set.of(), true));
        if (unknownDecision.selected().isPresent()
                || unknownDecision.evaluations().stream().noneMatch(value -> value.status() == Status.UNKNOWN)) return false;

        Page<Template> visibleWithoutAdapter = catalog.search("unknown_machine", RegistryKind.BLOCK, 0, 10);
        if (visibleWithoutAdapter.entries().size() != 1
                || visibleWithoutAdapter.entries().get(0) != unknownMachine) return false;

        Page<Template> firstPage = catalog.search("", null, 0, 2);
        Page<Template> lastPage = catalog.search("", null, firstPage.nextOffset(), 2);
        if (!firstPage.hasMore() || lastPage.hasMore()
                || firstPage.total() != 4 || lastPage.entries().size() != 2) return false;

        // Minecraft keeps ITEM and BLOCK in separate registries. A block's
        // BlockItem can share the exact namespaced ID with its source Block;
        // both entries must remain searchable without weakening same-kind
        // duplicate rejection.
        Template sharedItem = template("aicraft:shared_registry_entry", RegistryKind.ITEM,
                Set.of("net.minecraft.world.item.BlockItem"), Set.of(), Set.of(), Set.of(), Set.of(),
                Set.of("placeable_ingredient"), false);
        Template sharedBlock = template("aicraft:shared_registry_entry", RegistryKind.BLOCK,
                Set.of("net.minecraft.world.level.block.Block"), Set.of(), Set.of(), Set.of(), Set.of(),
                Set.of("block_material"), true);
        ExtensibleTemplateCatalog crossRegistryCatalog = new ExtensibleTemplateCatalog(
                List.of(sharedBlock, sharedItem), List.of());
        if (crossRegistryCatalog.itemCount() != 1 || crossRegistryCatalog.blockCount() != 1
                || crossRegistryCatalog.allTemplates().get(0).kind() != RegistryKind.ITEM
                || crossRegistryCatalog.allTemplates().get(1).kind() != RegistryKind.BLOCK
                || crossRegistryCatalog.search("", RegistryKind.ITEM, 0, 10).total() != 1
                || crossRegistryCatalog.search("", RegistryKind.BLOCK, 0, 10).total() != 1) return false;
        try {
            new ExtensibleTemplateCatalog(List.of(sharedItem, sharedItem), List.of());
            return false;
        } catch (IllegalArgumentException expectedDuplicate) {
            // Duplicate IDs within one registry kind remain invalid.
        }

        Adapter sourceCopyRoute = adapter("bad:source_copy", RegistryKind.ITEM, Set.of("minecraft:brush"),
                Set.of(), Set.of("aicraft:item/brush"), Set.of("minecraft:utility/archaeology_brushing"),
                Set.of(), Set.of(), Set.of(), Set.of(), false, false);
        ExtensibleTemplateCatalog badCopyCatalog = new ExtensibleTemplateCatalog(List.of(brush), List.of(sourceCopyRoute));
        Decision sourceCopy = badCopyCatalog.choose(new Request("aicraft:item/brush", RegistryKind.ITEM,
                Set.of("minecraft:utility/archaeology_brushing"), Set.of(), Set.of(), false));
        if (sourceCopy.selected().isPresent()
                || sourceCopy.evaluations().get(0).status() != Status.REJECTED) return false;

        // A capability from one template cannot be fused with a second
        // template's feature to manufacture a false verified composite.
        Template brushOnly = template("minecraft:brush", RegistryKind.ITEM,
                Set.of("net.minecraft.world.item.BrushItem"), Set.of(),
                Set.of("minecraft:utility/archaeology_brushing"), Set.of(), Set.of(), Set.of(), false);
        Template energyOnly = template("examplemod:energy_cell", RegistryKind.ITEM,
                Set.of("examplemod.EnergyCellItem"), Set.of(),
                Set.of("examplemod:stored_energy"), Set.of(), Set.of(), Set.of(), false);
        Adapter brushOnlyRoute = adapter("aicraft:brush_only", RegistryKind.ITEM,
                Set.of("minecraft:brush"), Set.of(), Set.of("aicraft:item/composite"),
                Set.of("minecraft:utility/archaeology_brushing"), Set.of(), Set.of(), Set.of(), Set.of(), true, false);
        Adapter energyOnlyRoute = adapter("aicraft:energy_only", RegistryKind.ITEM,
                Set.of("examplemod:energy_cell"), Set.of(), Set.of("aicraft:item/composite"),
                Set.of("examplemod:stored_energy"), Set.of(), Set.of(), Set.of(), Set.of(), true, false);
        ExtensibleTemplateCatalog noFusionCatalog = new ExtensibleTemplateCatalog(
                List.of(brushOnly, energyOnly), List.of(brushOnlyRoute, energyOnlyRoute));
        Decision noFusion = noFusionCatalog.choose(new Request("aicraft:item/composite", RegistryKind.ITEM,
                Set.of("minecraft:utility/archaeology_brushing", "examplemod:stored_energy"),
                Set.of(), Set.of(), false));
        if (noFusion.selected().isPresent()) return false;

        return true;
    }

    private static Template template(String id, RegistryKind kind, Set<String> classes, Set<String> tags,
                                     Set<String> verified, Set<String> unknown, Set<String> missing,
                                     Set<String> roles, boolean placeable) {
        return new Template(id, kind, classes, tags, verified, unknown, missing, roles, placeable);
    }

    private static Adapter adapter(String id, RegistryKind sourceKind, Set<String> templateIds,
                                   Set<String> classNames, Set<String> outputKinds, Set<String> verified,
                                   Set<String> unknown, Set<String> missing, Set<String> transfers,
                                   Set<String> unknownTransfers, boolean fresh, boolean placeable) {
        return new Adapter(id, sourceKind, templateIds, classNames, outputKinds, verified, unknown,
                missing, transfers, unknownTransfers, fresh, placeable);
    }
}
