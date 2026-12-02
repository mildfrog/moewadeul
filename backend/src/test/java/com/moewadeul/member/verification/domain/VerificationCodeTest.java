package com.moewadeul.member.verification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class VerificationCodeTest {

    private static final long MEMBER_ID = 1L;
    private static final String CODE = "123456";
    private static final String SHA256_OF_1_COLON_123456 =
            "0a5538553f1a5746c15e0ad5df86655c5663ef805941dcdab1d17b3ecbfe7718";

    @ParameterizedTest
    @ValueSource(longs = {0, 7, 42, 999, 12_345, 999_999, 1_000_007})
    @DisplayName("[F-01][EV-01] 코드는 원천값 앞 8바이트를 백만으로 나눈 나머지이고, 숫자 6자리에 앞자리는 0으로 채운다")
    void codeFromSeedIsSixDigitsPaddedWithZeros(long leadingValue) {
        // given
        byte[] seed = ByteBuffer.allocate(32).putLong(0, leadingValue).array();

        // when
        VerificationCode code = VerificationCode.fromSeed(seed);

        // then
        assertThat(code.value()).isEqualTo("%06d".formatted(leadingValue % 1_000_000));
    }

    @Test
    @DisplayName("[F-01][EV-01] 원천값 앞 8바이트를 부호 없는 수로 읽어서 모든 바이트가 0xFF여도 숫자 6자리다")
    void codeFromSeedReadsLeadingBytesAsUnsigned() {
        // given
        byte[] seed = new byte[32];
        Arrays.fill(seed, (byte) 0xFF);

        // when & then
        assertThat(VerificationCode.fromSeed(seed).value()).isEqualTo("551615");
    }

    @Test
    @DisplayName("[F-01][EV-01] 실제 난수 원천값으로 만든 코드는 모두 숫자 6자리 형식이다")
    void codesFromRandomSeedsAreWellFormed() {
        // given
        SecureRandom random = new SecureRandom();
        byte[] seed = new byte[32];

        // when & then
        for (int i = 0; i < 1_000; i++) {
            random.nextBytes(seed);
            assertThat(VerificationCode.isWellFormed(
                            VerificationCode.fromSeed(seed).value()))
                    .isTrue();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"000000", "123456", "999999"})
    @DisplayName("[F-01][EV-01] 숫자 6자리는 올바른 형식이다")
    void sixDigitsAreWellFormed(String code) {
        assertThat(VerificationCode.isWellFormed(code)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"12345", "1234567", "12345a", " 12345", "12 456", "-12345", "１２３４５６", "١٢٣٤٥٦"})
    @DisplayName("[F-01][EV-01] 자리 수가 다르거나 숫자가 아닌 문자가 있으면 올바른 형식이 아니다")
    void wrongLengthOrNonDigitsAreNotWellFormed(String code) {
        assertThat(VerificationCode.isWellFormed(code)).isFalse();
    }

    @Test
    @DisplayName("[F-01][EV-01] 형식이 틀린 값으로는 코드를 만들 수 없다")
    void cannotCreateMalformedCode() {
        assertThatThrownBy(() -> new VerificationCode("12345")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("[F-01][EV-01] 해시는 회원 ID와 코드를 \":\"로 이은 문자열의 SHA-256 소문자 16진수 64자다")
    void hashIsLowercaseSha256HexOfMemberIdAndCode() {
        // when
        String hash = VerificationCode.hash(MEMBER_ID, CODE);

        // then
        assertThat(hash).hasSize(64).matches("[0-9a-f]{64}").isEqualTo(SHA256_OF_1_COLON_123456);
    }

    @Test
    @DisplayName("[F-01][EV-01] 같은 코드라도 회원이 다르면 해시가 다르다")
    void sameCodeHasDifferentHashForDifferentMembers() {
        assertThat(VerificationCode.hash(1L, CODE)).isNotEqualTo(VerificationCode.hash(2L, CODE));
        assertThat(VerificationCode.hash(11L, "1")).isNotEqualTo(VerificationCode.hash(1L, "11"));
    }

    @Test
    @DisplayName("[F-01][EV-02] 저장된 해시와 같은 회원·같은 코드일 때만 일치한다")
    void matchesOnlyForSameMemberAndSameCode() {
        assertThat(VerificationCode.matches(MEMBER_ID, CODE, SHA256_OF_1_COLON_123456))
                .isTrue();
        assertThat(VerificationCode.matches(MEMBER_ID, "123457", SHA256_OF_1_COLON_123456))
                .isFalse();
        assertThat(VerificationCode.matches(2L, CODE, SHA256_OF_1_COLON_123456)).isFalse();
    }

    @Test
    @DisplayName("[F-01][EV-02] 코드나 저장된 해시가 null이거나 해시가 잘려 있으면 일치하지 않는다")
    void doesNotMatchNullOrTruncatedHash() {
        assertThat(VerificationCode.matches(MEMBER_ID, null, SHA256_OF_1_COLON_123456))
                .isFalse();
        assertThat(VerificationCode.matches(MEMBER_ID, CODE, null)).isFalse();
        assertThat(VerificationCode.matches(MEMBER_ID, CODE, SHA256_OF_1_COLON_123456.substring(0, 63)))
                .isFalse();
        assertThat(VerificationCode.matches(MEMBER_ID, CODE, SHA256_OF_1_COLON_123456.toUpperCase(Locale.ROOT)))
                .isFalse();
    }

    @Test
    @DisplayName("[F-01] toString은 코드 값을 드러내지 않는다")
    void toStringHidesValue() {
        // when
        String text = new VerificationCode(CODE).toString();

        // then
        assertThat(text).doesNotContain(CODE);
    }
}
