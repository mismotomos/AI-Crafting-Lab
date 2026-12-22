package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.gpt.opanai.OpenAIChatClient;
import net.neoforged.neoforge.common.ModConfigSpec;

public class AICraftingTableCommonConfigs {
    public static boolean useOpenAI;
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<String> OPENAI_API_KEY;

    static {
        BUILDER.push("Configs for AICraftingTable");
        OPENAI_API_KEY = BUILDER.comment("Add your OpenAI API key to use the local OpenAI generator and live mod registry catalogue")
                .define("OpanAI API Key", "");
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    /**
     * Resolve the configured provider at call time, after the common config
     * has loaded. The old boolean was never assigned and left the OpenAI
     * generator unreachable even when the user had supplied an API key.
     */
    public static boolean isOpenAIConfigured() {
        String apiKey = OPENAI_API_KEY.get();
        useOpenAI = apiKey != null && !apiKey.isBlank();
        if (useOpenAI) {
            OpenAIChatClient.apiKey = apiKey.trim();
        }
        return useOpenAI;
    }
}
