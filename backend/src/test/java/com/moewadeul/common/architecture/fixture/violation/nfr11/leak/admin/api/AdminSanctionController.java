package com.moewadeul.common.architecture.fixture.violation.nfr11.leak.admin.api;

import org.springframework.web.bind.annotation.GetMapping;

public class AdminSanctionController {

    @GetMapping("/api/admin/sanctions/{id}")
    public SanctionDetail detail() {
        return null;
    }

    public record SanctionDetail(long id, String memberCI) {}
}
