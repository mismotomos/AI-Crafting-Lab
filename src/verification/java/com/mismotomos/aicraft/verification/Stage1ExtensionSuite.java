package com.mismotomos.aicraft.verification;

import com.mismotomos.aicraft.composition.CraftIntentAnalyzer;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog;
import com.mismotomos.aicraft.composition.FreshOutputProof;
import com.mismotomos.aicraft.composition.LiveBlockTemplateBridge;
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

        System.out.println("[AICraft clean-room verification] Stage 1 extension suite: ALL PASS");
    }
}
