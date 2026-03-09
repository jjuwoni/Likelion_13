package com.example.chatbot.chatbot;

import java.util.List;
import java.util.Map;

public class OllamaChatRequest {
    public String model;
    public List<OllamaMessage> messages;
    public Boolean stream = true;
    public Map<String,Object> options;
    public String format; // 필요시 "json"
}