package com.moewadeul.member.password.presentation;

import com.moewadeul.member.account.domain.MailableEmail;
import com.moewadeul.member.account.domain.Member;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record PasswordResetRequest(
        @NotBlank(message = "이메일을 입력해 주세요.")
        @Email(message = "이메일 형식이 맞지 않아요.")
        @MailableEmail
        @Size(max = Member.EMAIL_MAX_LENGTH, message = "이메일은 " + Member.EMAIL_MAX_LENGTH + "자 이하여야 해요.")
        String email) {

    @Override
    public String toString() {
        return "PasswordResetRequest[***]";
    }
}
