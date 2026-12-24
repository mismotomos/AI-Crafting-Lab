package com.watermelon0117.aicraft.gpt;

/** Common result of the AI crafting pipeline. */
public sealed interface GeneratedResult permits GeneratedItem, GeneratedBlock {
    /** Number of items produced by one craft. */
    int count();

    /** Whether the recipe is shapeless. */
    boolean shapeless();

    /** Shared response DTO returned by the text planner. */
    record Response(
            String type,
            String b64Image,
            String json,
            String model,
            String kind,
            String tool,
            String hardness,
            String light,
            String sound,
            Boolean flammable,
            Integer count,
            Boolean shapeless,
            String texture,
            String top,
            String front,
            String side,
            String attach,
            Armor armor
    ) {
        public Response(String type, String b64Image, String json,
                        String model, String kind, String tool, String hardness,
                        String light, String sound, Boolean flammable,
                        Integer count, Boolean shapeless,
                        String texture, String top, String front, String side, String attach) {
            this(type, b64Image, json, model, kind, tool, hardness, light, sound,
                    flammable, count, shapeless, texture, top, front, side, attach, null);
        }
    }

    /** Optional worn texture atlas and UV table for armor implementations. */
    record Armor(String slot, String atlas, String uv) {
    }
}
