package com.moewadeul.publicdata.gocamping.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

import com.moewadeul.publicdata.gocamping.domain.GoCampingRecord;
import com.moewadeul.spot.publicspot.application.PublicSpotCommand;
import com.moewadeul.spot.publicspot.domain.PublicSpotOperatingStatus;
import com.moewadeul.spot.publicspot.domain.PublicSpotSetting;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GoCampingRecordConverterTest {

    @Test
    @DisplayName("[F-06] 고캠핑 항목을 mapY는 위도, mapX는 경도로 읽어 장소 적재 명령으로 바꾼다")
    void convertsItemToCommandWithMapYAsLatitude() {
        // given
        GoCampingRecord item = gangbyeonSari("", "127.190085215523", "35.4952105728394");

        // when
        PublicSpotCommand command = GoCampingRecordConverter.convert(item).orElseThrow();

        // then
        assertThat(command.externalId()).isEqualTo("146");
        assertThat(command.name()).isEqualTo("강변사리 캠핑장");
        assertThat(command.latitude()).isEqualTo(35.4952105728394);
        assertThat(command.longitude()).isEqualTo(127.190085215523);
        assertThat(command.address()).isEqualTo("전북특별자치도 임실군 덕치면 강동로 865-20");
        assertThat(command.category()).isEqualTo("일반야영장");
        assertThat(command.phone()).isEqualTo("063-642-5351");
        assertThat(command.homepage()).isEqualTo("http://www.gang42.com");
    }

    @Test
    @DisplayName("[F-06] 상세 주소가 있으면 기본 주소 뒤에 공백 하나를 두고 붙인다")
    void joinsDetailAddressWithSingleSpace() {
        // given
        GoCampingRecord item = gangbyeonSari(" 2층 관리동 ", "127.190085215523", "35.4952105728394");

        // when
        PublicSpotCommand command = GoCampingRecordConverter.convert(item).orElseThrow();

        // then
        assertThat(command.address()).isEqualTo("전북특별자치도 임실군 덕치면 강동로 865-20 2층 관리동");
    }

    @Test
    @DisplayName("[F-06] 값이 비어 있는 원천 필드는 null로 바꾸고, 시설 정보에는 값이 있는 항목만 원천 이름 그대로 담는다")
    void convertsBlankValuesToNullAndKeepsOnlyFilledFacilities() {
        // given
        GoCampingRecord item = new GoCampingRecord(
                "2329",
                "옥화자연휴양림 국민여가오토캠핑장",
                "충청북도 청주시 상당구 미원면 운암옥화길 140 ",
                "",
                "127.694371568372",
                "36.5989501183999",
                "자동차야영장",
                "",
                " ",
                "0",
                "0",
                "0",
                "",
                "전기,물놀이장,놀이터",
                "",
                "",
                null,
                "불가능",
                "A",
                "운영",
                "",
                "",
                "",
                "");

        // when
        PublicSpotCommand command = GoCampingRecordConverter.convert(item).orElseThrow();

        // then
        assertThat(command.address()).isEqualTo("충청북도 청주시 상당구 미원면 운암옥화길 140");
        assertThat(command.phone()).isNull();
        assertThat(command.homepage()).isNull();
        assertThat(command.facilities())
                .containsExactly(
                        entry("toiletCo", "0"),
                        entry("swrmCo", "0"),
                        entry("wtrplCo", "0"),
                        entry("sbrsCl", "전기,물놀이장,놀이터"),
                        entry("animalCmgCl", "불가능"));
    }

    @Test
    @DisplayName("[F-31] 쉼표로 구분한 입지를 각각 입지 값으로 바꾼다")
    void convertsCommaSeparatedSettings() {
        // when
        PublicSpotCommand command = convertWithSettings("산,숲,계곡");

        // then
        assertThat(command.settings())
                .containsExactlyInAnyOrder(
                        PublicSpotSetting.MOUNTAIN, PublicSpotSetting.FOREST, PublicSpotSetting.VALLEY);
    }

    @Test
    @DisplayName("[F-31] 입지 값 앞뒤 공백은 지우고, 비어 있거나 없는 입지는 빈 집합으로 둔다")
    void stripsSettingWhitespaceAndTreatsBlankAsEmpty() {
        // when, then
        assertThat(convertWithSettings(" 산 , 강 ").settings())
                .containsExactlyInAnyOrder(PublicSpotSetting.MOUNTAIN, PublicSpotSetting.RIVER);
        assertThat(convertWithSettings("").settings()).isEmpty();
        assertThat(convertWithSettings(null).settings()).isEmpty();
    }

    @Test
    @DisplayName("[F-31] 모르는 입지는 버리고 아는 입지만 남긴다")
    void discardsUnknownSetting() {
        // when
        PublicSpotCommand command = convertWithSettings("산,바다");

        // then
        assertThat(command.settings()).containsExactly(PublicSpotSetting.MOUNTAIN);
    }

    @Test
    @DisplayName("[F-31] 같은 입지가 여러 번 와도 한 번만 담는다")
    void keepsDuplicateSettingOnce() {
        // when
        PublicSpotCommand command = convertWithSettings("산,산");

        // then
        assertThat(command.settings()).containsExactly(PublicSpotSetting.MOUNTAIN);
    }

    @Test
    @DisplayName("[F-06] 좌표를 숫자로 읽을 수 없거나 비어 있으면 그 항목을 건너뛴다")
    void skipsItemWithUnparseableCoordinate() {
        // when, then
        assertThat(GoCampingRecordConverter.convert(gangbyeonSari("", "127.19x", "35.4952105728394")))
                .isEmpty();
        assertThat(GoCampingRecordConverter.convert(gangbyeonSari("", "127.190085215523", "")))
                .isEmpty();
        assertThat(GoCampingRecordConverter.convert(gangbyeonSari("", null, "35.4952105728394")))
                .isEmpty();
    }

    @Test
    @DisplayName("[F-06] 운영 상태는 운영, 휴장, 폐업을 각각 OPERATING, TEMPORARILY_CLOSED, PERMANENTLY_CLOSED로 읽는다")
    void mapsOperatingStatus() {
        // when, then
        assertThat(convertWith(" 운영 ", "", "").operatingStatus()).isEqualTo(PublicSpotOperatingStatus.OPERATING);
        assertThat(convertWith("휴장", "", "").operatingStatus()).isEqualTo(PublicSpotOperatingStatus.TEMPORARILY_CLOSED);
        assertThat(convertWith("폐업", "", "").operatingStatus()).isEqualTo(PublicSpotOperatingStatus.PERMANENTLY_CLOSED);
    }

    @Test
    @DisplayName("[F-06] 운영 상태가 비었거나 모르는 값이면 null로 두고 항목은 그대로 적재한다")
    void leavesOperatingStatusNullWhenBlankOrUnknown() {
        // when, then
        assertThat(convertWith("", "", "").operatingStatus()).isNull();
        assertThat(convertWith(null, "", "").operatingStatus()).isNull();
        assertThat(convertWith("  ", "", "").operatingStatus()).isNull();
        assertThat(convertWith("공사중", "", "").operatingStatus()).isNull();
    }

    @Test
    @DisplayName("[F-06] 휴장 시작일과 종료일은 yyyy-MM-dd로 읽고, 앞뒤 공백은 지운다")
    void parsesClosedDates() {
        // when
        PublicSpotCommand command = convertWith("휴장", " 2026-11-16 ", "2027-03-15");

        // then
        assertThat(command.closedFrom()).isEqualTo(LocalDate.of(2026, 11, 16));
        assertThat(command.closedUntil()).isEqualTo(LocalDate.of(2027, 3, 15));
    }

    @Test
    @DisplayName("[F-06] 휴장 기간이 비었거나 날짜로 읽을 수 없으면 null로 두고 항목은 그대로 적재한다")
    void leavesClosedDatesNullWhenBlankOrUnparseable() {
        // when
        PublicSpotCommand blank = convertWith("운영", "", null);
        PublicSpotCommand garbage = convertWith("휴장", "2026/11/16", "내년 봄");

        // then
        assertThat(blank.closedFrom()).isNull();
        assertThat(blank.closedUntil()).isNull();
        assertThat(garbage.closedFrom()).isNull();
        assertThat(garbage.closedUntil()).isNull();
    }

    @Test
    @DisplayName("[F-06] 원천 수정일(modifiedtime)은 yyyy-MM-dd로 읽어 기준일로 쓰고, 앞뒤 공백은 지운다")
    void parsesModifiedTimeAsSourceDate() {
        // when
        PublicSpotCommand command = convertWithModifiedTime(" 2026-10-02 ");

        // then
        assertThat(command.sourceDate()).isEqualTo(LocalDate.of(2026, 10, 2));
    }

    @Test
    @DisplayName("[F-06] 원천 수정일이 비었거나 응답에 없거나 날짜로 읽을 수 없으면 기준일을 null로 두고 항목은 그대로 적재한다")
    void leavesSourceDateNullWhenModifiedTimeIsBlankMissingOrUnparseable() {
        assertThat(convertWithModifiedTime("").sourceDate()).isNull();
        assertThat(convertWithModifiedTime(null).sourceDate()).isNull();
        assertThat(convertWithModifiedTime("2026/10/02").sourceDate()).isNull();
        assertThat(convertWithModifiedTime("어제").sourceDate()).isNull();
    }

    @Test
    @DisplayName("[F-06] 동기화 상태가 D인 항목만 삭제된 항목으로 본다")
    void treatsOnlySyncStatusDAsRemoved() {
        // when, then
        assertThat(GoCampingRecordConverter.isRemoved(withSyncStatus("D"))).isTrue();
        assertThat(GoCampingRecordConverter.isRemoved(withSyncStatus(" D "))).isTrue();
        assertThat(GoCampingRecordConverter.isRemoved(withSyncStatus("A"))).isFalse();
        assertThat(GoCampingRecordConverter.isRemoved(withSyncStatus("U"))).isFalse();
        assertThat(GoCampingRecordConverter.isRemoved(withSyncStatus(""))).isFalse();
        assertThat(GoCampingRecordConverter.isRemoved(withSyncStatus(null))).isFalse();
        assertThat(GoCampingRecordConverter.isRemoved(withSyncStatus("d"))).isFalse();
    }

    private static PublicSpotCommand convertWith(String manageSttus, String hvofBgnde, String hvofEnddle) {
        return GoCampingRecordConverter.convert(gangbyeonSari(
                        "",
                        "127.190085215523",
                        "35.4952105728394",
                        "U",
                        manageSttus,
                        hvofBgnde,
                        hvofEnddle,
                        "2026-10-02",
                        ""))
                .orElseThrow();
    }

    private static PublicSpotCommand convertWithSettings(String lctCl) {
        return GoCampingRecordConverter.convert(gangbyeonSari(
                        "", "127.190085215523", "35.4952105728394", "U", "운영", "", "", "2026-10-02", lctCl))
                .orElseThrow();
    }

    private static PublicSpotCommand convertWithModifiedTime(String modifiedtime) {
        return GoCampingRecordConverter.convert(
                        gangbyeonSari("", "127.190085215523", "35.4952105728394", "U", "운영", "", "", modifiedtime, ""))
                .orElseThrow();
    }

    private static GoCampingRecord withSyncStatus(String syncStatus) {
        return gangbyeonSari("", "127.190085215523", "35.4952105728394", syncStatus, "운영", "", "", "2026-10-02", "");
    }

    private static GoCampingRecord gangbyeonSari(String addr2, String mapX, String mapY) {
        return gangbyeonSari(addr2, mapX, mapY, "A", "운영", "", "", "2026-10-02", "");
    }

    private static GoCampingRecord gangbyeonSari(
            String addr2,
            String mapX,
            String mapY,
            String syncStatus,
            String manageSttus,
            String hvofBgnde,
            String hvofEnddle,
            String modifiedtime,
            String lctCl) {
        return new GoCampingRecord(
                "146",
                "강변사리 캠핑장",
                "전북특별자치도 임실군 덕치면 강동로 865-20",
                addr2,
                mapX,
                mapY,
                "일반야영장",
                "063-642-5351",
                "http://www.gang42.com",
                "1",
                "1",
                "1",
                "개별",
                "전기,장작판매,온수,물놀이장,놀이터,운동장,운동시설",
                "",
                "계곡 물놀이,청소년체험시설",
                "",
                "불가능",
                syncStatus,
                manageSttus,
                hvofBgnde,
                hvofEnddle,
                modifiedtime,
                lctCl);
    }
}
