package com.moewadeul.trust.sanction.domain;

public enum SanctionType {
    WARNING,
    SUSPEND_7D,
    SUSPEND_30D,
    PERMANENT,
    TEMPORARY_72H;

    public boolean isSuspension() {
        return this != WARNING;
    }
}
