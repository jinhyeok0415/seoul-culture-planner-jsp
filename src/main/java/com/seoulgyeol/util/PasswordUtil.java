package com.seoulgyeol.util;

import at.favre.lib.crypto.bcrypt.BCrypt;
import java.nio.charset.StandardCharsets;

/** 비밀번호 해시 (BCrypt). 평문 비밀번호는 저장하지 않는다. */
public final class PasswordUtil {
    private static final int COST = 10;

    private PasswordUtil() {
    }

    public static String hash(String plain) {
        return BCrypt.withDefaults().hashToString(COST, plain.toCharArray());
    }

    /** 해시가 형식에 맞지 않으면 false (예외 대신). */
    public static boolean verify(String plain, String hash) {
        if (plain == null || hash == null || hash.isEmpty()) {
            return false;
        }
        try {
            return BCrypt.verifyer().verify(plain.getBytes(StandardCharsets.UTF_8), hash.getBytes(StandardCharsets.UTF_8)).verified;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
