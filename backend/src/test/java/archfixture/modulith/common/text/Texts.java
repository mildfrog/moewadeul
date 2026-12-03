package archfixture.modulith.common.text;

import archfixture.modulith.member.account.application.MemberLookup;

public final class Texts {

    private Texts() {}

    public static String trim(String value) {
        return value.strip();
    }

    public static String greeting(MemberLookup lookup, long id) {
        return lookup.nickname(id) + "님";
    }
}
