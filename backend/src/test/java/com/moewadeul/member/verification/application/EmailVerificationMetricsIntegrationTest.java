package com.moewadeul.member.verification.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.account.domain.MemberErrorCode;
import com.moewadeul.member.signup.application.SignupFixture;
import com.moewadeul.member.signup.application.SignupFixture.SignedUp;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class EmailVerificationMetricsIntegrationTest {

    private static final String VALID_PASSWORD = "Passw0rd!xyz";
    private static final String REQUEST_IP = "203.0.113.7";

    @Autowired
    private SignupFixture signupFixture;

    @Autowired
    private EmailVerificationService emailVerificationService;

    @Autowired
    private EmailVerificationIssuer emailVerificationIssuer;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    @DisplayName("[NFR-09] 맞는 코드로 이메일 인증을 마치면 인증 완료 수가 1 오르고, 틀린 코드는 세지 않는다")
    void countsOnlySuccessfulEmailVerification() {
        // given
        long memberId = signUp(TestSequence.email()).memberId();
        String code = emailVerificationIssuer
                .issueFor(memberId, REQUEST_IP, TestSequence.next())
                .orElseThrow()
                .code();
        String wrongCode = code.equals("000000") ? "111111" : "000000";
        double before = emailVerifications();

        // when
        assertThatThrownBy(() -> emailVerificationService.verify(memberId, wrongCode))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", MemberErrorCode.EMAIL_CODE_INVALID);
        double afterWrongCode = emailVerifications();
        emailVerificationService.verify(memberId, code);

        // then
        assertThat(afterWrongCode).isEqualTo(before);
        assertThat(emailVerifications()).isEqualTo(before + 1);
    }

    private SignedUp signUp(String email) {
        return signupFixture.signUp(email, VALID_PASSWORD, TestSequence.nickname(), REQUEST_IP);
    }

    private double emailVerifications() {
        return meterRegistry
                .get("moewadeul.member.email.verifications")
                .counter()
                .count();
    }
}
