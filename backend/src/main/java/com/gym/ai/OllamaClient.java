package com.gym.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Talks to a locally running Ollama server (https://ollama.com): free, no API key,
 * and nothing leaves your machine. If Ollama isn't running (or the model isn't
 * installed), every method degrades gracefully so the site falls back to "basic mode".
 */
@Component
public class OllamaClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);
    private static final long STATUS_TTL_MS = 10_000;

    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    @Value("${ai.ollama.enabled:true}")
    private boolean enabled;

    @Value("${ai.ollama.url:http://localhost:11434}")
    private String baseUrl;

    @Value("${ai.ollama.model:llama3.2:3b}")
    private String model;

    @Value("${ai.ollama.timeout-seconds:120}")
    private int timeoutSeconds;

    private volatile long lastCheckAt = 0;
    private volatile boolean lastAvailable = false;

    public OllamaClient(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public String getModel() {
        return model;
    }

    /** True if Ollama is reachable AND the configured model is installed. Cached for 10 seconds. */
    public boolean isAvailable() {
        if (!enabled) {
            return false;
        }
        long now = System.currentTimeMillis();
        if (now - lastCheckAt < STATUS_TTL_MS) {
            return lastAvailable;
        }

        boolean ok = false;
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/tags"))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() == 200) {
                for (JsonNode m : mapper.readTree(res.body()).path("models")) {
                    if (matches(m.path("name").asText(""))) {
                        ok = true;
                        break;
                    }
                }
                if (!ok) {
                    log.warn("Ollama is running but model '{}' is not installed. Run:  ollama pull {}", model, model);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.debug("Ollama not reachable at {}: {}", baseUrl, e.getMessage());
        }

        lastAvailable = ok;
        lastCheckAt = now;
        return ok;
    }

    private boolean matches(String installedName) {
        if (installedName.equals(model)) {
            return true;
        }
        return !model.contains(":") && installedName.startsWith(model + ":");
    }

    /**
     * Sends a chat to the model. Each message is a map with "role" (system/user/assistant)
     * and "content". Returns empty if the model is unavailable or anything goes wrong.
     */
    public Optional<String> chat(List<Map<String, String>> messages, double temperature, int maxTokens) {
        if (!isAvailable()) {
            return Optional.empty();
        }
        try {
            ObjectNode body = mapper.createObjectNode();
            body.put("model", model);
            body.put("stream", false);
            body.put("keep_alive", "10m"); // keep the model in memory between requests

            ArrayNode arr = body.putArray("messages");
            for (Map<String, String> m : messages) {
                ObjectNode node = arr.addObject();
                node.put("role", m.get("role"));
                node.put("content", m.get("content"));
            }

            ObjectNode options = body.putObject("options");
            options.put("temperature", temperature);
            options.put("num_predict", maxTokens);

            HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat"))
                    .timeout(Duration.ofSeconds(timeoutSeconds))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                log.warn("Ollama returned HTTP {}", res.statusCode());
                return Optional.empty();
            }

            String content = mapper.readTree(res.body()).path("message").path("content").asText("").trim();
            return content.isEmpty() ? Optional.empty() : Optional.of(content);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Ollama request failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
