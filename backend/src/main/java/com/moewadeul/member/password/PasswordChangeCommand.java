package com.moewadeul.member.password;

record PasswordChangeCommand(
        long memberId, String currentPassword, String newPassword, String ip, String currentSessionId) {

    @Override
    public String toString() {
        return "PasswordChangeCommand[memberId=" + memberId + "]";
    }
}
