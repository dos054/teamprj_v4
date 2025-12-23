package com.du.boardservice.repository;

import com.du.boardservice.model.Notice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    // 고정 공지 조회 (상단 고정)
    List<Notice> findByIsPinnedTrueOrderByCreatedAtDesc();

    // 일반 공지 조회 (최신순)
    List<Notice> findByIsPinnedFalseOrderByCreatedAtDesc();

    // 전체 공지 조회 (고정 공지 먼저, 그 다음 최신순)
    @Query("SELECT n FROM Notice n ORDER BY n.isPinned DESC, n.createdAt DESC")
    List<Notice> findAllOrderByPinnedAndCreatedAt();

    // 조회수 증가
    @Modifying
    @Query("UPDATE Notice n SET n.viewCount = n.viewCount + 1 WHERE n.noticeId = :id")
    void incrementViewCount(@Param("id") Long id);
}
