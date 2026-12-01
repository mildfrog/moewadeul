package com.moewadeul.common.architecture.fixture.violation.nfr11.sealed.admin.console.presentation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin/recipients")
public class AdminRecipientController {

    @GetMapping
    public Recipient recipient() {
        return null;
    }

    @GetMapping("/shapes")
    public Shape shape() {
        return null;
    }

    public sealed interface Recipient permits ByMail, ByName {}

    public record ByMail(String email) implements Recipient {}

    public record ByName(String nickname) implements Recipient {}

    public interface Shape {}

    public record Circle(double radius, String phone) implements Shape {}
}
