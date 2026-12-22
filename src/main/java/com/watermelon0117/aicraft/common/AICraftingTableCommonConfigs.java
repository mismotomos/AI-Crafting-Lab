package com.watermelon0117.aicraft.common;

import net.neoforged.neoforge.common.ModConfigSpec;

public class AICraftingTableCommonConfigs {
    public static boolean useOpenAI;
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> OPENAI_API_KEY;
    static {
        BUILDER.push("Configs for AICraftingTable");
        OPENAI_API_KEY=BUILDER.comment("Add APIKEY to use your own OpanAI account").define("OpanAI API Key", "");
        BUILDER.pop();
        SPEC=BUILDER.build();
    }
}
