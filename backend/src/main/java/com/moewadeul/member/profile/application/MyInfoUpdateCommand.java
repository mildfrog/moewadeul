package com.moewadeul.member.profile.application;

import com.moewadeul.common.patch.PatchField;
import com.moewadeul.member.account.domain.Member;
import java.util.Objects;
import org.springframework.modulith.NamedInterface;

@NamedInterface(name = "api", propagate = false)
public record MyInfoUpdateCommand(
        PatchField<String> nickname, PatchField<String> selfAgeGroup, PatchField<String> selfGender) {

    public static final int NICKNAME_MIN_LENGTH = Member.NICKNAME_MIN_LENGTH;

    public static final int NICKNAME_MAX_LENGTH = Member.NICKNAME_MAX_LENGTH;

    public MyInfoUpdateCommand {
        Objects.requireNonNull(nickname, "nickname");
        Objects.requireNonNull(selfAgeGroup, "selfAgeGroup");
        Objects.requireNonNull(selfGender, "selfGender");
    }
}
