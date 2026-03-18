/*
package com.example.euljiqna.learning;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;
import java.net.URI;
import java.net.URL;
import java.util.regex.Pattern;

@Service
public class UrlFetcher {
    private static final Pattern PRIVATE = Pattern.compile(
            "^(localhost|127\\.|10\\.|192\\.168\\.|172\\.(1[6-9]|2\\d|3[0-1])\\.).*");

    public String fetchText(String url) throws Exception {
        // 1. 보안 검증 (SSRF 방지)
        URI u = URI.create(url);
        if (!u.getScheme().startsWith("http")) throw new IllegalArgumentException("http/https만 허용");
        String host = u.getHost();
        if (host == null || PRIVATE.matcher(host).find())
            throw new IllegalArgumentException("허용되지 않은 호스트입니다.");

        // 2. PDF 처리
        if (url.toLowerCase().endsWith(".pdf")) {
            try (var in = new URL(url).openStream();
                 var doc = org.apache.pdfbox.pdmodel.PDDocument.load(in)) {
                return new org.apache.pdfbox.text.PDFTextStripper().getText(doc);
            }
        }

        // 3. HTML 처리
        Document doc = Jsoup.connect(url)
                .userAgent("EuljiQnaBot/1.0")
                .timeout(15000)
                .get();

        // 불필요한 요소 제거
        String[] remove = {"header", "footer", "nav", "script", "style", ".gnb", ".lnb", ".footer"};
        for (String sel : remove) doc.select(sel).remove();

        return doc.body() != null ? doc.body().text() : doc.text();
    }
}

 */