package com.moewadeul.content.memory.presentation;

import com.moewadeul.content.memory.application.MemoryWriteCommand;
import com.moewadeul.content.memory.domain.MemoryDetails;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

record MemoryCreateRequest(
        @NotNull(message = "위도를 입력해 주세요.")
        @DecimalMin(value = "-90", message = "위도는 -90 이상이어야 해요.")
        @DecimalMax(value = "90", message = "위도는 90 이하여야 해요.")
        Double lat,

        @NotNull(message = "경도를 입력해 주세요.")
        @DecimalMin(value = "-180", message = "경도는 -180 이상이어야 해요.")
        @DecimalMax(value = "180", message = "경도는 180 이하여야 해요.")
        Double lng,

        @Schema(description = "방문일(한국 날짜). 오늘보다 뒤일 수 없다.", example = "2026-10-05") @NotNull(message = "다녀온 날을 골라 주세요.")
        LocalDate visitedDate,

        @NotNull(message = "박 수를 입력해 주세요.")
        @Min(value = MemoryDetails.MIN_NIGHTS, message = "박 수는 0 이상이어야 해요.")
        @Max(value = MemoryDetails.MAX_NIGHTS, message = "박 수는 30 이하여야 해요.")
        Integer nights,

        @Schema(description = "글(선택). 보내면 공백뿐일 수 없다.")
        @Size(max = MemoryDetails.CONTENT_MAX_LENGTH, message = "글은 2000자 이하여야 해요.")
        String content,

        @Schema(
                description = "공개 범위. PRIVATE(기본) 또는 PUBLIC",
                allowableValues = {"PRIVATE", "PUBLIC"})
        @Pattern(regexp = "PRIVATE|PUBLIC", message = "공개 범위는 나만 보기나 공개여야 해요.")
        String visibility,

        @Schema(description = "연결할 장소 ID(선택). 지도에 보이는 장소여야 한다.")
        Long spotId,

        @Schema(description = "붙일 사진 ID. 최대 10개이고 배열 순서가 기록 안 순서다. 없으면 사진 없이 쓴다.")
        List<@NotNull(message = "사진 ID는 비워 둘 수 없어요.") Long> imageIds) {

    MemoryWriteCommand toCommand() {
        return new MemoryWriteCommand(spotId, lat, lng, visitedDate, nights, content, visibility, imageIds);
    }
}
