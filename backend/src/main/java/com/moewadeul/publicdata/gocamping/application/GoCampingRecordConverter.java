package com.moewadeul.publicdata.gocamping.application;

import com.moewadeul.publicdata.gocamping.domain.GoCampingRecord;
import com.moewadeul.spot.publicspot.application.PublicSpotCommand;
import com.moewadeul.spot.publicspot.domain.PublicSpotOperatingStatus;
import com.moewadeul.spot.publicspot.domain.PublicSpotSetting;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class GoCampingRecordConverter {

    private static final Map<String, Function<GoCampingRecord, String>> FACILITY_FIELDS = facilityFields();

    private static final String REMOVED_SYNC_STATUS = "D";

    private static final Map<String, PublicSpotOperatingStatus> OPERATING_STATUSES = Map.of(
            "운영", PublicSpotOperatingStatus.OPERATING,
            "휴장", PublicSpotOperatingStatus.TEMPORARILY_CLOSED,
            "폐업", PublicSpotOperatingStatus.PERMANENTLY_CLOSED);

    private static final Map<String, PublicSpotSetting> SETTINGS = Map.of(
            "산", PublicSpotSetting.MOUNTAIN,
            "숲", PublicSpotSetting.FOREST,
            "계곡", PublicSpotSetting.VALLEY,
            "해변", PublicSpotSetting.BEACH,
            "섬", PublicSpotSetting.ISLAND,
            "강", PublicSpotSetting.RIVER,
            "호수", PublicSpotSetting.LAKE,
            "도심", PublicSpotSetting.CITY);

    private GoCampingRecordConverter() {}

    public static Optional<PublicSpotCommand> convert(GoCampingRecord item) {
        String externalId = blankToNull(item.contentId());
        String name = blankToNull(item.facltNm());
        if (externalId == null || name == null) {
            log.warn("gocamping item skipped: missing id or name contentId={}", externalId);
            return Optional.empty();
        }
        Double latitude = parseCoordinate(item.mapY());
        Double longitude = parseCoordinate(item.mapX());
        if (latitude == null || longitude == null) {
            log.warn("gocamping item skipped: unparseable coordinate contentId={}", externalId);
            return Optional.empty();
        }
        return Optional.of(new PublicSpotCommand(
                externalId,
                name,
                latitude,
                longitude,
                joinAddress(item.addr1(), item.addr2()),
                blankToNull(item.induty()),
                facilities(item),
                blankToNull(item.tel()),
                blankToNull(item.homepage()),
                operatingStatus(externalId, item.manageSttus()),
                parseDate(externalId, "hvofBgnde", item.hvofBgnde()),
                parseDate(externalId, "hvofEnddle", item.hvofEnddle()),
                parseDate(externalId, "modifiedtime", item.modifiedtime()),
                settings(externalId, item.lctCl())));
    }

    public static boolean isRemoved(GoCampingRecord item) {
        return REMOVED_SYNC_STATUS.equals(blankToNull(item.syncStatus()));
    }

    private static PublicSpotOperatingStatus operatingStatus(String externalId, String value) {
        String trimmed = blankToNull(value);
        if (trimmed == null) {
            return null;
        }
        PublicSpotOperatingStatus status = OPERATING_STATUSES.get(trimmed);
        if (status == null) {
            log.warn("gocamping item has unknown operating status contentId={} manageSttus={}", externalId, trimmed);
        }
        return status;
    }

    private static Set<PublicSpotSetting> settings(String externalId, String value) {
        Set<PublicSpotSetting> settings = EnumSet.noneOf(PublicSpotSetting.class);
        String trimmed = blankToNull(value);
        if (trimmed == null) {
            return settings;
        }
        for (String part : trimmed.split(",")) {
            addSetting(settings, externalId, blankToNull(part));
        }
        return settings;
    }

    private static void addSetting(Set<PublicSpotSetting> settings, String externalId, String value) {
        if (value == null) {
            return;
        }
        PublicSpotSetting setting = SETTINGS.get(value);
        if (setting == null) {
            log.warn("gocamping item has unknown setting contentId={} lctCl={}", externalId, value);
            return;
        }
        settings.add(setting);
    }

    private static LocalDate parseDate(String externalId, String field, String value) {
        String trimmed = blankToNull(value);
        if (trimmed == null) {
            return null;
        }
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeParseException e) {
            log.warn("gocamping item has unparseable date contentId={} field={}", externalId, field);
            return null;
        }
    }

    private static Double parseCoordinate(String value) {
        String trimmed = blankToNull(value);
        if (trimmed == null) {
            return null;
        }
        try {
            return Double.valueOf(trimmed);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String joinAddress(String addr1, String addr2) {
        String base = blankToNull(addr1);
        String detail = blankToNull(addr2);
        if (detail == null) {
            return base;
        }
        if (base == null) {
            return detail;
        }
        return base + " " + detail;
    }

    private static Map<String, String> facilities(GoCampingRecord item) {
        Map<String, String> facilities = new LinkedHashMap<>();
        FACILITY_FIELDS.forEach((key, getter) -> {
            String value = blankToNull(getter.apply(item));
            if (value != null) {
                facilities.put(key, value);
            }
        });
        return facilities;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }

    private static Map<String, Function<GoCampingRecord, String>> facilityFields() {
        Map<String, Function<GoCampingRecord, String>> fields = new LinkedHashMap<>();
        fields.put("toiletCo", GoCampingRecord::toiletCo);
        fields.put("swrmCo", GoCampingRecord::swrmCo);
        fields.put("wtrplCo", GoCampingRecord::wtrplCo);
        fields.put("brazierCl", GoCampingRecord::brazierCl);
        fields.put("sbrsCl", GoCampingRecord::sbrsCl);
        fields.put("sbrsEtc", GoCampingRecord::sbrsEtc);
        fields.put("posblFcltyCl", GoCampingRecord::posblFcltyCl);
        fields.put("posblFcltyEtc", GoCampingRecord::posblFcltyEtc);
        fields.put("animalCmgCl", GoCampingRecord::animalCmgCl);
        return Collections.unmodifiableMap(fields);
    }
}
