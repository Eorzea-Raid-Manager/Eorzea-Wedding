package com.eorzeawedding.wedding;

/** 웨딩 멤버의 권한. 숫자가 클수록 많은 일을 할 수 있다. */
public enum Permission {
    READ("read", 1),
    WRITE("write", 2),
    MANAGE("manage", 3);

    private final String value;
    private final int level;

    Permission(String value, int level) {
        this.value = value;
        this.level = level;
    }

    public String value() {
        return value;
    }

    public boolean allows(Permission required) {
        return level >= required.level;
    }

    public static Permission of(String value) {
        for (Permission p : values()) {
            if (p.value.equals(value)) {
                return p;
            }
        }
        throw new IllegalArgumentException("알 수 없는 권한: " + value);
    }
}
