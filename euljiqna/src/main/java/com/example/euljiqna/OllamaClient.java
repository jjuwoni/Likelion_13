package com.example.euljiqna;

import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Component
public class OllamaClient {
    @Value("${ollama.baseUrl:http://localhost:11434}") String baseUrl;
    @Value("${ollama.model:qwen2.5:7b}") String model;

    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(10))
            .writeTimeout(Duration.ofSeconds(60))
            .readTimeout(Duration.ofSeconds(120))
            .build();
    private final ObjectMapper om = new ObjectMapper();

    public String generate(String prompt, Map<String,Object> options) throws IOException {
        var payload = new HashMap<String,Object>();
        payload.put("model", model);
        payload.put("prompt", prompt);
        payload.put("stream", false);
        if (options != null) payload.put("options", options);

        Request req = new Request.Builder()
                .url(baseUrl + "/api/generate")
                .post(RequestBody.create(om.writeValueAsBytes(payload), MediaType.parse("application/json")))
                .build();

        try (Response res = http.newCall(req).execute()) {
            if (!res.isSuccessful()) throw new IOException("Ollama error: " + res.code() + " " + res.message());
            var node = om.readTree(res.body().byteStream());
            return node.path("response").asText();
        }
    }
}
