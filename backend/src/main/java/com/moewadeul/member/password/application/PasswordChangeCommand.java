package com.moewadeul.member.password.application;

public record PasswordChangeCommand(
        long memberId, String currentPassword, String newPassword, String ip, String currentSessionId) {

    @Override
    public String toString() {
        return "PasswordChangeCommand[memberId=" + memberId + "]";
    }
}
