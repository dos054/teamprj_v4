package com.example.member.config;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DotenvConfig {

    @PostConstruct
    public void loadEnv() {
        // .env 파일은 선택사항 - 없어도 application.properties에서 설정 읽음
        try {
            Dotenv dotenv = Dotenv.configure()
                    .directory("./")
                    .ignoreIfMissing()  // 파일 없어도 에러 안 남
                    .load();

            if (dotenv != null) {
                dotenv.entries().forEach(entry -> {
                    if (System.getProperty(entry.getKey()) == null) {
                        System.setProperty(entry.getKey(), entry.getValue());
                    }
                });
                System.out.println("✅ .env 파일 로드됨 (선택사항)");
            }
        } catch (Exception e) {
            // .env 없어도 정상 작동 - application.properties 사용
            System.out.println("ℹ️ .env 파일 없음 - application.properties 설정 사용");
        }
    }
}
