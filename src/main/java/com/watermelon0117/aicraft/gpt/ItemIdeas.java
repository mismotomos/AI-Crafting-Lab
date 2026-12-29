package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.BaseGPTIdeaGeneratorwParser;
import net.minecraft.network.FriendlyByteBuf;

public class ItemIdeas {
    public String[] id = new String[3];
    public String[] names = new String[3];
    public boolean[] mechanicRequired = new boolean[3];
    public boolean[] mechanicVerified = new boolean[3];
    public String[] mechanicDescriptions = new String[3];
    /** Exact registered Item or Block ID selected as the evidence-backed template for this idea. */
    public String[] candidateImplementationIds = new String[3];
    /** Explicit output family chosen for each idea: item, block, food, brush, armor, tool or elytra. */
    public String[] outputKinds = new String[3];
    private boolean typedResponse;

    public ItemIdeas() {
        for (int i = 0; i < 3; i++) {
            id[i] = "";
            names[i] = "";
            mechanicRequired[i] = false;
            mechanicVerified[i] = true;
            mechanicDescriptions[i] = "No explicit mechanic requested.";
            candidateImplementationIds[i] = "";
            outputKinds[i] = "item";
        }
    }

    public ItemIdeas(BaseGPTIdeaGeneratorwParser.ItemResult itemResult) {
        this();
        for (int i = 0; i < 3; i++) {
            id[i] = itemResult.items.get(i);
            names[i] = itemResult.translated.get(i);
            outputKinds[i] = normalizeOutputKind(itemResult.outputKinds.get(i));
        }
        typedResponse = true;
    }

    public ItemIdeas(FriendlyByteBuf buf) {
        this();
        for (int i = 0; i < 3; i++) id[i] = buf.readUtf(256);
        for (int i = 0; i < 3; i++) names[i] = buf.readUtf(512);
        for (int i = 0; i < 3; i++) mechanicRequired[i] = buf.readBoolean();
        for (int i = 0; i < 3; i++) mechanicVerified[i] = buf.readBoolean();
        for (int i = 0; i < 3; i++) mechanicDescriptions[i] = buf.readUtf(1024);
        for (int i = 0; i < 3; i++) candidateImplementationIds[i] = buf.readUtf(256);
        for (int i = 0; i < 3; i++) outputKinds[i] = normalizeOutputKind(buf.readUtf(32));
        typedResponse = true;
    }

    public void analyzeMechanics() {
        analyzeMechanics(null);
    }

    /**
     * Includes actual crafting ingredients so charge-dependent ideas are
     * checked against live recipe stack state, never a default ItemStack.
     */
    public void analyzeMechanics(ItemStackArray recipe) {
        for (int i = 0; i < 3; i++) {
            String concept = (id[i] == null ? "" : id[i]) + " " + (names[i] == null ? "" : names[i]);
            // A confirmed book modifier changes the exact target, not a random
            // catalogue candidate. Validate the target's real implementation.
            net.minecraft.world.item.ItemStack bookTarget = recipe == null
                    ? net.minecraft.world.item.ItemStack.EMPTY : recipe.getBookModifierTarget();
            // A BLOCK idea must resolve against the BLOCK registry. The item
            // mechanic scanner is intentionally ITEM-only; using it here left
            // block candidates empty or pointed at unrelated Item templates.
            String outputKind = normalizeOutputKind(outputKinds[i]);
            boolean blockOutput = "block".equals(outputKind)
                    || (!typedResponse && BlockOutputIntent.requestsBlockOutput(concept, ""));
            String mechanicConcept = concept;
            if (bookTarget.isEmpty() && !blockOutput) {
                // An explicit output family must influence template discovery, not
                // merely decorate the idea after the item-only proxy has answered.
                mechanicConcept = switch (outputKind) {
                    case "food" -> "food edible consumable " + concept;
                    case "brush" -> "archaeology brush " + concept;
                    case "armor" -> "armor equipment " + concept;
                    case "tool" -> {
                        var shape = recipe == null ? null
                                : com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher.match(recipe);
                        String toolName = shape != null && java.util.Set.of(
                                "Pickaxe", "Axe", "Shovel", "Hoe").contains(shape.shapeName())
                                ? shape.shapeName() : "Pickaxe";
                        yield toolName + " mining tool " + concept;
                    }
                    case "elytra" -> "elytra flight " + concept;
                    default -> concept;
                };
            }
            ItemMechanicValidator.IdeaInspection inspection = !bookTarget.isEmpty()
                    ? ItemMechanicValidator.inspectIdeaOnStack(mechanicConcept, bookTarget)
                    : blockOutput
                        ? BlockOutputIntent.inspectIdea(concept, recipe, true)
                        : ItemMechanicValidator.inspectIdea(mechanicConcept, recipe);
            mechanicRequired[i] = inspection.mechanicRequired();
            mechanicVerified[i] = inspection.mechanicVerified();
            mechanicDescriptions[i] = inspection.description();
            candidateImplementationIds[i] = inspection.supportingImplementationId();
            outputKinds[i] = outputKind;
        }
    }

    /**
     * Automatic mode must not promise a specialized crafting family unless the
     * live 3x3 grid proves that recipe shape. Unsupported AI labels are safely
     * reduced to an ordinary generated item; valid shapes remain unchanged.
     */
    public void enforceRecipeSupportedOutputFamilies(ItemStackArray recipe) {
        var shape = recipe == null ? null
                : com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher.match(recipe);
        boolean miningTool = shape != null && java.util.Set.of(
                "Pickaxe", "Axe", "Shovel", "Hoe").contains(shape.shapeName());
        boolean armor = shape != null && java.util.Set.of(
                "Helmet", "Chestplate", "Leggings", "Boots").contains(shape.shapeName());
        boolean brush = shape != null && "Brush".equals(shape.shapeName());

        for (int i = 0; i < 3; i++) {
            String kind = normalizeOutputKind(outputKinds[i]);
            if (("tool".equals(kind) && !miningTool)
                    || ("armor".equals(kind) && !armor)
                    || ("brush".equals(kind) && !brush)) {
                outputKinds[i] = "item";
                mechanicRequired[i] = false;
                mechanicVerified[i] = true;
                mechanicDescriptions[i] = "Automatic recipe check: no matching 3x3 "
                        + kind + " pattern was found; kept this as a normal AICraft item.";
                candidateImplementationIds[i] = "";
            }
        }
    }

    /**
     * Applies the output family explicitly selected in the workbench before
     * the idea list is returned to the client. This keeps the server's pending
     * selection and the later generation request on the same typed contract.
     */
    public void applyOutputKindOverride(String requestedKind) {
        String normalized = normalizeOutputKind(requestedKind);
        for (int i = 0; i < 3; i++) {
            outputKinds[i] = normalized;
        }
        typedResponse = true;
    }

    /** True when all three ideas preserve one explicit output family. */
    public boolean hasOutputKind(String requestedKind) {
        String normalized = normalizeOutputKind(requestedKind);
        for (String outputKind : outputKinds) {
            if (!normalized.equals(normalizeOutputKind(outputKind))) return false;
        }
        return true;
    }

    /** Legacy proxy responses omit output kinds; infer only the old obvious cases. */
    public void inferLegacyOutputKinds() {
        if (outputKinds == null || outputKinds.length != 3) {
            outputKinds = new String[]{"item", "item", "item"};
        }
        for (int i = 0; i < 3; i++) {
            String concept = (id[i] == null ? "" : id[i]) + " " + (names[i] == null ? "" : names[i]);
            outputKinds[i] = inferOutputKindFromName(concept);
        }
        typedResponse = false;
    }

    public static String normalizeOutputKind(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("AI output kind must be explicitly specified.");
        }
        return switch (value.trim().toLowerCase(java.util.Locale.ROOT)) {
            case "item", "generic_item", "custom_item" -> "item";
            case "block", "placeable_block" -> "block";
            case "food", "drink", "food_drink" -> "food";
            case "brush", "archaeology_brush" -> "brush";
            case "armor", "armour", "equipment" -> "armor";
            case "tool", "mining_tool" -> "tool";
            case "elytra", "wings", "glider", "flight_item" -> "elytra";
            default -> throw new IllegalArgumentException("Unsupported AI output kind: " + value);
        };
    }

    private static String inferOutputKindFromName(String concept) {
        String value = concept == null ? "" : concept.toLowerCase(java.util.Locale.ROOT).replace('ё', 'е');
        if (BlockOutputIntent.requestsBlockOutput(value, "")
                || BlockOutputIntent.hasNativeShapeConcept(value)
                || com.watermelon0117.aicraft.common.ShapedBlockRecipe.isShapedBlockOutputName(value)) {
            return "block";
        }
        if (value.matches("(?s).*(food|drink|meal|bread|soup|еда|напит|пищ|хлеб|суп).*")) return "food";
        if (value.matches("(?s).*(brush|кист|щетк).*")) return "brush";
        if (value.matches("(?s).*(elytra|glider|wings?|крыл|элитр).*")) return "elytra";
        if (value.matches("(?s).*(helmet|chestplate|leggings|boots|armor|armour|шлем|нагрудник|понож|ботинк|брон).*")) return "armor";
        if (value.matches("(?s).*(pickaxe|axe|shovel|hoe|кирк|топор|лопат|моты).*")) return "tool";
        return "item";
    }

    public void write(FriendlyByteBuf buf) {
        for (int i = 0; i < 3; i++) buf.writeUtf(id[i] == null ? "" : id[i], 256);
        for (int i = 0; i < 3; i++) buf.writeUtf(names[i] == null ? "" : names[i], 512);
        for (int i = 0; i < 3; i++) buf.writeBoolean(mechanicRequired[i]);
        for (int i = 0; i < 3; i++) buf.writeBoolean(mechanicVerified[i]);
        for (int i = 0; i < 3; i++) buf.writeUtf(
                mechanicDescriptions[i] == null ? "" : mechanicDescriptions[i], 1024);
        for (int i = 0; i < 3; i++) buf.writeUtf(
                candidateImplementationIds[i] == null ? "" : candidateImplementationIds[i], 256);
        for (int i = 0; i < 3; i++) buf.writeUtf(
                normalizeOutputKind(outputKinds[i]), 32);
    }
}
