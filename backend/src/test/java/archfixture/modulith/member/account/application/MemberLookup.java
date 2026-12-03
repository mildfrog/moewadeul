package archfixture.modulith.member.account.application;

import archfixture.modulith.member.account.domain.Member;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public class MemberLookup {

    public Member find(long id) {
        return new Member(id);
    }

    public String nickname(long id) {
        return find(id).nickname();
    }
}
