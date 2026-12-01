package com.moewadeul.program.enrollment.application;

import static com.moewadeul.common.testsupport.MemberRowFixture.aMemberRow;
import static com.moewadeul.common.testsupport.PaymentFixture.aPayment;
import static com.moewadeul.common.testsupport.ProgramApplicationFixture.anApplication;
import static com.moewadeul.common.testsupport.ProgramFixture.aProgram;
import static com.moewadeul.member.account.domain.MemberBuilder.aMember;

import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.MemberRowFixture;
import com.moewadeul.common.testsupport.MemberRowFixture.NewMemberRow;
import com.moewadeul.common.testsupport.MutableClock;
import com.moewadeul.common.testsupport.PaymentFixture;
import com.moewadeul.common.testsupport.ProgramApplicationFixture;
import com.moewadeul.common.testsupport.ProgramFixture;
import com.moewadeul.common.testsupport.ProgramVacancyAlertFixture;
import com.moewadeul.common.testsupport.TestSequence;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public final class ProgramApplyFixture {

    private static final Instant NOW = MutableClock.DEFAULT_INSTANT;
    private static final String AT_DEFAULT_INSTANT = "2026-10-05 03:00:00";

    private final JdbcTemplate jdbc;
    private final MemberRepositoryFixture memberRepository;
    private final ProgramFixture programs;
    private final ProgramApplicationFixture applications;
    private final PaymentFixture payments;
    private final ProgramVacancyAlertFixture vacancyAlerts;
    private final MemberRowFixture members;

    public ProgramApplyFixture(JdbcTemplate jdbc, MemberRepositoryFixture memberRepository) {
        this.jdbc = jdbc;
        this.memberRepository = memberRepository;
        this.programs = new ProgramFixture(jdbc);
        this.applications = new ProgramApplicationFixture(jdbc);
        this.payments = new PaymentFixture(jdbc);
        this.vacancyAlerts = new ProgramVacancyAlertFixture(jdbc);
        this.members = new MemberRowFixture(jdbc);
    }

    public long saveMember() {
        return memberRepository.saveAndFlush(aMember().build()).getId();
    }

    public long saveVerifiedMember() {
        return saveVerifiedMember(2007);
    }

    public long saveVerifiedMinor() {
        return saveVerifiedMember(2008);
    }

    private long saveVerifiedMember(int birthYear) {
        long memberId = saveMember();
        jdbc.update(
                "INSERT INTO identity_verification (member_id, birth_year, gender, ci_hash, provider, verified_at,"
                        + " created_at, updated_at) VALUES (?, ?, 'MALE', ?, 'FAKE', ?, ?, ?)",
                memberId,
                birthYear,
                "%064d".formatted(memberId),
                AT_DEFAULT_INSTANT,
                AT_DEFAULT_INSTANT,
                AT_DEFAULT_INSTANT);
        return memberId;
    }

    public long saveProgram(int capacity, boolean overnight) {
        return saveProgram(
                capacity, overnight, NOW.minus(Duration.ofHours(1)), NOW.plus(Duration.ofDays(5)), "SCHEDULED");
    }

    public long saveProgram(int capacity, boolean overnight, Instant applyOpenAt, Instant applyCloseAt, String status) {
        long adminId = saveMember();
        return programs.insert(aProgram(adminId)
                .capacity(capacity)
                .overnight(overnight)
                .status(status)
                .period(NOW.plus(Duration.ofDays(7)), NOW.plus(Duration.ofDays(8)))
                .applyPeriod(applyOpenAt, applyCloseAt)
                .createdAt(NOW));
    }

    public long saveApplication(long programId, long memberId, String status) {
        return applications.insert(anApplication(programId, memberId).status(status));
    }

    public void fillSeats(long programId, int count) {
        for (int i = 0; i < count; i++) {
            saveApplication(programId, saveMember(), "CONFIRMED");
        }
    }

    public long saveApplication(long programId, long memberId, String status, Instant paymentDueAt) {
        return applications.insert(
                anApplication(programId, memberId).status(status).paymentDueAt(paymentDueAt));
    }

    public void savePayment(long applicationId, String status) {
        payments.insert(aPayment(applicationId).status(status));
    }

    public String applicationStatus(long applicationId) {
        return jdbc.queryForObject("SELECT status FROM program_application WHERE id = ?", String.class, applicationId);
    }

    public int paymentCount(long applicationId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM payment WHERE program_application_id = ?", Integer.class, applicationId);
    }

    public String paymentStatus(long applicationId) {
        return jdbc.queryForObject(
                "SELECT status FROM payment WHERE program_application_id = ?", String.class, applicationId);
    }

    public int outboxCount(String eventType, long aggregateId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM outbox_event WHERE event_type = ? AND aggregate_id = ?",
                Integer.class,
                eventType,
                aggregateId);
    }

    public int activeCount(long programId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM program_application WHERE program_id = ?"
                        + " AND status IN ('PENDING_PAYMENT', 'CONFIRMED')",
                Integer.class,
                programId);
    }

    public int applicationCount(long programId, long memberId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM program_application WHERE program_id = ? AND member_id = ?",
                Integer.class,
                programId,
                memberId);
    }

    public void saveVacancyAlert(long programId, long memberId) {
        vacancyAlerts.insert(programId, memberId);
    }

    public List<Long> saveEmailVerifiedMembers(int count) {
        long firstSeq = TestSequence.next();
        List<NewMemberRow> rows = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String suffix = firstSeq + "-" + i;
            rows.add(aMemberRow()
                    .email("bulk-" + suffix + "@example.com")
                    .nickname("b-" + suffix)
                    .emailVerifiedAt(NOW)
                    .createdAt(NOW));
        }
        members.insertAll(rows);
        return jdbc.queryForList(
                "SELECT id FROM member WHERE email LIKE ? ORDER BY id", Long.class, "bulk-" + firstSeq + "-%");
    }

    public void saveVacancyAlerts(long programId, List<Long> memberIds) {
        vacancyAlerts.insertAll(programId, memberIds);
    }

    public int vacancyAlertCount(long programId, long memberId) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM program_vacancy_alert WHERE program_id = ? AND member_id = ?",
                Integer.class,
                programId,
                memberId);
    }

    public LocalDateTime vacancyAlertNotifiedAt(long programId, long memberId) {
        return jdbc.queryForObject(
                "SELECT notified_at FROM program_vacancy_alert WHERE program_id = ? AND member_id = ?",
                LocalDateTime.class,
                programId,
                memberId);
    }

    public List<String> seatReleasedPayloads(long programId) {
        return jdbc.queryForList(
                "SELECT payload FROM outbox_event WHERE event_type = 'PROGRAM_SEAT_RELEASED'"
                        + " AND aggregate_type = 'PROGRAM' AND aggregate_id = ? ORDER BY id",
                String.class,
                programId);
    }
}
