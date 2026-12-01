package com.moewadeul.basecamp.lifecycle.infrastructure;

import static com.moewadeul.basecamp.lifecycle.domain.BasecampBuilder.NOW;
import static com.moewadeul.basecamp.lifecycle.domain.BasecampBuilder.details;
import static com.moewadeul.common.testsupport.BasecampFixture.aBasecamp;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.basecamp.lifecycle.domain.Basecamp;
import com.moewadeul.basecamp.lifecycle.domain.BasecampDetails;
import com.moewadeul.basecamp.lifecycle.domain.BasecampMember;
import com.moewadeul.basecamp.lifecycle.domain.BasecampMemberRole;
import com.moewadeul.basecamp.lifecycle.domain.BasecampOpenPolicy;
import com.moewadeul.basecamp.lifecycle.domain.BasecampStatus;
import com.moewadeul.basecamp.lifecycle.domain.JoinCondition;
import com.moewadeul.common.profile.AgeGroup;
import com.moewadeul.common.profile.Gender;
import com.moewadeul.common.profile.TrustLevel;
import com.moewadeul.common.testsupport.BasecampFixture;
import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.spot.place.domain.GeoPoint;
import com.moewadeul.spot.place.domain.ParkAreaJudgement;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotRepository;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class BasecampJpaRepositoryIntegrationTest {

    private static final Instant CREATED_AT = Instant.parse("2026-10-05T03:00:00Z");

    @Autowired
    private BasecampFixture basecampFixture;

    private static final LocalDate START_DATE = LocalDate.of(2026, 10, 20);

    @Autowired
    private MemberFixture memberFixture;

    @Autowired
    private BasecampJpaRepository basecampRepository;

    @Autowired
    private SpotRepository spotRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    @DisplayName("[F-12] 저장한 베이스캠프를 다시 읽으면 캠프 리더 멤버 행과 합류 조건이 그대로 매핑된다")
    void savedBasecampIsReadBackWithMembersAndJoinCondition() {
        // given
        Member leader = memberFixture.save();
        long spotId = saveSpot();
        JoinCondition condition = JoinCondition.none()
                .withMinTrustLevel(TrustLevel.TRUSTED)
                .withAgeGroupRange(AgeGroup.TWENTIES, AgeGroup.FORTIES)
                .withSameGenderOnly(Gender.FEMALE);
        BasecampDetails details = new BasecampDetails(
                "북한산 백패킹",
                "함께 가요",
                START_DATE,
                START_DATE.plusDays(2),
                details(4, START_DATE).capacity(),
                condition);

        // when
        Long id = basecampRepository
                .saveAndFlush(Basecamp.open(leader.getId(), spotId, details, NOW))
                .getId();
        transactionTemplate.executeWithoutResult(status -> {
            Basecamp found = basecampRepository.findById(id).orElseThrow();

            // then
            assertThat(found.getStatus()).isEqualTo(BasecampStatus.RECRUITING);
            assertThat(found.getLeaderId()).isEqualTo(leader.getId());
            assertThat(found.getSpotId()).isEqualTo(spotId);
            assertThat(found.getCapacity()).isEqualTo(details.capacity());
            assertThat(found.getJoinCondition()).isEqualTo(condition);
            assertThat(found.getMembers()).hasSize(1);
            BasecampMember member = found.getMembers().get(0);
            assertThat(member.getMemberId()).isEqualTo(leader.getId());
            assertThat(member.getRole()).isEqualTo(BasecampMemberRole.LEADER);
            assertThat(found.headcount()).isEqualTo(1);
        });
    }

    @Test
    @DisplayName("[F-12][BC-01] 개수는 지정한 회원의 베이스캠프 중 지정한 상태만 센다")
    void countsOnlyGivenLeaderAndStatuses() {
        // given
        Member leader = memberFixture.save();
        Member other = memberFixture.save();
        long spotId = saveSpot();
        insert(leader, spotId, "RECRUITING");
        insert(leader, spotId, "CLOSED");
        insert(leader, spotId, "CONFIRMED");
        insert(leader, spotId, "CANCELED");
        insert(other, spotId, "RECRUITING");

        // when
        long counted =
                basecampRepository.countByLeaderIdAndStatusIn(leader.getId(), BasecampOpenPolicy.OPEN_COUNTED_STATUSES);

        // then
        assertThat(counted).isEqualTo(2);
    }

    private void insert(Member leader, long spotId, String status) {
        basecampFixture.insert(aBasecamp(leader.getId(), spotId)
                .title("기존")
                .description("기존")
                .status(status)
                .createdAt(CREATED_AT));
    }

    private long saveSpot() {
        Spot spot = Spot.bakji(
                "능선 끝 평지",
                new GeoPoint(37.25, 127.25),
                ParkAreaJudgement.outside(MutableClock.DEFAULT_INSTANT),
                MutableClock.DEFAULT_INSTANT);
        return spotRepository.save(spot).getId();
    }
}
