package archfixture.modulith.member.account.domain;

public record Member(long id) {

    public String nickname() {
        return "회원" + id;
    }
}
