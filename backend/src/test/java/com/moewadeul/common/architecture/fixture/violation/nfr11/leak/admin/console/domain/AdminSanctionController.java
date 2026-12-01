package com.moewadeul.common.architecture.fixture.violation.nfr11.leak.admin.console.domain;

import org.springframework.web.bind.annotation.GetMapping;

public class AdminSanctionController {

    @GetMapping("/api/admin/sanctions/{id}")
    public SanctionDetail detail() {
        return null;
    }

    @GetMapping("/api/admin/sanctions/rows")
    public ArrayRow[] rows() {
        return null;
    }

    public record ArrayRow(String phone) {}

    public record SanctionDetail(long id, String memberCI) {}
}
