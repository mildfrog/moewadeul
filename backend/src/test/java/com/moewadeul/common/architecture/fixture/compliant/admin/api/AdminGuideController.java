package com.moewadeul.common.architecture.fixture.compliant.admin.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin-guide")
public class AdminGuideController {

    @GetMapping
    public GuideAuthor author() {
        return null;
    }

    public record GuideAuthor(String email) {}
}
