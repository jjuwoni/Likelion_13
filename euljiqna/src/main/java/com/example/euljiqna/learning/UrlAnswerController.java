/*
package com.example.euljiqna.learning;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UrlAnswerController {
    private final UrlAnswerService svc;

    public static record UrlQ(String url, String question) {}

    @PostMapping("/url-answer")
    public Map<String,Object> urlAnswer(@RequestBody UrlQ q) throws Exception {
        String ans = svc.answer(q.url(), q.question());
        return Map.of("answer", ans, "source", q.url());
    }
}

 */