package com.moewadeul.common.architecture.fixture.violation.admin.opaque.admin.console.presentation;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin/opaque")
public class AdminOpaqueController {

    @GetMapping("/object")
    public Envelope object() {
        return null;
    }

    @GetMapping("/map")
    public Map<String, Object> map() {
        return null;
    }

    @GetMapping("/wildcard")
    public ResponseEntity<?> wildcard() {
        return null;
    }

    @GetMapping("/variable")
    public <T> T variable() {
        return null;
    }

    @GetMapping("/raw")
    @SuppressWarnings("rawtypes")
    public List raw() {
        return null;
    }

    @GetMapping("/external")
    public Holder external() {
        return null;
    }

    @GetMapping("/open")
    public OpenInterface open() {
        return null;
    }

    @GetMapping("/safe")
    public List<SafeRow> safe() {
        return null;
    }

    public record Envelope(long id, Object payload) {}

    public record Holder(long id, Runnable task) {}

    public record SafeRow(String nickname) {}

    public interface OpenInterface {}
}
