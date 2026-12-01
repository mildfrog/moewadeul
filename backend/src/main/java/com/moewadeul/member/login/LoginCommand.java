package com.moewadeul.member.login;

record LoginCommand(String email, String password, String ip) {

    @Override
    public String toString() {
        return "LoginCommand[ip=" + ip + "]";
    }
}
