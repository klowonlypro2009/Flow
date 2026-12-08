package com.flow.app.ai;

import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Small HTTPS client for FLOW's private Cloudflare Worker proxy. */
public final class CloudAIClient {
    private CloudAIClient() { }

    public static String generate(String workerUrl, String accessToken, String prompt) throws Exception {
        String endpoint = workerUrl.trim();
        while (endpoint.endsWith("/")) endpoint = endpoint.substring(0, endpoint.length() - 1);
        if (!endpoint.endsWith("/chat")) endpoint += "/chat";
        URL url = new URL(endpoint);
        if (!"https".equalsIgnoreCase(url.getProtocol())) {
            throw new IllegalArgumentException("Cloud AI requires a secure HTTPS address.");
        }

        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(90000);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        connection.setRequestProperty("Authorization", "Bearer " + accessToken);

        JSONObject payload = new JSONObject();
        payload.put("prompt", prompt);
        byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
        connection.setFixedLengthStreamingMode(bytes.length);
        try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }

        int status = connection.getResponseCode();
        InputStream stream = status >= 200 && status < 300
                ? connection.getInputStream() : connection.getErrorStream();
        String response;
        try (InputStream input = stream; ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            if (input == null) throw new IllegalStateException("The cloud server returned no response.");
            byte[] chunk = new byte[4096];
            int count;
            while ((count = input.read(chunk)) != -1) buffer.write(chunk, 0, count);
            response = buffer.toString(StandardCharsets.UTF_8.name());
        } finally {
            connection.disconnect();
        }
        JSONObject result = new JSONObject(response);
        if (status < 200 || status >= 300) {
            throw new IllegalStateException(result.optString("error", "Cloud AI request failed (" + status + ")."));
        }
        String text = result.optString("text", "").trim();
        if (text.isEmpty()) throw new IllegalStateException("Cloud AI returned an empty answer.");
        return text;
    }
}
