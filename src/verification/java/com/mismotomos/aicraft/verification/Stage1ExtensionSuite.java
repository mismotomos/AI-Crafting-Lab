package com.mismotomos.aicraft.verification;

import com.mismotomos.aicraft.composition.CraftIntentAnalyzer;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog;
import com.mismotomos.aicraft.composition.FreshOutputProof;
import com.mismotomos.aicraft.composition.LiveBlockTemplateBridge;
import com.mismotomos.aicraft.composition.LiveItemRegistrySnapshotScanner;
import com.mismotomos.aicraft.composition.LiveRegistryTemplateBridge;
import com.mismotomos.aicraft.composition.Stage1DecisionPlanner;

/**
 * Focused tests for the independently authored, extensible Stage 1 domain.
 * Kept separate from the inherited baseline verification harness.
 */
public final class Stage1ExtensionSuite {
    private Stage1ExtensionSuite() {
    }

    public static void main(String[] args) {
        if (!ExtensibleTemplateCatalog.selfTest()) {
            throw new AssertionError(
                    "Extensible template catalogue failed: brush, custom item families, block shapes, paging or evidence boundaries.");
        }
        System.out.println("[AICraft clean-room verification] Extensible template/output capability catalogue: PASS");

        if (!CraftIntentAnalyzer.selfTest()) {
            throw new AssertionError(
                    "Craft intent analyzer failed: recipe patterns, mace roles, block shape families or ingredient state facts.");
        }
        System.out.println("[AICraft clean-room verification] Tool, armor and expanded block-shape craft intent: PASS");

        if (!Stage1DecisionPlanner.selfTest()) {
            throw new AssertionError(
                    "Stage 1 decision planner failed: intent-to-template mapping, block shape routing or fail-closed behavior.");
        }
        System.out.println("[AICraft clean-room verification] Shared intent-to-template decision planner: PASS");

        if (!FreshOutputProof.selfTest()) {
            throw new AssertionError(
                    "Fresh output proof failed: output identity, nine-slot provenance, AICraft Block/BlockItem linkage or same-output mechanic/state evidence.");
        }
        System.out.println("[AICraft clean-room verification] Fresh AICraft output proof contract: PASS");

        BlockScannerContractSuite.run();
        System.out.println("[AICraft clean-room verification] Live BLOCK registry scanner contract: PASS");

        if (!LiveBlockTemplateBridge.selfTest()) {
            throw new AssertionError(
                    "Live block template bridge failed: complete BLOCK discovery, source evidence or UNKNOWN tag preservation.");
        }
        System.out.println("[AICraft clean-room verification] Live BLOCK registry to catalogue bridge: PASS");

        if (!LiveItemRegistrySnapshotScanner.selfTest()) {
            throw new AssertionError(
                    "Live ITEM registry scanner failed: item IDs, BlockItem linkage or UNKNOWN tag boundaries.");
        }
        System.out.println("[AICraft clean-room verification] Live ITEM registry snapshot contract: PASS");

        ItemScannerContractSuite.run();

        if (!LiveRegistryTemplateBridge.selfTest()) {
            throw new AssertionError(
                    "Combined ITEM + BLOCK registry bridge failed: duplicate cross-registry IDs, retained evidence or fail-closed selection.");
        }
        System.out.println("[AICraft clean-room verification] Combined ITEM + BLOCK registry catalogue: PASS");

        if (!com.watermelon0117.aicraft.gpt.delegate.IdeaGenerator.selfTestRecipeBlockIdeaInference()) {
            throw new AssertionError(
                    "Legacy idea provider failed to expose a supported block result for shaped block and block-material recipes.");
        }
        System.out.println("[AICraft clean-room verification] Legacy provider block output-family recovery: PASS");

        System.out.println("[AICraft clean-room verification] Stage 1 extension suite: ALL PASS");
    }
}
