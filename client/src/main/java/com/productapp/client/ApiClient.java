package com.productapp.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Thin async wrapper around the REST API. */
public class ApiClient {

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private String baseUrl = System.getProperty("api.url", "http://localhost:8080");
    private String token;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String url) {
        baseUrl = url.trim().replaceAll("/+$", "");
    }

    public void logout() {
        token = null;
    }

    public CompletableFuture<Void> register(String username, String password) {
        return send("POST", "/api/auth/register", Map.of("username", username, "password", password))
                .thenApply(body -> null);
    }

    public CompletableFuture<Void> login(String username, String password) {
        return send("POST", "/api/auth/login", Map.of("username", username, "password", password))
                .thenAccept(body -> token = read(body, JsonNode.class).get("token").asText());
    }

    public CompletableFuture<ProductPage> search(String name, String minPrice, String maxPrice, int page) {
        StringBuilder path = new StringBuilder("/api/products?page=" + page);
        addParam(path, "name", name);
        addParam(path, "minPrice", minPrice);
        addParam(path, "maxPrice", maxPrice);
        return send("GET", path.toString(), null).thenApply(body -> read(body, ProductPage.class));
    }

    public CompletableFuture<Void> save(Integer id, String name, String description, BigDecimal price) {
        Map<String, Object> product = Map.of("name", name, "description", description, "price", price);
        String method = id == null ? "POST" : "PUT";
        String path = id == null ? "/api/products" : "/api/products/" + id;
        return send(method, path, product).thenApply(body -> null);
    }

    public CompletableFuture<Void> delete(int id) {
        return send("DELETE", "/api/products/" + id, null).thenApply(body -> null);
    }

    private static void addParam(StringBuilder path, String key, String value) {
        if (value != null && !value.isBlank()) {
            path.append('&').append(key).append('=')
                    .append(URLEncoder.encode(value.trim(), StandardCharsets.UTF_8));
        }
    }

    private CompletableFuture<String> send(String method, String path, Object body) {
        HttpRequest request;
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    // generous timeout: a sleeping free tier server takes a while to wake up
                    .timeout(Duration.ofSeconds(120))
                    .header("Content-Type", "application/json")
                    .method(method, body == null
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            request = builder.build();
        } catch (JsonProcessingException | IllegalArgumentException e) {
            return CompletableFuture.failedFuture(new ApiException(0, "Check the server URL and input"));
        }

        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
            if (response.statusCode() >= 400) {
                throw new ApiException(response.statusCode(), errorMessage(response));
            }
            return response.body();
        });
    }

    private String errorMessage(HttpResponse<String> response) {
        try {
            JsonNode json = mapper.readTree(response.body());
            if (json.has("errors")) {
                StringBuilder message = new StringBuilder();
                json.get("errors").fields().forEachRemaining(e ->
                        message.append(e.getKey()).append(' ').append(e.getValue().asText()).append('\n'));
                return message.toString().trim();
            }
            if (json.has("detail")) {
                return json.get("detail").asText();
            }
        } catch (JsonProcessingException e) {
            // not JSON, fall through to the generic message
        }
        return response.statusCode() == 401
                ? "Session expired, please log in again"
                : "Request failed (HTTP " + response.statusCode() + ")";
    }

    private <T> T read(String body, Class<T> type) {
        try {
            return mapper.readValue(body, type);
        } catch (JsonProcessingException e) {
            throw new ApiException(0, "Unexpected response from server");
        }
    }
}
