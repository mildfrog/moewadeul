package com.moewadeul.spot.bakji.application;

import com.moewadeul.common.error.BusinessException;
import com.moewadeul.common.error.CommonErrorCode;
import com.moewadeul.common.error.EnumParser;
import com.moewadeul.common.patch.PatchField;
import com.moewadeul.spot.bakji.domain.BakjiContent;
import com.moewadeul.spot.bakji.domain.BakjiDetail;
import com.moewadeul.spot.bakji.domain.BakjiDetailRepository;
import com.moewadeul.spot.bakji.domain.BakjiDuplicateCandidate;
import com.moewadeul.spot.bakji.domain.BakjiDuplicateCondition;
import com.moewadeul.spot.bakji.domain.BakjiGroundType;
import com.moewadeul.spot.bakji.domain.BakjiSignalLevel;
import com.moewadeul.spot.bakji.domain.BakjiSubmission;
import com.moewadeul.spot.bakji.infrastructure.BakjiDuplicateMapper;
import com.moewadeul.spot.bakji.infrastructure.BakjiDuplicateRow;
import com.moewadeul.spot.bakji.infrastructure.ProtectedAreaEvidenceMapper;
import com.moewadeul.spot.bakji.infrastructure.ProtectedAreaEvidenceRow;
import com.moewadeul.spot.park.application.ParkAreaJudgeService;
import com.moewadeul.spot.park.domain.ParkWarningTexts;
import com.moewadeul.spot.park.domain.SpotParkWarning;
import com.moewadeul.spot.place.domain.GeoPoint;
import com.moewadeul.spot.place.domain.ParkAreaJudgement;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.SpotRepository;
import com.moewadeul.spot.place.domain.SpotSearchBox;
import com.moewadeul.spot.place.domain.WeatherGrid;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BakjiCommandService {

    private static final int DUPLICATE_RADIUS_METERS = 50;
    private static final int MAX_DUPLICATE_CANDIDATES = 10;
    private static final String SIGNAL_LEVEL_MESSAGE =
            "통신 상태는 " + EnumParser.names(BakjiSignalLevel.class) + " 중 하나여야 해요.";
    private static final String GROUND_TYPE_MESSAGE =
            "바닥 유형은 " + EnumParser.names(BakjiGroundType.class) + " 중 하나여야 해요.";

    private final SpotRepository spotRepository;
    private final BakjiDetailRepository bakjiDetailRepository;
    private final ParkAreaJudgeService parkAreaJudgeService;
    private final ProtectedAreaEvidenceMapper protectedAreaEvidenceMapper;
    private final BakjiDuplicateMapper bakjiDuplicateMapper;
    private final Clock clock;

    @Transactional
    public BakjiSubmission report(long memberId, BakjiReportCommand command) {
        Instant now = clock.instant();
        String name = requireName(command.name());
        GeoPoint location = toLocation(command.lat(), command.lng());
        requireInServiceArea(location);
        requireValidDescription(command.description());
        BakjiContent content = new BakjiContent(
                command.description(),
                command.hasWater(),
                command.hasToilet(),
                EnumParser.parseNullable(BakjiSignalLevel.class, command.signalLevel(), SIGNAL_LEVEL_MESSAGE),
                EnumParser.parseNullable(BakjiGroundType.class, command.groundType(), GROUND_TYPE_MESSAGE));

        ParkAreaJudgement judgement = parkAreaJudgeService.judge(location);
        Spot spot = spotRepository.save(Spot.bakji(name, location, judgement, now));
        bakjiDetailRepository.save(BakjiDetail.of(spot, memberId, content, now));
        return submissionOf(spot);
    }

    @Transactional
    public BakjiSubmission update(long memberId, long spotId, BakjiUpdateCommand command) {
        Spot spot = loadActiveBakjiBumpingVersionOnDetailChange(spotId, command);
        BakjiDetail detail = loadOwnDetail(spotId, memberId);
        Instant now = clock.instant();
        applySpotChanges(spot, command, now);
        applyDetailChanges(detail, command, now);
        return submissionOf(spot);
    }

    @Transactional
    public void delete(long memberId, long spotId) {
        Spot spot = loadActiveBakji(spotId);
        loadOwnDetail(spotId, memberId);
        spot.delete(clock.instant());
    }

    private Spot loadActiveBakji(long spotId) {
        return spotRepository.findById(spotId).filter(Spot::isActiveBakji).orElseThrow(BusinessException::notFound);
    }

    private Spot loadActiveBakjiBumpingVersionOnDetailChange(long spotId, BakjiUpdateCommand command) {
        if (!changesDetail(command)) {
            return loadActiveBakji(spotId);
        }
        return spotRepository
                .findByIdForVersionIncrement(spotId)
                .filter(Spot::isActiveBakji)
                .orElseThrow(BusinessException::notFound);
    }

    private static boolean changesDetail(BakjiUpdateCommand command) {
        return command.description().present()
                || command.hasWater().present()
                || command.hasToilet().present()
                || command.signalLevel().present()
                || command.groundType().present();
    }

    private BakjiDetail loadOwnDetail(long spotId, long memberId) {
        BakjiDetail detail = bakjiDetailRepository.findById(spotId).orElseThrow(BusinessException::notFound);
        detail.requireReportedBy(memberId);
        return detail;
    }

    private void applySpotChanges(Spot spot, BakjiUpdateCommand command, Instant now) {
        if (command.name().present()) {
            spot.rename(requireName(command.name().value()), now);
        }
        moveIfChanged(spot, command, now);
    }

    private void moveIfChanged(Spot spot, BakjiUpdateCommand command, Instant now) {
        PatchField<Double> lat = command.lat();
        PatchField<Double> lng = command.lng();
        if (lat.present() != lng.present()) {
            throw invalidInput("위도와 경도는 함께 보내 주세요.");
        }
        if (!lat.present()) {
            return;
        }
        if (lat.value() == null || lng.value() == null) {
            throw invalidInput("위도와 경도는 지울 수 없어요.");
        }
        GeoPoint newLocation = toLocation(lat.value(), lng.value());
        if (newLocation.equals(spot.getLocation())) {
            return;
        }
        requireInServiceArea(newLocation);
        spot.moveTo(newLocation, parkAreaJudgeService.judge(newLocation), now);
    }

    private void applyDetailChanges(BakjiDetail detail, BakjiUpdateCommand command, Instant now) {
        if (command.description().present()) {
            requireValidDescription(command.description().value());
            detail.changeDescription(command.description().value(), now);
        }
        if (command.hasWater().present() || command.hasToilet().present()) {
            detail.changeFacilities(
                    facilityOrCurrent(command.hasWater(), detail.hasWater(), "물 유무는"),
                    facilityOrCurrent(command.hasToilet(), detail.hasToilet(), "화장실 유무는"),
                    now);
        }
        if (command.signalLevel().present()) {
            detail.changeSignalLevel(
                    EnumParser.parseNullable(
                            BakjiSignalLevel.class, command.signalLevel().value(), SIGNAL_LEVEL_MESSAGE),
                    now);
        }
        if (command.groundType().present()) {
            detail.changeGroundType(
                    EnumParser.parseNullable(
                            BakjiGroundType.class, command.groundType().value(), GROUND_TYPE_MESSAGE),
                    now);
        }
    }

    private static boolean facilityOrCurrent(PatchField<Boolean> field, boolean current, String topic) {
        if (!field.present()) {
            return current;
        }
        if (field.value() == null) {
            throw invalidInput(topic + " 지울 수 없어요.");
        }
        return field.value();
    }

    private BakjiSubmission submissionOf(Spot spot) {
        boolean warned = spot.isParkWarning();
        SpotParkWarning parkWarning = warned ? warningOf(spot) : SpotParkWarning.notWarned();
        String guide = warned ? ParkWarningTexts.WARNED_GUIDE : ParkWarningTexts.NORMAL_GUIDE;
        return new BakjiSubmission(
                spot.getId(),
                parkWarning,
                guide,
                ParkWarningTexts.bakjiCheckNoticeOf(warned),
                findDuplicateCandidates(spot));
    }

    private SpotParkWarning warningOf(Spot spot) {
        ProtectedAreaEvidenceRow area = spot.getProtectedAreaId() == null
                ? null
                : protectedAreaEvidenceMapper.selectAreaEvidence(spot.getProtectedAreaId());
        if (area == null) {
            return SpotParkWarning.warned(null, null, null);
        }
        return SpotParkWarning.warned(area.name(), area.source(), area.sourceDate());
    }

    private List<BakjiDuplicateCandidate> findDuplicateCandidates(Spot spot) {
        GeoPoint location = spot.getLocation();
        SpotSearchBox box =
                SpotSearchBox.around(location.latitude(), location.longitude(), DUPLICATE_RADIUS_METERS / 1000.0);
        BakjiDuplicateCondition condition = new BakjiDuplicateCondition(
                location.latitude(),
                location.longitude(),
                DUPLICATE_RADIUS_METERS,
                box.swLat(),
                box.swLng(),
                box.neLat(),
                box.neLng(),
                spot.getId(),
                MAX_DUPLICATE_CANDIDATES);
        return bakjiDuplicateMapper.selectDuplicates(condition).stream()
                .map(BakjiCommandService::toCandidate)
                .toList();
    }

    private static BakjiDuplicateCandidate toCandidate(BakjiDuplicateRow row) {
        return new BakjiDuplicateCandidate(row.spotId(), row.name(), (int) Math.round(row.distanceMeters()));
    }

    private static String requireName(String name) {
        if (name == null) {
            throw invalidInput("이름은 지울 수 없어요.");
        }
        if (name.isBlank()) {
            throw invalidInput("이름은 비워 둘 수 없어요.");
        }
        if (name.length() > Spot.NAME_MAX_LENGTH) {
            throw invalidInput("이름은 " + Spot.NAME_MAX_LENGTH + "자 이하여야 해요.");
        }
        return name;
    }

    private static void requireValidDescription(String description) {
        if (description != null && description.length() > BakjiContent.DESCRIPTION_MAX_LENGTH) {
            throw invalidInput("설명은 " + BakjiContent.DESCRIPTION_MAX_LENGTH + "자 이하여야 해요.");
        }
    }

    private static GeoPoint toLocation(double lat, double lng) {
        try {
            return new GeoPoint(lat, lng);
        } catch (IllegalArgumentException e) {
            throw invalidInput(e.getMessage());
        }
    }

    private static void requireInServiceArea(GeoPoint location) {
        if (!WeatherGrid.covers(location)) {
            throw invalidInput("서비스 지역 밖 좌표예요.");
        }
    }

    private static BusinessException invalidInput(String message) {
        return new BusinessException(CommonErrorCode.INVALID_INPUT, message);
    }
}
