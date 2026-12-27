package com.dms.faultagent.entity;

public enum ProposalStatus {
    PENDING(0),
    CONFIRMED(1),
    REJECTED(2);

    private final int code;

    ProposalStatus(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public static ProposalStatus fromCode(Integer code) {
        if (code == null) {
            return PENDING;
        }
        return switch (code) {
            case 0 -> PENDING;
            case 1 -> CONFIRMED;
            case 2 -> REJECTED;
            default -> throw new IllegalArgumentException("未知提案状态: " + code);
        };
    }
}
