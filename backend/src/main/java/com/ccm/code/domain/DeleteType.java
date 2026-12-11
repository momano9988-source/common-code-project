package com.ccm.code.domain;

/** 상세코드 삭제 구분 (DB_DESIGN 3.2 {@code del_type}, ARCHITECTURE 6.2). */
public enum DeleteType {
    /** 개별 삭제(REQ-004-2). */
    SINGLE('S'),
    /** 그룹 삭제 연동(REQ-004-1, DEC-014). */
    GROUP('G');

    private final char code;

    DeleteType(char code) {
        this.code = code;
    }

    public char code() {
        return code;
    }

    public static DeleteType of(char code) {
        for (DeleteType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        throw new IllegalArgumentException("알 수 없는 삭제 구분: " + code);
    }
}
