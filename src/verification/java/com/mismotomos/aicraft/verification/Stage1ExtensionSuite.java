package com.mismotomos.aicraft.verification;

import com.mismotomos.aicraft.composition.CraftIntentAnalyzer;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog;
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
                    "Craft intent analyzer failed: mirrored axe patterns, pickaxe/shovel/hoe, armor, brush, staff/wand, block shapes or ingredient state facts.");
        }
        System.out.println("[AICraft clean-room verification] Axe/pickaxe/shovel/hoe, armor, brush, staff/wand and expanded block-shape intent: PASS");

        if (!Stage1DecisionPlanner.selfTest()) {
            throw new AssertionError(
                    "Stage 1 decision planner failed: intent-to-template mapping, block shape routing or fail-closed behavior.");
        }
        System.out.println("[AICraft clean-room verification] Shared intent-to-template decision planner: PASS");

        if (!com.mismotomos.aicraft.runtime.Stage1UtilityAttributeTransfer.selfTest()) {
            throw new AssertionError(
                    "Stage 1 utility attribute transfer failed: exact unique template slot, non-combat allowlist, empty-component handling or fail-closed modifier validation.");
        }
        System.out.println("[AICraft clean-room verification] Exact-template non-combat utility attribute transfer policy: PASS");

        System.out.println("[AICraft clean-room verification] Stage 1 extension suite: ALL PASS");
    }
}
