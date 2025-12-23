package com.du.boardservice.controller;

import com.du.boardservice.model.Notice;
import com.du.boardservice.service.NoticeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notices")
public class NoticeController {
    
    private final NoticeService noticeService;
    
    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }
    
    // =============================================
    // 일반 사용자용 API (읽기 전용)
    // =============================================
    
    // 전체 공지사항 조회 (누구나 가능)
    @GetMapping
    public ResponseEntity<List<Notice>> getAllNotices() {
        return ResponseEntity.ok(noticeService.getAllNotices());
    }
    
    // 공지사항 상세 조회 (누구나 가능)
    @GetMapping("/{id}")
    public ResponseEntity<?> getNoticeById(@PathVariable Long id) {
        try {
            Notice notice = noticeService.getNoticeById(id);
            return ResponseEntity.ok(notice);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    // =============================================
    // 관리자 전용 API
    // =============================================
    
    // 공지사항 작성 (관리자 전용)
    @PostMapping("/admin")
    public ResponseEntity<?> createNotice(
            @RequestBody CreateNoticeRequest request,
            HttpServletRequest httpRequest) {
        try {
            String userId = (String) httpRequest.getAttribute("userId");
            String role = (String) httpRequest.getAttribute("role");
            
            if (userId == null) {
                return ResponseEntity.status(401).body("로그인이 필요합니다.");
            }
            
            if (!"ADMIN".equals(role)) {
                return ResponseEntity.status(403).body("관리자만 공지사항을 작성할 수 있습니다.");
            }
            
            if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("제목을 입력해주세요.");
            }
            
            if (request.getContent() == null || request.getContent().trim().isEmpty()) {
                return ResponseEntity.badRequest().body("내용을 입력해주세요.");
            }
            
            Notice notice = new Notice();
            notice.setTitle(request.getTitle().trim());
            notice.setContent(request.getContent().trim());
            notice.setAuthor(userId);
            notice.setIsPinned(request.getIsImportant() != null ? request.getIsImportant() : false);

            Notice savedNotice = noticeService.createNotice(notice, role);

            Map<String, Object> response = new HashMap<>();
            response.put("message", "공지사항이 등록되었습니다.");
            response.put("noticeId", savedNotice.getNoticeId());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    
    // 공지사항 수정 (관리자 전용)
    @PutMapping("/admin/{id}")
    public ResponseEntity<?> updateNotice(
            @PathVariable Long id,
            @RequestBody UpdateNoticeRequest request,
            HttpServletRequest httpRequest) {
        try {
            String role = (String) httpRequest.getAttribute("role");
            
            if (!"ADMIN".equals(role)) {
                return ResponseEntity.status(403).body("관리자만 공지사항을 수정할 수 있습니다.");
            }
            
            Notice updatedNotice = new Notice();
            updatedNotice.setTitle(request.getTitle());
            updatedNotice.setContent(request.getContent());
            updatedNotice.setIsPinned(request.getIsImportant());
            
            noticeService.updateNotice(id, updatedNotice, role);
            
            Map<String, String> response = new HashMap<>();
            response.put("message", "공지사항이 수정되었습니다.");
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    
    // 공지사항 삭제 (관리자 전용)
    @DeleteMapping("/admin/{id}")
    public ResponseEntity<?> deleteNotice(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {
        try {
            String role = (String) httpRequest.getAttribute("role");
            
            if (!"ADMIN".equals(role)) {
                return ResponseEntity.status(403).body("관리자만 공지사항을 삭제할 수 있습니다.");
            }
            
            noticeService.deleteNotice(id, role);
            
            Map<String, String> response = new HashMap<>();
            response.put("message", "공지사항이 삭제되었습니다.");
            
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    
    // 공지 고정 토글 (관리자 전용)
    @PostMapping("/admin/{id}/pin")
    public ResponseEntity<?> togglePinned(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {
        try {
            String role = (String) httpRequest.getAttribute("role");

            if (!"ADMIN".equals(role)) {
                return ResponseEntity.status(403).body("관리자만 공지 고정을 설정할 수 있습니다.");
            }

            Notice notice = noticeService.togglePinned(id, role);

            Map<String, Object> response = new HashMap<>();
            response.put("message", notice.getIsPinned() ? "공지가 고정되었습니다." : "공지 고정이 해제되었습니다.");
            response.put("isPinned", notice.getIsPinned());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    
    // DTO 클래스들
    public static class CreateNoticeRequest {
        private String title;
        private String content;
        private Boolean isImportant;
        
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Boolean getIsImportant() { return isImportant; }
        public void setIsImportant(Boolean isImportant) { this.isImportant = isImportant; }
    }
    
    public static class UpdateNoticeRequest {
        private String title;
        private String content;
        private Boolean isImportant;
        
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public Boolean getIsImportant() { return isImportant; }
        public void setIsImportant(Boolean isImportant) { this.isImportant = isImportant; }
    }
}
