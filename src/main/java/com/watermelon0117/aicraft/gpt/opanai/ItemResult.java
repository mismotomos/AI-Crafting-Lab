package com.watermelon0117.aicraft.gpt.opanai;

public class ItemResult {
    public String visual_description;
    public boolean is_shapeless_crafting;

    /**
     * A registered item implementation chosen by the AI.
     * Supported values are deliberately allow-listed by GeneratedItemClassRegistry.
     */
    public String item_class;

    public boolean is_tool;
    public String tier;
    public boolean is_suitable_for_breaking_stone;
    public boolean is_suitable_for_breaking_woods;
    public boolean is_suitable_for_breaking_dirt;
    public boolean is_suitable_to_plow;
    public boolean is_melee_weapon;
    public String damage;
    public String attack_speed;
    public boolean is_edible;
    public int nutrition_value;
    public String food_is_solid_or_liquid;
}
