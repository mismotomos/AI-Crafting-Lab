package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.common.ItemStackArray;
import com.watermelon0117.aicraft.gpt.opanai.BaseGPTIdeaGeneratorwParser;
import com.watermelon0117.aicraft.gpt.opanai.RecipeShapeMatcher;
import net.minecraft.network.FriendlyByteBuf;

public class ItemIdeas {
    public String[] id = new String[3];
    public String[] names = new String[3];
    public boolean[] mechanicRequired = new boolean[3];
    public boolean[] mechanicVerified = new boolean[3];
    public String[] mechanicDescriptions = new String[3];
    /** Exact registered Item ID whose implementation proves this idea's requested mechanics. */
    public String[] candidateImplementationIds = new String[3];

    public ItemIdeas() {
        for (int i = 0; i < 3; i++) {
            id[i] = "";
            names[i] = "";
            mechanicRequired[i] = false;
            mechanicVerified[i] = true;
            mechanicDescriptions[i] = "No explicit mechanic requested.";
            candidateImplementationIds[i] = "";
        }
    }

    public ItemIdeas(BaseGPTIdeaGeneratorwParser.ItemResult itemResult) {
        this();
        for (int i = 0; i < 3; i++) {
            id[i] = itemResult.items.get(i);
            names[i] = itemResult.translated.get(i);
        }
    }

    public ItemIdeas(FriendlyByteBuf buf) {
        this();
        for (int i = 0; i < 3; i++) id[i] = buf.readUtf(256);
        for (int i = 0; i < 3; i++) names[i] = buf.readUtf(512);
        for (int i = 0; i < 3; i++) mechanicRequired[i] = buf.readBoolean();
        for (int i = 0; i < 3; i++) mechanicVerified[i] = buf.readBoolean();
        for (int i = 0; i < 3; i++) mechanicDescriptions[i] = buf.readUtf(1024);
        for (int i = 0; i < 3; i++) candidateImplementationIds[i] = buf.readUtf(256);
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
            boolean specialBookModifier = !bookTarget.isEmpty();
            boolean missingStandardShape = !specialBookModifier && recipe != null
                    && RecipeShapeMatcher.match(recipe) == null
                    && RecipeShapeMatcher.isPatternBoundToolOrArmorName(concept);
            ItemMechanicValidator.IdeaInspection inspection;
            if (missingStandardShape) {
                inspection = new ItemMechanicValidator.IdeaInspection(
                        true, false,
                        "MISSING — the 3x3 ingredient positions do not match a supported tool/armor recipe. "
                                + "The selected template cannot make this category valid for this layout.");
            } else {
                inspection = specialBookModifier
                        ? ItemMechanicValidator.inspectIdeaOnStack(concept, bookTarget)
                        : ItemMechanicValidator.inspectIdea(concept, recipe);
            }
            mechanicRequired[i] = inspection.mechanicRequired();
            mechanicVerified[i] = inspection.mechanicVerified();
            mechanicDescriptions[i] = inspection.description();
            candidateImplementationIds[i] = inspection.supportingImplementationId();
        }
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
    }
}
