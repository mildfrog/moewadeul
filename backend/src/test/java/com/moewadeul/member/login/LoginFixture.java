package com.moewadeul.member.login;

import com.moewadeul.member.account.MemberStatus;

public class LoginFixture {

    private final MemberLoginService service;

    LoginFixture(MemberLoginService service) {
        this.service = service;
    }

    public MemberStatus login(String email, String password, String requestIp) {
        return service.login(new LoginCommand(email, password, requestIp)).status();
    }
}
