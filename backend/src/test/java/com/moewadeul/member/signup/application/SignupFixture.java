package com.moewadeul.member.signup.application;

public class SignupFixture {

    private final MemberSignupService service;

    SignupFixture(MemberSignupService service) {
        this.service = service;
    }

    public SignedUp signUp(String email, String password, String nickname, String requestIp) {
        SignupResult result = service.signUp(new SignupCommand(email, password, nickname, requestIp));
        return new SignedUp(result.memberId());
    }

    public record SignedUp(Long memberId) {}
}
