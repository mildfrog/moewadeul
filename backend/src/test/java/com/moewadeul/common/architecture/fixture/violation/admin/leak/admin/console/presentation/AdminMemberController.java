package com.moewadeul.common.architecture.fixture.violation.admin.leak.admin.console.presentation;

import com.moewadeul.common.architecture.fixture.violation.admin.leak.admin.console.application.MemberSummary;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin/members")
public class AdminMemberController {

    @GetMapping
    public ResponseEntity<List<MemberSummary>> list() {
        return null;
    }
}
