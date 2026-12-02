package archfixture.layered.violation.nfr11.leak.admin.audit.presentation;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audits")
class AdminAuditController {

    @GetMapping
    List<AuditEntryResponse> list() {
        return List.of();
    }
}
