package com.mismotomos.aicraft.verification;

import com.mismotomos.aicraft.composition.CraftIntentAnalyzer;
import com.mismotomos.aicraft.composition.ExtensibleTemplateCatalog;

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

        System.out.println("[AICraft clean-room verification] Stage 1 extension suite: ALL PASS");
    }
}
