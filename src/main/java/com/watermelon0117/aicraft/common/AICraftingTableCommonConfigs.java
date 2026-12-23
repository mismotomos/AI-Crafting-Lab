package com.watermelon0117.aicraft.common;

import com.watermelon0117.aicraft.gpt.BundledNeuralAI;
import com.watermelon0117.aicraft.gpt.opanai.OpenAIChatClient;
import com.watermelon0117.aicraft.gpt.opanai.OpenAIImageClient;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

public class AICraftingTableCommonConfigs {
    public static boolean useOpenAI;
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    /** Kept under its old key so existing player configs continue to work. */
    public static final String OPENAI_API_KEY_NAME = "OpenAI API Key";
    public static final String OPENAI_API_KEY_COMMENT =
            "API key for OPENAI or CUSTOM_OPENAI_COMPATIBLE. It is not needed by BUILTIN.";
    public static final ModConfigSpec.ConfigValue<String> OPENAI_API_KEY;
    public static final ModConfigSpec.ConfigValue<String> AI_PROVIDER;
    public static final ModConfigSpec.ConfigValue<String> AI_BASE_URL;
    public static final ModConfigSpec.ConfigValue<String> AI_MODEL;
    public static final ModConfigSpec.ConfigValue<String> AI_IMAGE_MODEL;
    public static final ModConfigSpec.ConfigValue<String> AI_DETAIL_LEVEL;
    public static final ModConfigSpec.BooleanValue AI_ADAPTIVE_LEARNING;

    private static final Set<String> PROVIDERS =
            Set.of("BUILTIN", "OPENAI", "CUSTOM_OPENAI_COMPATIBLE");
    private static final Set<String> DETAIL_LEVELS =
            Set.of("LOW", "STANDARD", "HIGH", "MAXIMUM");

    static {
        BUILDER.push("Configs for AICraftingTable");

        AI_PROVIDER = BUILDER.comment(
                "AI engine: BUILTIN (bundled offline Qwen3-4B neural model), OPENAI, or CUSTOM_OPENAI_COMPATIBLE.")
                .define("AI Provider", "BUILTIN",
                        value -> value instanceof String text
                                && PROVIDERS.contains(text.trim().toUpperCase(Locale.ROOT)));

        AI_BASE_URL = BUILDER.comment(
                "Base URL for a custom OpenAI-compatible server, for example https://host.example/v1 "
                        + "or http://localhost:11434/v1. Remote plain HTTP is rejected.")
                .define("AI Base URL", "https://api.openai.com/v1");

        AI_MODEL = BUILDER.comment(
                "Model name for remote providers. BUILTIN uses the bundled Qwen3-4B model.")
                .define("AI Model", BundledNeuralAI.MODEL_ID);

        AI_IMAGE_MODEL = BUILDER.comment(
                "Image model for OPENAI or CUSTOM_OPENAI_COMPATIBLE. Ignored by BUILTIN.")
                .define("AI Image Model", "gpt-image-1");

        AI_DETAIL_LEVEL = BUILDER.comment(
                "Visual/planning detail: LOW, STANDARD, HIGH, MAXIMUM. BUILTIN uses the bundled Qwen3 model and local pixel-art renderer.")
                .define("AI Detail Level", "STANDARD",
                        value -> value instanceof String text
                                && DETAIL_LEVELS.contains(text.trim().toUpperCase(Locale.ROOT)));

        AI_ADAPTIVE_LEARNING = BUILDER.comment(
                "Store safe implementation preferences after successful BUILTIN crafts.")
                .define("AI Adaptive Learning", true);

        OPENAI_API_KEY = BUILDER.comment(OPENAI_API_KEY_COMMENT)
                .define(OPENAI_API_KEY_NAME, "");

        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    public static String provider() {
        String value = AI_PROVIDER.get();
        return value == null ? "BUILTIN" : value.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean usesBuiltInAI() {
        return "BUILTIN".equals(provider());
    }

    public static boolean isRemoteProvider() {
        return !usesBuiltInAI();
    }

    public static String detailLevel() {
        String value = AI_DETAIL_LEVEL.get();
        String normalized = value == null ? "STANDARD" : value.trim().toUpperCase(Locale.ROOT);
        return DETAIL_LEVELS.contains(normalized) ? normalized : "STANDARD";
    }

    public static int localSpriteSize() {
        return switch (detailLevel()) {
            case "LOW" -> 16;
            case "HIGH" -> 24;
            case "MAXIMUM" -> 32;
            default -> 16;
        };
    }

    public static String imageQuality() {
        return switch (detailLevel()) {
            case "LOW" -> "low";
            case "HIGH", "MAXIMUM" -> "high";
            default -> "medium";
        };
    }

    public static String chatModel(String fallback) {
        if (usesBuiltInAI()) return BundledNeuralAI.MODEL_ID;
        String configured = AI_MODEL.get();
        return configured == null || configured.isBlank() ? fallback : configured.trim();
    }

    public static String imageModel() {
        String configured = AI_IMAGE_MODEL.get();
        return configured == null || configured.isBlank() ? "gpt-image-1" : configured.trim();
    }

    public static String apiKey() {
        String value = OPENAI_API_KEY.get();
        return value == null ? "" : value.trim();
    }

    public static URI chatEndpoint() {
        return usesBuiltInAI() ? BundledNeuralAI.chatEndpoint() : endpoint("chat/completions");
    }

    public static URI imageEndpoint() {
        if (usesBuiltInAI()) throw new IllegalStateException("The bundled Qwen3 model generates text; item/block sprites use the local pixel-art renderer.");
        return endpoint("images/generations");
    }

    private static URI endpoint(String route) {
        String base;
        if ("OPENAI".equals(provider())) {
            base = "https://api.openai.com/v1";
        } else {
            base = AI_BASE_URL.get();
        }
        if (base == null || base.isBlank()) {
            throw new IllegalStateException("AI Base URL is empty.");
        }
        base = base.trim().replaceAll("/+$", "");
        URI parsed = URI.create(base);
        String scheme = parsed.getScheme() == null ? "" : parsed.getScheme().toLowerCase(Locale.ROOT);
        String host = parsed.getHost() == null ? "" : parsed.getHost().toLowerCase(Locale.ROOT);
        boolean loopback = host.equals("localhost") || host.equals("127.0.0.1") || host.equals("::1");
        if (!"https".equals(scheme) && !("http".equals(scheme) && loopback)) {
            throw new IllegalArgumentException(
                    "AI Base URL must use HTTPS. HTTP is allowed only for a local loopback server.");
        }
        if (parsed.getUserInfo() != null || parsed.getQuery() != null || parsed.getFragment() != null) {
            throw new IllegalArgumentException("AI Base URL must not contain credentials, query, or fragment.");
        }
        if (base.endsWith("/v1")) {
            return URI.create(base + "/" + route);
        }
        return URI.create(base + "/v1/" + route);
    }

    /**
     * Resolve the selected provider at call time. Existing OpenAI key configs
     * remain valid; BUILTIN never needs an internet connection or API key.
     */
    public static boolean isOpenAIConfigured() {
        if (usesBuiltInAI()) {
            useOpenAI = BundledNeuralAI.isPackaged();
            if (useOpenAI) {
                OpenAIChatClient.apiKey = "";
                OpenAIImageClient.apiKey = "";
                BundledNeuralAI.startOnLaunch();
            }
            return useOpenAI;
        }
        String key = apiKey();
        boolean localCustomEndpoint = false;
        if ("CUSTOM_OPENAI_COMPATIBLE".equals(provider())) {
            try {
                String host = chatEndpoint().getHost();
                localCustomEndpoint = "localhost".equalsIgnoreCase(host)
                        || "127.0.0.1".equals(host) || "::1".equals(host);
            } catch (RuntimeException invalidEndpoint) {
                useOpenAI = false;
                return false;
            }
        }
        useOpenAI = !key.isBlank() || localCustomEndpoint;
        if (useOpenAI) {
            OpenAIChatClient.apiKey = key;
            OpenAIImageClient.apiKey = key;
        }
        return useOpenAI;
    }
}
