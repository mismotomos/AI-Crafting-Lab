package com.watermelon0117.aicraft.gpt.opanai;

import java.util.List;

public class ItemResult {
    public String visual_description;
    public boolean is_shapeless_crafting;

    /**
     * Native square item-icon size selected by the Visual Architect.
     * Older provider responses omit this field and safely default to 16.
     * Only 16, 24 and 32 are currently supported by the dynamic renderer.
     */
    public Integer texture_resolution;
    /** Required rationale when selecting 24x24 or 32x32 instead of the default. */
    public String texture_resolution_reason;

    public int resolvedTextureResolution() {
        int requested = texture_resolution == null ? 16 : texture_resolution;
        if (requested == 16) return 16;
        if ((requested == 24 || requested == 32)
                && texture_resolution_reason != null
                && !texture_resolution_reason.isBlank()) {
            return requested;
        }
        return 16;
    }

    public String resolvedTextureResolutionReason() {
        int resolved = resolvedTextureResolution();
        if (resolved == 16) {
            if (texture_resolution == null) {
                return "Legacy response omitted a Visual Architect size; kept the original 16x16 default.";
            }
            if (texture_resolution != 16) {
                return "Requested size was unsupported or lacked a rationale; safely defaulted to 16x16.";
            }
            return texture_resolution_reason == null || texture_resolution_reason.isBlank()
                    ? "Default Minecraft inventory-scale 16x16 icon."
                    : texture_resolution_reason.trim();
        }
        return texture_resolution_reason.trim();
    }

    /** "item", "block", or "legacy". */
    public String implementation_type;

    /** Server-validated requested output family, persisted in AICraft provenance. */
    public String output_kind;

    /** Exact namespaced ID from the live ITEM or BLOCK registry (or legacy factory ID). */
    public String implementation_id;

    /**
     * Optional exact ID of a trusted compiled template-output adapter which
     * creates a fresh AICraft output for the selected registered Item template.
     */
    public String output_adapter_id;

    /** Discovery-only response: ask the server for one additional page of live templates. */
    public String catalogue_search_kind;
    /** Search terms over registered IDs, class hierarchy, tags, components and static evidence. */
    public String catalogue_search_query;
    /** Zero-based offset for the requested catalogue page. */
    public int catalogue_search_offset;

    /** Kept for compatibility with older generators and proxy responses. */
    public String item_class;

    public boolean requires_mechanic;
    public String mechanic_description;

    /** none, preserve, open_book, or seal_book; accepted only for the tagged special book modifier. */
    public String special_book_operation;

    public boolean is_tool;
    public String tier;
    public boolean is_suitable_for_breaking_stone;
    public boolean is_suitable_for_breaking_woods;
    public boolean is_suitable_for_breaking_dirt;
    public boolean is_suitable_to_plow;
    public boolean is_edible;
    public int nutrition_value;
    public String food_is_solid_or_liquid;

    /**
     * A non-executable explanation of how each real recipe ingredient is
     * understood by the planner. The server validates slot identity and
     * supported contribution facts before persisting this as provenance.
     * This plan cannot create behavior or authorize a state transfer.
     */
    public List<IngredientPlanEntry> ingredient_plan;

    public static final class IngredientPlanEntry {
        public Integer slot;
        public String source_item_id;
        public String role;
        public String contribution;
        public String rationale;
    }
}
