package com.moewadeul.member.verification.application;

public class EmailVerificationFixture {

    private final EmailVerificationIssuer issuer;
    private final EmailVerificationService service;

    EmailVerificationFixture(EmailVerificationIssuer issuer, EmailVerificationService service) {
        this.issuer = issuer;
        this.service = service;
    }

    public String issueCode(long memberId, String requestIp, long outboxEventId) {
        return issuer.issueFor(memberId, requestIp, outboxEventId).orElseThrow().code();
    }

    public void requestResend(long memberId, String requestIp) {
        service.requestResend(memberId, requestIp);
    }
}
