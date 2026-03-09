package com.example.chatbot.chatbot;

import com.example.toktok.chatbot.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface MessageRepo extends JpaRepository<Message, Long> {
    List<Message> findByConvIdOrderByCreatedAtAsc(String convId);
    List<Message> findByConvIdAndIdLessThanOrderByIdDesc(String convId, Long beforeId, Pageable p);
    List<Message> findByConvIdOrderByIdDesc(String convId, Pageable p);

    // 날짜별 조회(로컬타임존 보정은 컨트롤러에서)
    List<Message> findByConvIdAndCreatedAtBetweenOrderByCreatedAtAsc(
            String convId, Instant start, Instant end
    );
}