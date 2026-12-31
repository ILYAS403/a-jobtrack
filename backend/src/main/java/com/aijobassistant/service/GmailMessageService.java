package com.aijobassistant.service;

import com.aijobassistant.dto.GmailMessageData;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.ArrayList;
import java.util.List;

@Service
public class GmailMessageService {

    private static final String GMAIL_API = "https://gmail.googleapis.com/gmail/v1/users/me/messages";
    private static final String SEARCH_QUERY = "after:2026/11/30 before:2027/01/01";
    private static final int MAX_RESULTS = 100;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper;

    public GmailMessageService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<GmailMessageData> recentApplicationMessages(String accessToken) {
        try {
            List<GmailMessageData> messages = new ArrayList<>();
            JsonNode listResponse = listMessagePage(accessToken);
            JsonNode messageIds = listResponse.path("messages");
            if (messageIds.isArray()) {
                for (JsonNode message : messageIds) {
                    String messageId = message.path("id").asText(null);
                    if (messageId == null) {
                        continue;
                    }
                    JsonNode messageResponse = getJson(URI.create(GMAIL_API + "/" + messageId + "?format=full"), accessToken);
                    messages.add(toMessageData(messageId, messageResponse));
                }
            }

            return messages;
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Impossible de lire la réponse de Gmail.");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "La demande à Gmail a été interrompue.");
        }
    }

    private JsonNode listMessagePage(String accessToken) throws IOException, InterruptedException {
        String encodedQuery = URLEncoder.encode(SEARCH_QUERY, StandardCharsets.UTF_8);
        return getJson(URI.create(GMAIL_API + "?maxResults=" + MAX_RESULTS + "&q=" + encodedQuery), accessToken);
    }

    private JsonNode getJson(URI uri, String accessToken) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Authorization", "Bearer " + accessToken)
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return objectMapper.readTree(response.body());
        }

        String upstreamMessage = "";
        try {
            upstreamMessage = objectMapper.readTree(response.body()).path("error").path("message").asText("");
        } catch (RuntimeException ignored) {
            // Keep the HTTP status when Google returns a non-JSON error body.
        }
        String detail = "Gmail API HTTP " + response.statusCode();
        if (!upstreamMessage.isBlank()) {
            detail += " : " + upstreamMessage;
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, detail);
    }

    private GmailMessageData toMessageData(String messageId, JsonNode message) {
        String from = "";
        String subject = "";
        JsonNode payload = message.path("payload");
        JsonNode headers = payload.path("headers");
        if (headers.isArray()) {
            for (JsonNode header : headers) {
                String name = header.path("name").asText("");
                String value = header.path("value").asText("");
                switch (name.toLowerCase()) {
                    case "from" -> from = value;
                    case "subject" -> subject = value;
                    default -> {
                        // Other headers are not retained.
                    }
                }
            }
        }

        long internalDate = message.path("internalDate").asLong(0);
        LocalDateTime receivedAt = internalDate > 0
                ? LocalDateTime.ofInstant(Instant.ofEpochMilli(internalDate), ZoneId.systemDefault())
                : LocalDateTime.now();
        return new GmailMessageData(messageId, from, subject, receivedAt, extractBody(payload));
    }

    private String extractBody(JsonNode payload) {
        String mimeType = payload.path("mimeType").asText("");
        String encodedBody = payload.path("body").path("data").asText("");
        if ("text/plain".equalsIgnoreCase(mimeType) && !encodedBody.isBlank()) {
            return decodeBody(encodedBody);
        }

        JsonNode parts = payload.path("parts");
        String htmlFallback = "";
        if (parts.isArray()) {
            for (JsonNode part : parts) {
                String partType = part.path("mimeType").asText("");
                String nestedBody = extractBody(part);
                if ("text/plain".equalsIgnoreCase(partType) && !nestedBody.isBlank()) {
                    return nestedBody;
                }
                if ("text/html".equalsIgnoreCase(partType) && !nestedBody.isBlank()) {
                    htmlFallback = nestedBody;
                }
            }
        }
        if ("text/html".equalsIgnoreCase(mimeType) && !encodedBody.isBlank()) {
            htmlFallback = decodeBody(encodedBody);
        }
        if (htmlFallback.isBlank()) {
            return "";
        }
        return htmlFallback
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(?:p|div|tr|h[1-6]|li)>", "\n")
                .replaceAll("(?s)<[^>]*>", " ")
                .replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"")
                .replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">")
                .replaceAll("[ \\t]+", " ").replaceAll(" *\\n *", "\n").trim();
    }

    private String decodeBody(String encodedBody) {
        try {
            return new String(Base64.getUrlDecoder().decode(encodedBody), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException exception) {
            return "";
        }
    }
}
