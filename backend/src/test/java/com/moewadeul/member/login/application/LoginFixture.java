package com.moewadeul.member.login.application;

import com.moewadeul.member.account.domain.MemberStatus;

public class LoginFixture {

    private final MemberLoginService service;

    LoginFixture(MemberLoginService service) {
        this.service = service;
    }

    public MemberStatus login(String email, String password, String requestIp) {
        return service.login(new LoginCommand(email, password, requestIp)).status();
    }
}
