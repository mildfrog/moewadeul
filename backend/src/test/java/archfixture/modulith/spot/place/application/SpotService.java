package archfixture.modulith.spot.place.application;

import archfixture.modulith.common.text.Texts;
import archfixture.modulith.member.account.application.MemberLookup;
import archfixture.modulith.member.account.domain.Member;

public class SpotService {

    public String host(MemberLookup lookup, long id) {
        return Texts.trim(lookup.nickname(id));
    }

    public String hostOf(Member member) {
        return member.nickname();
    }
}
