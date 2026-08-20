package com.example.backend;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHashTool {
    public static void main(String[] args) {
        if (args.length == 0) throw new IllegalArgumentException("Provide password as the first argument.");
        String password = args[0];
        System.out.println(new BCryptPasswordEncoder().encode(password));
    }
}
