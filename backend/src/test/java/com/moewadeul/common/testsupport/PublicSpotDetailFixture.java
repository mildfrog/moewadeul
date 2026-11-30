package com.moewadeul.common.testsupport;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;

public class PublicSpotDetailFixture {

    private static final String INSERT =
            "INSERT INTO public_spot_detail (spot_id, source, external_id, category, facilities, phone, homepage,"
                    + " operating_status, closed_from, closed_until, source_date, synced_at, created_at, updated_at)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, COALESCE(?, NOW(6)), COALESCE(?, NOW(6)),"
                    + " COALESCE(?, NOW(6)))";

    private final JdbcTemplate jdbc;

    public PublicSpotDetailFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static NewPublicSpotDetail aPublicSpotDetail(long spotId) {
        return new NewPublicSpotDetail(spotId);
    }

    public void insert(NewPublicSpotDetail detail) {
        jdbc.update(
                INSERT,
                detail.spotId,
                detail.source,
                detail.externalId == null ? String.valueOf(detail.spotId) : detail.externalId,
                detail.category,
                detail.facilitiesJson,
                detail.phone,
                detail.homepage,
                detail.operatingStatus,
                detail.closedFrom,
                detail.closedUntil,
                detail.sourceDate,
                timestamp(detail.syncedAt != null ? detail.syncedAt : detail.createdAt),
                timestamp(detail.createdAt),
                timestamp(detail.updatedAt != null ? detail.updatedAt : detail.createdAt));
    }

    public void insertSettings(long spotId, String... settings) {
        for (String setting : settings) {
            jdbc.update("INSERT INTO public_spot_setting (spot_id, setting) VALUES (?, ?)", spotId, setting);
        }
    }

    private static Timestamp timestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    public static final class NewPublicSpotDetail {

        private final long spotId;
        private String source = "GOCAMPING";
        private String externalId;
        private String category;
        private String facilitiesJson;
        private String phone;
        private String homepage;
        private String operatingStatus;
        private LocalDate closedFrom;
        private LocalDate closedUntil;
        private LocalDate sourceDate;
        private Instant syncedAt;
        private Instant createdAt;
        private Instant updatedAt;

        private NewPublicSpotDetail(long spotId) {
            this.spotId = spotId;
        }

        public NewPublicSpotDetail source(String source) {
            this.source = source;
            return this;
        }

        public NewPublicSpotDetail externalId(String externalId) {
            this.externalId = externalId;
            return this;
        }

        public NewPublicSpotDetail category(String category) {
            this.category = category;
            return this;
        }

        public NewPublicSpotDetail facilitiesJson(String facilitiesJson) {
            this.facilitiesJson = facilitiesJson;
            return this;
        }

        public NewPublicSpotDetail phone(String phone) {
            this.phone = phone;
            return this;
        }

        public NewPublicSpotDetail homepage(String homepage) {
            this.homepage = homepage;
            return this;
        }

        public NewPublicSpotDetail operatingStatus(String operatingStatus) {
            this.operatingStatus = operatingStatus;
            return this;
        }

        public NewPublicSpotDetail closed(LocalDate closedFrom, LocalDate closedUntil) {
            this.closedFrom = closedFrom;
            this.closedUntil = closedUntil;
            return this;
        }

        public NewPublicSpotDetail sourceDate(LocalDate sourceDate) {
            this.sourceDate = sourceDate;
            return this;
        }

        public NewPublicSpotDetail timestamps(Instant instant) {
            this.syncedAt = instant;
            this.createdAt = instant;
            this.updatedAt = instant;
            return this;
        }
    }
}
