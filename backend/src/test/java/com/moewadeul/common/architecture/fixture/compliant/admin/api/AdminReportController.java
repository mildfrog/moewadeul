package com.moewadeul.common.architecture.fixture.compliant.admin.api;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin/reports")
public class AdminReportController {

    @GetMapping
    public ResponseEntity<PageBody<ReportRow>> list() {
        return null;
    }

    @GetMapping("/target")
    public Optional<Target> target() {
        return null;
    }

    @GetMapping("/counts")
    public Map<String, List<Long>> counts() {
        return null;
    }

    public record PageBody<T>(List<T> content, long total) {}

    public record ReportRow(long id, Status status, Instant createdAt, byte[] digest) {}

    public enum Status {
        OPEN,
        CLOSED
    }

    public sealed interface Target permits MemberTarget, PostTarget {}

    public record MemberTarget(long memberId, String nickname) implements Target {}

    public record PostTarget(long postId) implements Target {}
}
