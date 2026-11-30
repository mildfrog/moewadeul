package archfixture.c.compliant.admin.console;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin/members")
class AdminMemberController {

    @GetMapping
    public ResponseEntity<List<MemberSummary>> list() {
        return null;
    }
}
