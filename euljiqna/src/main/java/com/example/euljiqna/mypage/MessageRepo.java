package com.example.euljiqna.mypage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface MessageRepo extends JpaRepository<Message, Long> {
    List<Message> findByConversationIdOrderByCreatedAtAsc(String convId);
    List<Message> findTop20ByConversationIdOrderByCreatedAtDesc(String conversationId);

    @Query("""
    select m from Message m
    where m.conversation.id = :cid
      and m.createdAt >= :start and m.createdAt < :end
    order by m.createdAt asc
  """)
    List<Message> findByConvBetween(@Param("cid") String convId,
                                    @Param("start") Instant startInclusive,
                                    @Param("end") Instant endExclusive);
}
