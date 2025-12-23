package com.example.member.controller;

import com.example.member.dto.request.RegisterRequest;
import com.example.member.model.Member;
import com.example.member.repository.MemberRepository;
import com.example.member.service.EmailService;
import com.example.member.service.MemberService;
import com.example.member.util.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final MemberService memberService;
    private final MemberRepository memberRepository;
    private final EmailService emailService;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder;

    public AuthController(MemberService memberService, MemberRepository memberRepository,
                          EmailService emailService, JwtUtil jwtUtil) {
        this.memberService = memberService;
        this.memberRepository = memberRepository;
        this.emailService = emailService;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    // ==================== 회원가입 ====================
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        try {
            // 유효성 검사
            if (request.getName() == null || request.getName().trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이름을 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "아이디를 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            if (request.getPassword() == null || request.getPassword().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "비밀번호를 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            if (!request.getPassword().equals(request.getPasswordConfirm())) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "비밀번호가 일치하지 않습니다.");
                error.put("errorCode", "PASSWORD_MISMATCH");
                return ResponseEntity.badRequest().body(error);
            }

            // 중복 체크
            if (memberRepository.existsByUserId(request.getUserId())) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이미 사용 중인 아이디입니다.");
                error.put("errorCode", "DUPLICATE_USER_ID");
                return ResponseEntity.status(409).body(error);
            }

            if (memberRepository.existsByEmail(request.getEmail())) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이미 사용 중인 이메일입니다.");
                error.put("errorCode", "DUPLICATE_EMAIL");
                return ResponseEntity.status(409).body(error);
            }

            // Member 엔티티 생성
            Member member = new Member();
            member.setName(request.getName().trim());
            member.setUserId(request.getUserId().trim());
            member.setPassword(passwordEncoder.encode(request.getPassword()));
            member.setEmail(request.getEmail().trim());
            member.setUserType("member");

            // 저장
            Member saved = memberRepository.save(member);

            // 성공 응답 (비밀번호 제외)
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("id", saved.getUserId());
            responseData.put("userId", saved.getUserId());
            responseData.put("name", saved.getName());
            responseData.put("email", saved.getEmail());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "회원가입이 완료되었습니다.");
            response.put("data", responseData);

            return ResponseEntity.status(201).body(response);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "서버 오류가 발생했습니다: " + e.getMessage());
            error.put("errorCode", "INTERNAL_SERVER_ERROR");
            return ResponseEntity.status(500).body(error);
        }
    }

    // ==================== 이메일 인증 ====================
    @PostMapping("/email/send-code")
    public ResponseEntity<?> sendVerificationCode(@RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");
            String purpose = request.get("purpose");

            if (email == null || email.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이메일을 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            email = email.trim();

            // 회원가입용: 이메일 중복 체크
            if ("register".equals(purpose) && memberRepository.existsByEmail(email)) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이미 등록된 이메일입니다.");
                error.put("errorCode", "DUPLICATE_EMAIL");
                return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
            }

            // 재발송 제한 체크
            Long retryAfter = emailService.checkResendLimit(email);
            if (retryAfter != null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "인증번호는 30초마다 발송 가능합니다.");
                error.put("errorCode", "TOO_MANY_REQUESTS");
                error.put("retryAfter", retryAfter);
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(error);
            }

            // 인증코드 발송
            emailService.sendVerificationEmail(email);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "인증번호가 발송되었습니다.");
            
            Map<String, Object> data = new HashMap<>();
            data.put("email", email);
            data.put("expiresIn", 180);
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "이메일 발송에 실패했습니다: " + e.getMessage());
            error.put("errorCode", "INTERNAL_SERVER_ERROR");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping("/email/verify-code")
    public ResponseEntity<?> verifyCode(@RequestBody Map<String, String> request) {
        try {
            String email = request.get("email");
            String code = request.get("verificationCode");
            
            boolean verified = emailService.verifyCode(email, code);

            if (verified) {
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("message", "인증이 완료되었습니다.");
                
                Map<String, Boolean> data = new HashMap<>();
                data.put("verified", true);
                response.put("data", data);
                
                return ResponseEntity.ok(response);
            } else {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "인증번호가 일치하지 않습니다.");
                error.put("errorCode", "INVALID_VERIFICATION_CODE");
                return ResponseEntity.badRequest().body(error);
            }

        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "서버 오류가 발생했습니다.");
            error.put("errorCode", "INTERNAL_SERVER_ERROR");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // ==================== 아이디 중복 확인 ====================
    @GetMapping("/check-userid")
    public ResponseEntity<?> checkUserId(@RequestParam String userId) {
        try {
            if (userId == null || userId.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "아이디를 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            boolean available = !memberRepository.existsByUserId(userId.trim());

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", available ? "사용 가능한 아이디입니다." : "이미 사용 중인 아이디입니다.");

            Map<String, Boolean> data = new HashMap<>();
            data.put("available", available);
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "서버 오류가 발생했습니다.");
            error.put("errorCode", "INTERNAL_SERVER_ERROR");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // ==================== 로그인 ====================
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        try {
            String userId = request.get("userId");
            String password = request.get("password");
            String userType = request.get("userType"); // "normal" 또는 "admin"

            if (userId == null || userId.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "아이디를 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            if (password == null || password.isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "비밀번호를 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            // 회원 조회
            Member member = memberRepository.findByUserId(userId.trim()).orElse(null);
            if (member == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "아이디 또는 비밀번호가 올바르지 않습니다.");
                error.put("errorCode", "AUTH_FAILED");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }

            // 소셜 로그인 계정 체크는 제거됨 (Provider 필드 없음)

            // 비밀번호 검증
            if (!passwordEncoder.matches(password, member.getPassword())) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "아이디 또는 비밀번호가 올바르지 않습니다.");
                error.put("errorCode", "AUTH_FAILED");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
            }

            // 관리자 로그인 체크
            if ("admin".equals(userType) && !"admin".equalsIgnoreCase(member.getUserType())) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "관리자 권한이 없습니다.");
                error.put("errorCode", "AUTH_FAILED");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(error);
            }

            // JWT 토큰 생성
            String accessToken = jwtUtil.generateAccessToken(member.getUserId(), member.getUserType());
            String refreshToken = jwtUtil.generateRefreshToken(member.getUserId());

            // 성공 응답
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "로그인 성공");

            Map<String, Object> data = new HashMap<>();
            data.put("accessToken", accessToken);
            data.put("refreshToken", refreshToken);
            data.put("userId", member.getUserId());
            data.put("name", member.getName());
            data.put("email", member.getEmail());
            data.put("role", member.getUserType().toUpperCase());  // 대문자로 변환
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "서버 오류가 발생했습니다.");
            error.put("errorCode", "INTERNAL_SERVER_ERROR");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // ==================== 아이디 찾기 ====================
    @PostMapping("/find-userid")
    public ResponseEntity<?> findUserId(@RequestBody Map<String, String> request) {
        try {
            String name = request.get("name");
            String email = request.get("email");

            if (name == null || name.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이름을 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            if (email == null || email.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이메일을 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            // 회원 조회
            Member member = memberRepository.findByNameAndEmail(name.trim(), email.trim()).orElse(null);
            if (member == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "일치하는 회원 정보를 찾을 수 없습니다.");
                error.put("errorCode", "USER_NOT_FOUND");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }

            // 아이디 마스킹 처리
            String userId = member.getUserId();
            String maskedUserId = maskUserId(userId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "아이디를 찾았습니다.");

            Map<String, Object> data = new HashMap<>();
            data.put("userId", userId);
            data.put("maskedUserId", maskedUserId);
            data.put("createdAt", member.getCreatedAt() != null ? member.getCreatedAt().toString() : null);
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "서버 오류가 발생했습니다.");
            error.put("errorCode", "INTERNAL_SERVER_ERROR");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // ==================== 비밀번호 찾기 (임시 비밀번호 발급) ====================
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> request) {
        try {
            String name = request.get("name");
            String userId = request.get("userId");
            String email = request.get("email");

            if (name == null || name.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이름을 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            if (userId == null || userId.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "아이디를 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            if (email == null || email.trim().isEmpty()) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "이메일을 입력해주세요.");
                error.put("errorCode", "BAD_REQUEST");
                return ResponseEntity.badRequest().body(error);
            }

            // 회원 조회
            Member member = memberRepository.findByNameAndUserIdAndEmail(
                    name.trim(), userId.trim(), email.trim()).orElse(null);
            if (member == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "일치하는 회원 정보를 찾을 수 없습니다.");
                error.put("errorCode", "USER_NOT_FOUND");
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
            }

            // 소셜 로그인 계정 체크는 제거됨 (Provider 필드 없음)

            // 임시 비밀번호 생성
            String tempPassword = memberService.generateTempPassword();

            // 비밀번호 업데이트
            member.setPassword(passwordEncoder.encode(tempPassword));
            memberRepository.save(member);

            // 임시 비밀번호 이메일 발송
            emailService.sendTempPasswordEmail(email.trim(), tempPassword);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "임시 비밀번호가 이메일로 발송되었습니다.");

            Map<String, Object> data = new HashMap<>();
            data.put("email", maskEmail(email.trim()));
            response.put("data", data);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            e.printStackTrace();
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "서버 오류가 발생했습니다: " + e.getMessage());
            error.put("errorCode", "INTERNAL_SERVER_ERROR");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    // ==================== 유틸리티 메서드 ====================
    private String maskUserId(String userId) {
        if (userId == null || userId.length() <= 4) {
            return userId;
        }
        return userId.substring(0, 3) + "***" + userId.substring(userId.length() - 1);
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return email;
        }
        String[] parts = email.split("@");
        String local = parts[0];
        String domain = parts[1];
        if (local.length() <= 3) {
            return local.charAt(0) + "***@" + domain;
        }
        return local.substring(0, 3) + "***@" + domain;
    }
}
