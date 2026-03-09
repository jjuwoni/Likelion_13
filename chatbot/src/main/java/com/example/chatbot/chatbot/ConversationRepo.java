package com.example.chatbot.chatbot;

import com.example.toktok.chatbot.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepo extends JpaRepository<Conversation, String> { }