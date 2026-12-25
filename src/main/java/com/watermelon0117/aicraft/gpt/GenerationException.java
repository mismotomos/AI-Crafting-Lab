package com.watermelon0117.aicraft.gpt;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;

import java.net.http.HttpTimeoutException;
import java.util.Set;

/** A failure with a message intended to be shown to the player. */
public class GenerationException extends RuntimeException {
    private static final String UNEXPECTED = "error.aicraft.unexpected";
    private static final String SERVER_PROBLEM = "error.aicraft.server_problem";
    private static final Set<String> SERVER_CODE_KEYS = Set.of(
            "error.aicraft.limit_global",
            "error.aicraft.limit_user",
            "error.aicraft.limit_ip",
            "error.aicraft.bad_answer",
            "error.aicraft.openai_moderated",
            SERVER_PROBLEM
    );

    private final Component playerMessage;

    public GenerationException(Component playerMessage) {
        super(playerMessage.getString());
        this.playerMessage = playerMessage;
    }

    public GenerationException(Component playerMessage, Throwable cause) {
        super(playerMessage.getString(), cause);
        this.playerMessage = playerMessage;
    }

    public static Component describe(Throwable error) {
        return describe(error, Component.translatable(UNEXPECTED));
    }

    public static Component describe(Throwable error, Component otherwise) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof GenerationException generation) {
                return generation.playerMessage;
            }
        }
        return otherwise;
    }

    public static GenerationException serverNoAnswer(Throwable error) {
        return new GenerationException(Component.translatable(
                timedOut(error) ? "error.aicraft.timeout_server" : "error.aicraft.connect_server"), error);
    }

    public static GenerationException openAINoAnswer(Throwable error) {
        return new GenerationException(Component.translatable(
                timedOut(error) ? "error.aicraft.timeout_openai" : "error.aicraft.connect_openai"), error);
    }

    private static boolean timedOut(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }

    public static GenerationException fromServer(String body) {
        JsonObject error = serverError(body);
        String code = error == null ? null : textOf(error, "code");
        String message = error == null ? null : textOf(error, "message");
        if (code == null) {
            return new GenerationException(Component.translatable(SERVER_PROBLEM));
        }
        String key = "error.aicraft." + code;
        if (SERVER_CODE_KEYS.contains(key)) {
            return new GenerationException(Component.translatable(key));
        }
        if (message == null) {
            return new GenerationException(Component.translatable(SERVER_PROBLEM));
        }
        return new GenerationException(code.equals("openai")
                ? Component.literal("OpenAI: " + message)
                : Component.literal(message));
    }

    private static JsonObject serverError(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonElement error = JsonParser.parseString(body).getAsJsonObject().get("error");
            return error != null && error.isJsonObject() ? error.getAsJsonObject() : null;
        } catch (JsonParseException | IllegalStateException error) {
            return null;
        }
    }

    private static String textOf(JsonObject object, String field) {
        JsonElement value = object.get(field);
        return value != null && value.isJsonPrimitive() && !value.getAsString().isBlank()
                ? value.getAsString() : null;
    }

    public static GenerationException fromOpenAI(int status, String body) {
        String message = openAISaid(body);
        return new GenerationException(message == null
                ? Component.translatable("error.aicraft.openai_status", String.valueOf(status))
                : Component.literal("OpenAI: " + message));
    }

    private static String openAISaid(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        int start = body.indexOf('{');
        if (start < 0) {
            return null;
        }
        try {
            JsonElement error = JsonParser.parseString(body.substring(start))
                    .getAsJsonObject().get("error");
            JsonElement message = error != null && error.isJsonObject()
                    ? error.getAsJsonObject().get("message") : null;
            return message != null && message.isJsonPrimitive() && !message.getAsString().isBlank()
                    ? message.getAsString() : null;
        } catch (JsonParseException | IllegalStateException error) {
            return null;
        }
    }
}
