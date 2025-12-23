package com.du.boardservice.service;

import com.du.boardservice.model.Notice;
import com.du.boardservice.repository.NoticeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NoticeService {
    
    private final NoticeRepository noticeRepository;
    
    public NoticeService(NoticeRepository noticeRepository) {
        this.noticeRepository = noticeRepository;
    }
    
    // 전체 공지사항 조회 (중요 공지 먼저)
    public List<Notice> getAllNotices() {
        return noticeRepository.findAllOrderByImportantAndCreatedAt();
    }
    
    // 공지사항 상세 조회 (조회수 증가)
    @Transactional
    public Notice getNoticeById(Long id) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("공지사항을 찾을 수 없습니다."));
        
        noticeRepository.incrementViewCount(id);
        notice.setViewCount(notice.getViewCount() + 1);
        
        return notice;
    }
    
    // 공지사항 작성 (관리자 전용)
    public Notice createNotice(Notice notice, String role) {
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("관리자만 공지사항을 작성할 수 있습니다.");
        }
        return noticeRepository.save(notice);
    }
    
    // 공지사항 수정 (관리자 전용)
    public Notice updateNotice(Long id, Notice updatedNotice, String role) {
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("관리자만 공지사항을 수정할 수 있습니다.");
        }
        
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("공지사항을 찾을 수 없습니다."));
        
        notice.setTitle(updatedNotice.getTitle());
        notice.setContent(updatedNotice.getContent());
        if (updatedNotice.getIsImportant() != null) {
            notice.setIsImportant(updatedNotice.getIsImportant());
        }
        
        return noticeRepository.save(notice);
    }
    
    // 공지사항 삭제 (관리자 전용)
    public void deleteNotice(Long id, String role) {
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("관리자만 공지사항을 삭제할 수 있습니다.");
        }
        
        if (!noticeRepository.existsById(id)) {
            throw new RuntimeException("공지사항을 찾을 수 없습니다.");
        }
        
        noticeRepository.deleteById(id);
    }
    
    // 중요 공지 토글 (관리자 전용)
    @Transactional
    public Notice toggleImportant(Long id, String role) {
        if (!"ADMIN".equals(role)) {
            throw new RuntimeException("관리자만 중요 공지를 설정할 수 있습니다.");
        }
        
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("공지사항을 찾을 수 없습니다."));
        
        notice.setIsImportant(!notice.getIsImportant());
        return noticeRepository.save(notice);
    }
}
