package com.moewadeul.common.architecture.fixture.violation.admin.leak.admin.console.presentation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api")
public class AdminJoinedController {

    @GetMapping("admin/ledger")
    public LedgerRow ledger() {
        return null;
    }

    public record LedgerRow(long id, String contact) {}
}
