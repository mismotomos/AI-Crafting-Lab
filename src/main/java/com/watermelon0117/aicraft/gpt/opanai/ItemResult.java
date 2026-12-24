package com.watermelon0117.aicraft.gpt.opanai;

public class ItemResult {
    public String visual_description;
    public boolean is_shapeless_crafting;

    /** "item", "block", or "legacy". */
    public String implementation_type;

    /** Exact namespaced ID from the live ITEM or BLOCK registry (or legacy factory ID). */
    public String implementation_id;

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
}
