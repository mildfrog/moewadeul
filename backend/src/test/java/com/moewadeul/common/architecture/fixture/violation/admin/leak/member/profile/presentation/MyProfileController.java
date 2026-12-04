package com.moewadeul.common.architecture.fixture.violation.admin.leak.member.profile.presentation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/members/me")
public class MyProfileController {

    @GetMapping
    public ProfileResponse profile() {
        return null;
    }

    public record ProfileResponse(String email, String phone) {}
}
