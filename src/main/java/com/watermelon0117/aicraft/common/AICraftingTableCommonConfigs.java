package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.gpt.opanai.OpenAIChatClient;
import net.neoforged.neoforge.common.ModConfigSpec;

public class AICraftingTableCommonConfigs {
    public static boolean useOpenAI;
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;
    public static final String OPENAI_API_KEY_NAME = "OpenAI API Key";
    public static final String OPENAI_API_KEY_COMMENT =
            "Your own OpenAI API key. Leave it empty to use the configured provider. Restart the game after changing it.";
    public static final ModConfigSpec.ConfigValue<String> OPENAI_API_KEY;

    static {
        BUILDER.push("Configs for AICraftingTable");
        OPENAI_API_KEY = BUILDER.comment(OPENAI_API_KEY_COMMENT)
                .define(OPENAI_API_KEY_NAME, "");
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
