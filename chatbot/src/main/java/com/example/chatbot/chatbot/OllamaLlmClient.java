package com.example.chatbot.chatbot;

import com.example.toktok.chatbot.OllamaChatRequest;
import com.example.toktok.chatbot.OllamaMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.Disposable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class OllamaLlmClient implements LlmClient {
    private final WebClient http;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String model;
    private final Map<String,Object> defaultOptions;

    public OllamaLlmClient(OllamaProps props, WebClient.Builder builder) {
        this.http = builder.baseUrl(props.getBaseUrl()).build();
        this.model = props.getModel();
        this.defaultOptions = props.getOptions();
    }

    @Override
    public void stream(String systemPrompt, List<Message> context, String userText, TokenHandler h) {
        // 1) DB 히스토리 → Ollama 히스토리로 변환 (USER/BOT만 존재)
        List<OllamaMessage> history = new ArrayList<>();

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            history.add(new OllamaMessage("system", systemPrompt));
        }

        // 한국어 강제 가드(user) — system 바로 다음에 둔다 (효과 극대화)
        history.add(new OllamaMessage(
                "user",
                "이 대화의 모든 응답은 한국어로만 작성해. 다른 언어 사용은 금지야."
        ));


        for (Message m : context) {
            String role = switch (m.getRole()) {
                case USER -> "user";
                case BOT  -> "assistant";  // BOT = 이전 모델 응답
            };
            history.add(new OllamaMessage(role, m.getContent()));
        }

        // 현재 사용자 발화 추가
        history.add(new OllamaMessage("user", userText));

        // 2) 요청 본문
        var req = new OllamaChatRequest();
        req.model = model;
        req.messages = history;
        req.stream = true;
        req.options = defaultOptions;

        // 3) NDJSON 스트리밍 구독
        Disposable sub = http.post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_NDJSON, MediaType.APPLICATION_JSON)
                .bodyValue(req)
                .retrieve()
                .bodyToFlux(byte[].class)
                .map(b -> new String(b, StandardCharsets.UTF_8))
                .flatMapIterable(body -> List.of(body.split("\\R")))
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .subscribe(
                        line -> {
                            try {
                                JsonNode n = mapper.readTree(line);

                                // 토큰 추출 (Ollama는 이런 형태: {"message":{"role":"assistant","content":"토큰"}, "done":false})
                                if (n.has("message")) {
                                    String piece = n.path("message").path("content").asText("");
                                    if (!piece.isEmpty()) h.onToken(piece);
                                }

                                // 종료 신호
                                if (n.path("done").asBoolean(false)) {
                                    h.onComplete();
                                }
                            } catch (Exception e) {
                                System.err.println("stream chunk parse skip: " + line);
                            }
                        },
                        err -> h.onError(new RuntimeException(err)),
                        () -> { /* done=true에서 onComplete 호출됨 */ }
                );

        // 필요 시 취소 훅을 연결해 sub.dispose() 호출하도록 확장 가능
    }
}
