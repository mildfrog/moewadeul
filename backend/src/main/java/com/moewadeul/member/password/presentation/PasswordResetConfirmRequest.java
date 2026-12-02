package com.moewadeul.member.password.presentation;

import com.moewadeul.member.account.domain.ConfirmedPassword;
import com.moewadeul.member.account.domain.PasswordsMatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@PasswordsMatch(message = "새 비밀번호 확인이 새 비밀번호와 달라요.")
record PasswordResetConfirmRequest(
        @NotBlank(message = "재설정 링크가 올바르지 않아요. 메일의 링크로 다시 들어와 주세요.")
        @Size(max = 128, message = "재설정 링크가 올바르지 않아요. 메일의 링크로 다시 들어와 주세요.")
        String token,

        @NotBlank(message = "새 비밀번호를 입력해 주세요.") @Size(max = 128, message = "새 비밀번호가 너무 길어요.")
        String newPassword,

        @NotNull(message = "새 비밀번호 확인을 입력해 주세요.") @Size(max = 128, message = "새 비밀번호 확인이 너무 길어요.")
        String newPasswordConfirm)
        implements ConfirmedPassword {

    @Override
    public String passwordToConfirm() {
        return newPassword;
    }

    @Override
    public String passwordConfirmation() {
        return newPasswordConfirm;
    }

    @Override
    public String confirmationFieldName() {
        return "newPasswordConfirm";
    }

    @Override
    public String toString() {
        return "PasswordResetConfirmRequest[***]";
    }
}
