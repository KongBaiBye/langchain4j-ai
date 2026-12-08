package com.xq.knowledge.utils;

/** 密码强度校验 */
public final class Passwords {

    /** 禁止实例化 */
    private Passwords() {
    }

    /** 至少 8 位，且同时包含字母和数字 */
    public static void assertStrong(String password) {
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("密码至少 8 位");
        }
        boolean letter = false;
        boolean digit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                letter = true;
            } else if (Character.isDigit(c)) {
                digit = true;
            }
        }
        if (!letter || !digit) {
            throw new IllegalArgumentException("密码需同时包含字母和数字");
        }
    }
}
