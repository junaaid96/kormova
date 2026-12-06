package dev.kormova.ai;

import dev.kormova.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Single entry point to the configured AI providers. Everything here is optional: when no chat or embedding
 * model is configured or reachable, callers fall back to deterministic, non-AI behaviour.
 */
@Component
public class AiGateway {
    private static final Logger log = LoggerFactory.getLogger(AiGateway.class);
    private static final Duration CACHE = Duration.ofSeconds(20);

    private final ObjectProvider<ChatClient.Builder> chatClientBuilder;
    private final ObjectProvider<EmbeddingModel> embeddingModel;
    private final String chatProvider;
    private final String embeddingProvider;
    private final String ollamaBaseUrl;
    private final String ollamaChatModel;
    private final String ollamaEmbeddingModel;
    private final String openAiKey;
    private final String openAiChatModel;
    private final String openAiEmbeddingModel;
    private final HttpClient http;
    private volatile ChatClient chatClient;

    private volatile Instant ollamaCheckedAt = Instant.EPOCH;
    private volatile String ollamaTags = null;

    public AiGateway(ObjectProvider<ChatClient.Builder> chatClientBuilder,
                     ObjectProvider<EmbeddingModel> embeddingModel,
                     AppProperties props,
                     @Value("${spring.ai.model.chat:none}") String chatProvider,
                     @Value("${spring.ai.model.embedding:none}") String embeddingProvider,
                     @Value("${spring.ai.ollama.base-url:http://localhost:11434}") String ollamaBaseUrl,
                     @Value("${spring.ai.ollama.chat.model:}") String ollamaChatModel,
                     @Value("${spring.ai.ollama.embedding.model:}") String ollamaEmbeddingModel,
                     @Value("${spring.ai.openai.api-key:}") String openAiKey,
                     @Value("${spring.ai.openai.chat.model:}") String openAiChatModel,
                     @Value("${spring.ai.openai.embedding.model:}") String openAiEmbeddingModel) {
        this.chatClientBuilder = chatClientBuilder;
        this.embeddingModel = embeddingModel;
        this.chatProvider = chatProvider;
        this.embeddingProvider = embeddingProvider;
        this.ollamaBaseUrl = ollamaBaseUrl.replaceAll("/$", "");
        this.ollamaChatModel = ollamaChatModel;
        this.ollamaEmbeddingModel = ollamaEmbeddingModel;
        this.openAiKey = openAiKey;
        this.openAiChatModel = openAiChatModel;
        this.openAiEmbeddingModel = openAiEmbeddingModel;
        this.http = HttpClient.newBuilder().connectTimeout(props.ai().probeTimeout()).build();
    }

    public String chatProvider() {
        return chatProvider;
    }

    public String embeddingProvider() {
        return embeddingProvider;
    }

    public String chatModelName() {
        return switch (chatProvider) {
            case "ollama" -> ollamaChatModel;
            case "openai" -> openAiChatModel;
            default -> "none";
        };
    }

    public String embeddingModelName() {
        return switch (embeddingProvider) {
            case "ollama" -> ollamaEmbeddingModel;
            case "openai" -> openAiEmbeddingModel;
            default -> "none";
        };
    }

    public boolean chatAvailable() {
        return switch (chatProvider) {
            case "ollama" -> chatClientBuilder.getIfAvailable() != null && ollamaHasModel(ollamaChatModel);
            case "openai" -> chatClientBuilder.getIfAvailable() != null && hasKey();
            default -> false;
        };
    }

    public boolean embeddingAvailable() {
        return switch (embeddingProvider) {
            case "ollama" -> embeddingModel.getIfAvailable() != null && ollamaHasModel(ollamaEmbeddingModel);
            case "openai" -> embeddingModel.getIfAvailable() != null && hasKey();
            default -> false;
        };
    }

    public Optional<ChatClient> chat() {
        if (!chatAvailable()) return Optional.empty();
        var client = chatClient;
        if (client == null) {
            synchronized (this) {
                if (chatClient == null) chatClient = chatClientBuilder.getObject().build();
                client = chatClient;
            }
        }
        return Optional.of(client);
    }

    /** Asks the chat model for a structured answer; empty when no model is available or the call/parsing fails. */
    public <T> Optional<T> entity(String system, String user, Class<T> type) {
        return chat().flatMap(client -> {
            try {
                return Optional.ofNullable(client.prompt().system(system).user(user).call().entity(type));
            } catch (Exception e) {
                log.warn("AI structured call failed, using fallback: {}", e.getMessage());
                return Optional.empty();
            }
        });
    }

    /** Asks the chat model for free text; empty when no model is available or the call fails. */
    public Optional<String> text(String system, String user) {
        return chat().flatMap(client -> {
            try {
                var content = client.prompt().system(system).user(user).call().content();
                return content == null || content.isBlank() ? Optional.empty() : Optional.of(content.trim());
            } catch (Exception e) {
                log.warn("AI call failed, using fallback: {}", e.getMessage());
                return Optional.empty();
            }
        });
    }

    /** Embeds a text; empty when no embedding model is available. */
    public Optional<float[]> embed(String text) {
        return embedding().flatMap(model -> {
            try {
                return Optional.of(model.embed(text));
            } catch (Exception e) {
                log.warn("Embedding failed: {}", e.getMessage());
                return Optional.empty();
            }
        });
    }

    public Optional<EmbeddingModel> embedding() {
        return embeddingAvailable() ? Optional.ofNullable(embeddingModel.getIfAvailable()) : Optional.empty();
    }

    public EmbeddingModel embeddingModelBean() {
        return embeddingModel.getIfAvailable();
    }

    private boolean hasKey() {
        return openAiKey != null && !openAiKey.isBlank() && !openAiKey.equals("not-configured");
    }

    private boolean ollamaHasModel(String model) {
        if (model == null || model.isBlank()) return false;
        if (Duration.between(ollamaCheckedAt, Instant.now()).compareTo(CACHE) > 0) {
            try {
                var req = HttpRequest.newBuilder(URI.create(ollamaBaseUrl + "/api/tags")).timeout(Duration.ofSeconds(2)).GET().build();
                var res = http.send(req, HttpResponse.BodyHandlers.ofString());
                ollamaTags = res.statusCode() == 200 ? res.body() : null;
            } catch (Exception e) {
                if (ollamaTags != null) log.info("Ollama is not reachable at {} — AI features use deterministic fallbacks", ollamaBaseUrl);
                ollamaTags = null;
            }
            ollamaCheckedAt = Instant.now();
        }
        var tags = ollamaTags;
        if (tags == null) return false;
        var name = model.contains(":") ? model : model + ":latest";
        return tags.contains("\"" + name + "\"") || tags.contains("\"" + model + "\"");
    }
}
