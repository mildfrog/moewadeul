package com.moewadeul.basecamp.membership.application;

public class BasecampMembershipFixture {

    private final BasecampApprovalService approvalService;
    private final BasecampMembershipService membershipService;

    BasecampMembershipFixture(BasecampApprovalService approvalService, BasecampMembershipService membershipService) {
        this.approvalService = approvalService;
        this.membershipService = membershipService;
    }

    public void approve(long basecampId, long applicationId, long leaderId) {
        approvalService.approve(basecampId, applicationId, leaderId);
    }

    public void leave(long basecampId, long memberId) {
        membershipService.leave(basecampId, memberId);
    }
}
