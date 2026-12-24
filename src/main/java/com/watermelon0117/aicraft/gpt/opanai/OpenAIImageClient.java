package com.watermelon0117.aicraft.gpt.opanai;

import com.google.gson.*;
import com.google.gson.annotations.SerializedName;
import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CompletableFuture;


public final class OpenAIImageClient {
    public static String apiKey;
    private final HttpClient http;
    private final Gson gson;

    public OpenAIImageClient() {
        this.http   = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.gson   = new GsonBuilder()
                .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
                .create();
    }

    /* ───────────────────────────────── PUBLIC API ───────────────────────────────── */


    public CompletableFuture<String> generateAsync(String prompt, String size, String background, String moderation, String quality) {
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Select BUILTIN or configure a valid remote AI provider."));
        }
        Request body = new Request(prompt, AICraftingTableCommonConfigs.imageModel(), 1, size, background, moderation, quality, "png");
        String json  = gson.toJson(body);

        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(AICraftingTableCommonConfigs.imageEndpoint())
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(100));
        if (apiKey != null && !apiKey.isBlank()) request.header("Authorization", "Bearer " + apiKey);
        HttpRequest req = request.POST(HttpRequest.BodyPublishers.ofString(json)).build();

        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenCompose(resp -> {
                    if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                        return CompletableFuture.failedFuture(
                                OpenAIHttpException.fromResponse(resp.statusCode(), resp.body()));
                    }

                    try {
                        Response parsed = gson.fromJson(resp.body(), Response.class);
                        if (parsed == null || parsed.data == null || parsed.data.isEmpty()
                                || parsed.data.get(0) == null
                                || parsed.data.get(0).b64_json == null
                                || parsed.data.get(0).b64_json.isBlank()) {
                            return CompletableFuture.failedFuture(
                                    new IllegalStateException("OpenAI returned an empty image response"));
                        }
                        return CompletableFuture.completedFuture(parsed.data.get(0).b64_json);
                    } catch (RuntimeException exception) {
                        return CompletableFuture.failedFuture(
                                new IllegalStateException("OpenAI returned an invalid image response", exception));
                    }
                });
    }

    /* ────────────────────────────── INTERNAL DTOs ─────────────────────────────── */

    private record Request(String prompt,
                           String model,
                           int n,
                           String size,
                           String background,
                           String moderation,
                           String quality,
                           String output_format) {}

    private static final class Response { List<Data> data; }
    private static final class Data     { String b64_json; }
}
