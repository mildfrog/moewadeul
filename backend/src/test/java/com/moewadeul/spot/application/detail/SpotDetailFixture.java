package com.moewadeul.spot.application.detail;

import static com.moewadeul.common.testsupport.BasecampFixture.aBasecamp;
import static com.moewadeul.common.testsupport.PublicSpotDetailFixture.aPublicSpotDetail;
import static com.moewadeul.member.domain.MemberBuilder.aMember;

import com.moewadeul.common.testsupport.BasecampFixture;
import com.moewadeul.common.testsupport.MemberFixture;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.PublicSpotDetailFixture;
import com.moewadeul.common.testsupport.TestSequence;
import com.moewadeul.member.domain.MemberStatus;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

final class SpotDetailFixture {

    static final double RIDGE_LAT = 37.71;
    static final double RIDGE_LNG = 128.75;

    private final JdbcTemplate jdbcTemplate;
    private final MemberFixture memberFixture;

    SpotDetailFixture(JdbcTemplate jdbcTemplate, MemberFixture memberFixture) {
        this.jdbcTemplate = jdbcTemplate;
        this.memberFixture = memberFixture;
    }

    void insertPublicDetail(
            long spotId,
            String source,
            String facilities,
            LocalDate sourceDate,
            String operatingStatus,
            LocalDate closedFrom,
            LocalDate closedUntil) {
        new PublicSpotDetailFixture(jdbcTemplate)
                .insert(aPublicSpotDetail(spotId)
                        .source(source)
                        .facilitiesJson(facilities)
                        .sourceDate(sourceDate)
                        .operatingStatus(operatingStatus)
                        .closed(closedFrom, closedUntil));
    }

    long insertBasecamp(long spotId, String status, String startDate, String endDate) {
        return insertBasecamp(spotId, status, startDate, endDate, 6, TestSequence.unique("베이스캠프"));
    }

    long insertBasecamp(long spotId, String status, String startDate, String endDate, int capacity, String title) {
        long leaderId =
                memberFixture.save(aMember().status(MemberStatus.ACTIVE)).getId();
        return new BasecampFixture(jdbcTemplate)
                .insert(aBasecamp(leaderId, spotId)
                        .title(title)
                        .description("설명")
                        .dates(LocalDate.parse(startDate), LocalDate.parse(endDate))
                        .capacity(capacity)
                        .status(status));
    }

    void insertBasecampMembers(long basecampId, String status, int count) {
        for (int i = 0; i < count; i++) {
            new BasecampFixture(jdbcTemplate)
                    .insertMember(
                            basecampId,
                            memberFixture
                                    .save(aMember().status(MemberStatus.ACTIVE))
                                    .getId(),
                            "MEMBER",
                            status,
                            MutableClock.DEFAULT_INSTANT,
                            null);
        }
    }
}
