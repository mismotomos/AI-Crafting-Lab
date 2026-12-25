package com.watermelon0117.aicraft.gpt.opanai;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Converts provider error responses into short, safe diagnostics.
 * Raw response bodies are deliberately not propagated because they may
 * contain large HTML pages or unrelated provider metadata.
 */
public final class OpenAIHttpException extends RuntimeException {
    private static final int MAX_MESSAGE_LENGTH = 500;

    private OpenAIHttpException(int statusCode, String message) {
        super("OpenAI request failed (HTTP " + statusCode + "): " + message);
    }

    public static OpenAIHttpException fromResponse(int statusCode, String responseBody) {
        String message = extractMessage(responseBody);
        if (message.isBlank()) {
            message = "The provider returned an error response without a readable message.";
        }
        if (message.length() > MAX_MESSAGE_LENGTH) {
            message = message.substring(0, MAX_MESSAGE_LENGTH) + "…";
        }
        return new OpenAIHttpException(statusCode, message);
    }

    private static String extractMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return "";
        }

        try {
            JsonElement parsed = JsonParser.parseString(responseBody);
            if (!parsed.isJsonObject()) {
                return "";
            }

            JsonObject root = parsed.getAsJsonObject();
            JsonElement error = root.get("error");
            if (error == null || error.isJsonNull()) {
                return "";
            }
            if (error.isJsonObject()) {
                JsonElement detail = error.getAsJsonObject().get("message");
                return detail == null || detail.isJsonNull() ? "" : detail.getAsString();
            }
            return error.isJsonPrimitive() ? error.getAsString() : "";
        } catch (RuntimeException ignored) {
            return "";
        }
    }
}
