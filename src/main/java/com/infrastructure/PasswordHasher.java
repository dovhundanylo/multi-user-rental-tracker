package com.infrastructure;

import com.password4j.Password;

public class PasswordHasher {

    public static String hash(String password) {

        String hash = Password.hash(password)
                .withBcrypt()
                .getResult();
        return hash;
    }

    public static boolean verify(String password, String hash) {
        boolean correct = Password.check(password, hash)
                .withBcrypt();
        return correct;
    }
}
