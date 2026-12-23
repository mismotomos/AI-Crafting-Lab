package com.watermelon0117.aicraft.gpt.opanai;

import com.google.gson.*;
import com.google.gson.annotations.SerializedName;
import com.watermelon0117.aicraft.common.AICraftingTableCommonConfigs;
import com.watermelon0117.aicraft.gpt.BundledNeuralAI;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class OpenAIChatClient {
    public static String apiKey;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final Gson gson = new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
    public final String model;
    public final double temperature;
    public final int maxTokens;
    public final String systemMessage;
    public final String response_format;
    public OpenAIChatClient(String model, double temperature, int maxTokens, String systemMessage, String response_format) {
        this.model = model;
        this.temperature = temperature;
        this.maxTokens = maxTokens;
        this.systemMessage = systemMessage;
        this.response_format = response_format;
    }

    public CompletableFuture<String> chat(String message, String type, String user) {
        if (!AICraftingTableCommonConfigs.isOpenAIConfigured()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Select BUILTIN or configure a valid remote AI provider."));
        }
        boolean bundledNeural = AICraftingTableCommonConfigs.usesBuiltInAI();
        ArrayList<Message> list = new ArrayList<>();
        list.add(new Message("system", systemMessage));
        list.add(new Message("user", bundledNeural ? message + "\\n/no_think" : message));
        CompletableFuture<Void> ready = bundledNeural
                ? BundledNeuralAI.ensureReady()
                : CompletableFuture.completedFuture(null);
        return ready.thenCompose(ignored -> chat(list));
    }
    private CompletableFuture<String> chat(List<Message> messages) {
        ChatRequest requestBody = new ChatRequest(
                AICraftingTableCommonConfigs.usesBuiltInAI() ? BundledNeuralAI.MODEL_ID : model,
                temperature, maxTokens, messages, response_format);
        String json = gson.toJson(requestBody);
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(AICraftingTableCommonConfigs.chatEndpoint())
                .header("Content-Type", "application/json")
                .timeout(AICraftingTableCommonConfigs.usesBuiltInAI()
                        ? Duration.ofMinutes(3) : Duration.ofSeconds(30));
        if (apiKey != null && !apiKey.isBlank()) request.header("Authorization", "Bearer " + apiKey);
        HttpRequest req = request.POST(HttpRequest.BodyPublishers.ofString(json)).build();
        return http.sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenCompose(resp -> {
                    if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                        return CompletableFuture.failedFuture(
                                OpenAIHttpException.fromResponse(resp.statusCode(), resp.body()));
                    }
                    try {
                        ChatResponse response = gson.fromJson(resp.body(), ChatResponse.class);
                        if (response == null || response.choices == null || response.choices.isEmpty()
                                || response.choices.get(0) == null
                                || response.choices.get(0).message == null
                                || response.choices.get(0).message.content == null
                                || response.choices.get(0).message.content.isBlank()) {
                            return CompletableFuture.failedFuture(
                                    new IllegalStateException("OpenAI returned an empty chat response"));
                        }
                        return CompletableFuture.completedFuture(response.choices.get(0).message.content);
                    } catch (RuntimeException exception) {
                        return CompletableFuture.failedFuture(
                                new IllegalStateException("OpenAI returned an invalid chat response", exception));
                    }
                });
    }

    /* ----------  Request / Response POJOs ---------- */

    public static final class Message {
        public final String role;     // "system" | "user" | "assistant"
        public final String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    private static final class ChatRequest {
        final String model;
        final double temperature;
        @SerializedName("max_tokens") final int maxTokens;
        final List<Message> messages;
        final ResponseFormat response_format;

        ChatRequest(String model, double temperature, int maxTokens, List<Message> messages, String response_format) {
            this.model = model;
            this.temperature = temperature;
            this.maxTokens = maxTokens;
            this.messages = messages;
            this.response_format=new ResponseFormat(response_format);
        }
    }
    private static final class ResponseFormat{
        String type;
        ResponseFormat(String type){
            this.type=type;
        }
    }
    private static final class ChatResponse {
        List<Choice> choices;

        static final class Choice {
            ChatMessage message;
        }
        static final class ChatMessage {
            String role;
            String content;
        }
    }
}
