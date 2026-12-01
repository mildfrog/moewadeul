package archfixture.layered.compliant.admin.console.presentation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin-guide")
class AdminGuideController {

    @GetMapping
    public GuideAuthor author() {
        return null;
    }

    public record GuideAuthor(String email) {}
}
