package com.example.member.dto.request;

import lombok.Data;

@Data
public class RegisterRequest {
    private String name;
    private String userId;
    private String password;
    private String passwordConfirm;
    private String email;
    private String verificationCode;
}
