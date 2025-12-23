package com.du.boardservice.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 공지사항 엔티티
 * 관리자만 생성/수정/삭제 가능, 일반 사용자는 읽기만 가능
 */
@Entity
@Table(name = "notice")
@Data
public class Notice {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String title;  // 제목
    
    @Column(nullable = false, length = 5000)
    private String content;  // 내용
    
    @Column(nullable = false)
    private String author;  // 작성자 (관리자 userId)
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;  // 작성일
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;  // 수정일
    
    @Column(name = "view_count")
    private Integer viewCount = 0;  // 조회수
    
    @Column(name = "is_important")
    private Boolean isImportant = false;  // 중요 공지 여부 (상단 고정)
    
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.viewCount == null) this.viewCount = 0;
        if (this.isImportant == null) this.isImportant = false;
    }
    
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
