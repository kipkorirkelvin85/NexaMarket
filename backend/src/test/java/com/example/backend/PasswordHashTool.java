package com.example.backend;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashTool {
    public static void main(String[] args) {
        String password = args.length > 0 ? args[0] : "Duke@23";
        System.out.println(new BCryptPasswordEncoder().encode(password));
    }
}
