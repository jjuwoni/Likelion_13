/*
package com.example.euljiqna.learning;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class UrlAnswerService {
    private final UrlFetcher fetcher;
    private final TextChunker chunker;
    private final RestClient http = RestClient.builder()
            .baseUrl("http://localhost:11434") // yml 그대로이므로 하드코딩
            .build();

    public String answer(String url, String question) throws Exception {
        String text = fetcher.fetchText(url);
        var chunks = chunker.chunk(text, 2000, 200);
        var ctx = String.join("\n---\n", chunks.subList(0, Math.min(3, chunks.size())));

        String system = """
      You must answer ONLY using the provided Source. If not found, say you don't know.
      Keep dates/numbers exactly as in the source. Answer in Korean.
      """;
        String prompt = """
      [Source from %s]
      %s

      [User Question]
      %s

      [Instructions]
      - If info is missing, reply: "제공된 페이지에 해당 정보가 없습니다."
      - 마지막 줄에 (출처: %s)
      """.formatted(url, ctx, question, url);

        Map<String,Object> req = Map.of(
                "model","qwen2.5:7b",
                "prompt", system + "\n\n" + prompt,
                "stream", false
        );
        Map res = http.post().uri("/api/generate").body(req).retrieve().body(Map.class);
        return (String) res.get("response");
    }
}

 */