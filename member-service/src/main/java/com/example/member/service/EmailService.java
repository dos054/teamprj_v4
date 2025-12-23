package com.example.member.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    private final Map<String, Long> lastSendTime = new ConcurrentHashMap<>();
    private final Map<String, VerificationCode> verificationCodes = new ConcurrentHashMap<>();

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public String generateCode() {
        Random random = new Random();
        return String.format("%06d", random.nextInt(1000000));
    }

    // 인증코드 이메일 발송
    public void sendVerificationEmail(String toEmail) {
        try {
            String code = generateCode();
            
            long expiryTime = System.currentTimeMillis() + (5 * 60 * 1000);
            verificationCodes.put(toEmail, new VerificationCode(code, expiryTime));

            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("[커피 주문 서비스] 이메일 인증코드");
            message.setText("안녕하세요!\n\n"
                    + "회원가입 인증코드: " + code + "\n\n"
                    + "이 코드는 5분간 유효합니다.\n"
                    + "본인이 요청하지 않은 경우 이 메일을 무시해주세요.");

            System.out.println("📧 이메일 발송 시도: " + toEmail);
            System.out.println("📧 인증코드: " + code);
            
            mailSender.send(message);
            lastSendTime.put(toEmail, System.currentTimeMillis());
            
            System.out.println("✅ 이메일 발송 성공!");

        } catch (Exception e) {
            System.out.println("❌ 이메일 발송 실패: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("이메일 발송 실패: " + e.getMessage(), e);
        }
    }

    // 임시 비밀번호 발송
    public void sendTempPasswordEmail(String toEmail, String tempPassword) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("[커피 주문 서비스] 임시 비밀번호 발급");
            message.setText("안녕하세요!\n\n"
                    + "임시 비밀번호가 발급되었습니다.\n\n"
                    + "임시 비밀번호: " + tempPassword + "\n\n"
                    + "로그인 후 반드시 비밀번호를 변경해주세요.");

            mailSender.send(message);

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("이메일 발송 실패: " + e.getMessage(), e);
        }
    }

    public Long checkResendLimit(String email) {
        Long lastTime = lastSendTime.get(email);
        if (lastTime != null) {
            long elapsed = (System.currentTimeMillis() - lastTime) / 1000;
            if (elapsed < 30) {
                return 30 - elapsed;
            }
        }
        return null;
    }

    public boolean verifyCode(String email, String code) {
        VerificationCode stored = verificationCodes.get(email);

        if (stored == null) {
            return false;
        }
        
        if (System.currentTimeMillis() > stored.expiryTime) {
            verificationCodes.remove(email);
            return false;
        }
        
        if (stored.code.equals(code)) {
            verificationCodes.remove(email);
            lastSendTime.remove(email);
            return true;
        }
        
        return false;
    }

    private static class VerificationCode {
        String code;
        long expiryTime;

        VerificationCode(String code, long expiryTime) {
            this.code = code;
            this.expiryTime = expiryTime;
        }
    }
}
