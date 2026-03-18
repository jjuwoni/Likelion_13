/*
package com.example.euljiqna.learning;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TextChunker {
    public List<String> chunk(String text, int size, int overlap) {
        List<String> out = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            int end = Math.min(text.length(), i + size);
            out.add(text.substring(i, end));
            int step = end - i;
            i = end - Math.min(overlap, step);
            if (i < 0) i = end;
        }
        return out;
    }
}
 */