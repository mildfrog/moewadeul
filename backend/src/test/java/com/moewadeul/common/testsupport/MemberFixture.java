package com.moewadeul.common.testsupport;

import static com.moewadeul.member.account.domain.MemberBuilder.aMember;

import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.account.domain.MemberBuilder;
import org.springframework.security.crypto.password.PasswordEncoder;

public class MemberFixture {

    private final MemberRepositoryFixture memberRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberFixture(MemberRepositoryFixture memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Member save() {
        return save(aMember());
    }

    public Member save(MemberBuilder member) {
        return memberRepository.saveAndFlush(member.build());
    }

    public Member saveWithPassword(String rawPassword) {
        return saveWithPassword(aMember(), rawPassword);
    }

    public Member saveWithPassword(MemberBuilder member, String rawPassword) {
        return save(member.passwordHash(passwordEncoder.encode(rawPassword)));
    }
}
