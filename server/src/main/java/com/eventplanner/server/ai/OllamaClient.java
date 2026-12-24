package com.eventplanner.server.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * T-AI - small client for a local Ollama server (open source, runs on this computer).
 * Sends a prompt to POST /api/generate and returns the model's text answer.
 * Uses only the JDK (java.net.http) - no extra libraries.
 */
public class OllamaClient {

    private final String baseUrl;   // e.g. http://localhost:11434
    private final String model;     // e.g. qwen2.5:3b
    private final HttpClient http;

    public OllamaClient(String baseUrl, String model) {
        this.baseUrl = baseUrl;
        this.model = model;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /** Sends the prompt and waits for the full answer (stream = false). */
    public String ask(String prompt) throws IOException, InterruptedException {
        String body = "{"
                + "\"model\":\"" + escape(model) + "\","
                + "\"prompt\":\"" + escape(prompt) + "\","
                + "\"stream\":false"
                + "}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/generate"))
                .timeout(Duration.ofSeconds(120))          // a local model on CPU can be slow
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Ollama returned HTTP " + response.statusCode() + ": " + response.body());
        }
        return extractResponseField(response.body());
    }

    /** Escapes a Java string so it can be put inside a JSON string. */
    static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Reads the value of the "response" field from Ollama's JSON answer. */
    static String extractResponseField(String json) {
        String key = "\"response\":\"";
        int i = json.indexOf(key);
        if (i < 0) return "";
        i += key.length();
        StringBuilder sb = new StringBuilder();
        while (i < json.length()) {
            char c = json.charAt(i++);
            if (c == '"') break;                     // end of the string
            if (c == '\\' && i < json.length()) {
                char n = json.charAt(i++);
                switch (n) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case 'u':
                        sb.append((char) Integer.parseInt(json.substring(i, i + 4), 16));
                        i += 4;
                        break;
                    default: sb.append(n);           // \" \\ \/
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString().trim();
    }
}