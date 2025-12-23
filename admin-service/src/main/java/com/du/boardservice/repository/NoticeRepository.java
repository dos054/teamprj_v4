package com.du.boardservice.repository;

import com.du.boardservice.model.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
    
    // 중요 공지 조회 (상단 고정)
    List<Notice> findByIsImportantTrueOrderByCreatedAtDesc();
    
    // 일반 공지 조회 (최신순)
    List<Notice> findByIsImportantFalseOrderByCreatedAtDesc();
    
    // 전체 공지 조회 (중요 공지 먼저, 그 다음 최신순)
    @Query("SELECT n FROM Notice n ORDER BY n.isImportant DESC, n.createdAt DESC")
    List<Notice> findAllOrderByImportantAndCreatedAt();
    
    // 조회수 증가
    @Modifying
    @Query("UPDATE Notice n SET n.viewCount = n.viewCount + 1 WHERE n.id = :id")
    void incrementViewCount(@Param("id") Long id);
}
