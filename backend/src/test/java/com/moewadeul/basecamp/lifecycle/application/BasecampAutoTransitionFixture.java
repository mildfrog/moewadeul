package com.moewadeul.basecamp.lifecycle.application;

import static com.moewadeul.common.testsupport.BasecampFixture.aBasecamp;
import static com.moewadeul.common.testsupport.SpotFixture.aSpot;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;

import com.moewadeul.common.event.BasecampEvents;
import com.moewadeul.common.testsupport.BasecampFixture;
import com.moewadeul.common.testsupport.IdentityVerificationFixture;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.SpotFixture;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

public final class BasecampAutoTransitionFixture {

    static final String AT_DEFAULT_INSTANT = "2026-10-05 03:00:00";
    private static final Instant AT = Instant.parse("2026-10-05T03:00:00Z");
    public static final LocalDate START_DATE = LocalDate.of(2026, 10, 20);
    public static final LocalDate END_DATE = START_DATE.plusDays(2);

    private final JdbcTemplate jdbc;
    private final MemberRepositoryFixture memberRepository;
    private final JsonMapper jsonMapper;

    public BasecampAutoTransitionFixture(
            JdbcTemplate jdbc, MemberRepositoryFixture memberRepository, JsonMapper jsonMapper) {
        this.jdbc = jdbc;
        this.memberRepository = memberRepository;
        this.jsonMapper = jsonMapper;
    }

    long saveMember() {
        return memberRepository.saveAndFlush(aMember().build()).getId();
    }

    public long saveVerifiedMember() {
        long memberId = saveMember();
        new IdentityVerificationFixture(jdbc).verify(memberId, AT);
        return memberId;
    }

    public long saveBasecamp(String status, String closedReason, LocalDate startDate, LocalDate endDate) {
        long leaderId = saveVerifiedMember();
        long spotId = new SpotFixture(jdbc).insert(aSpot().name("개머리언덕"));
        long basecampId = new BasecampFixture(jdbc)
                .insert(aBasecamp(leaderId, spotId)
                        .dates(startDate, endDate)
                        .status(status)
                        .closedReason(closedReason)
                        .createdAt(AT));
        insertMember(basecampId, leaderId, "LEADER", "ACTIVE");
        return basecampId;
    }

    public long saveBasecamp(String status) {
        return saveBasecamp(status, null, START_DATE, END_DATE);
    }

    long saveBasecampWithMembers(String status, int memberCount) {
        long basecampId = saveBasecamp(status);
        for (int i = 0; i < memberCount; i++) {
            insertMember(basecampId, saveVerifiedMember(), "MEMBER", "ACTIVE");
        }
        return basecampId;
    }

    public long leaderIdOf(long basecampId) {
        return jdbc.queryForObject("SELECT leader_id FROM basecamp WHERE id = ?", Long.class, basecampId);
    }

    long firstMemberIdOf(long basecampId) {
        return jdbc.queryForObject(
                "SELECT member_id FROM basecamp_member WHERE basecamp_id = ? AND role = 'MEMBER' ORDER BY id LIMIT 1",
                Long.class,
                basecampId);
    }

    public void insertMember(long basecampId, long memberId, String role, String status) {
        new BasecampFixture(jdbc).insertMember(basecampId, memberId, role, status, AT);
    }

    public long insertPendingApplication(long basecampId) {
        return new BasecampFixture(jdbc).insertApplication(basecampId, saveVerifiedMember(), "PENDING", AT);
    }

    String statusOf(long basecampId) {
        return jdbc.queryForObject("SELECT status FROM basecamp WHERE id = ?", String.class, basecampId);
    }

    String applicationStatusOf(long applicationId) {
        return jdbc.queryForObject("SELECT status FROM basecamp_application WHERE id = ?", String.class, applicationId);
    }

    int eventCount(String eventType) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM outbox_event WHERE event_type = ?", Integer.class, eventType);
    }

    int eventCount(String eventType, long basecampId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM outbox_event WHERE event_type = ? AND aggregate_id = ?",
                Integer.class,
                eventType,
                basecampId);
    }

    int totalEventCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM outbox_event", Integer.class);
    }

    int activeMemberCount(long basecampId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM basecamp_member WHERE basecamp_id = ? AND status = 'ACTIVE'",
                Integer.class,
                basecampId);
    }

    List<Long> payloadMemberIdsOf(String eventType, long basecampId) {
        String json = jdbc.queryForObject(
                "SELECT payload FROM outbox_event WHERE event_type = ? AND aggregate_id = ?",
                String.class,
                eventType,
                basecampId);
        return jsonMapper.readValue(json, BasecampEvents.MembersPayload.class).memberIds();
    }
}
