package com.moewadeul.spot.bakji.presentation;

import com.moewadeul.spot.bakji.application.BakjiReportCommand;
import com.moewadeul.spot.bakji.domain.BakjiContent;
import com.moewadeul.spot.bakji.domain.BakjiGroundType;
import com.moewadeul.spot.bakji.domain.BakjiSignalLevel;
import com.moewadeul.spot.place.domain.GeoPoint;
import com.moewadeul.spot.place.domain.Spot;
import com.moewadeul.spot.place.domain.WeatherGrid;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@BakjiCreateRequest.InWeatherGrid
record BakjiCreateRequest(
        @NotBlank(message = "이름을 입력해 주세요.") @Size(max = Spot.NAME_MAX_LENGTH, message = "이름은 100자 이하여야 해요.")
        String name,

        @NotNull(message = "위도를 입력해 주세요.")
        @DecimalMin(value = "-90", message = "위도는 -90 이상이어야 해요.")
        @DecimalMax(value = "90", message = "위도는 90 이하여야 해요.")
        Double lat,

        @NotNull(message = "경도를 입력해 주세요.")
        @DecimalMin(value = "-180", message = "경도는 -180 이상이어야 해요.")
        @DecimalMax(value = "180", message = "경도는 180 이하여야 해요.")
        Double lng,

        @Size(max = BakjiContent.DESCRIPTION_MAX_LENGTH, message = "설명은 2000자 이하여야 해요.")
        String description,

        @NotNull(message = "물이 있는지 골라 주세요.") Boolean hasWater,
        @NotNull(message = "화장실이 있는지 골라 주세요.") Boolean hasToilet,

        @Schema(implementation = BakjiSignalLevel.class, description = "통신 상태. 모르면 생략한다.")
        String signalLevel,

        @Schema(implementation = BakjiGroundType.class, description = "바닥 유형. 모르면 생략한다.")
        String groundType) {

    BakjiReportCommand toCommand() {
        return new BakjiReportCommand(name, lat, lng, description, hasWater, hasToilet, signalLevel, groundType);
    }

    @Documented
    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = InWeatherGrid.Validator.class)
    @interface InWeatherGrid {

        String message() default "서비스 지역 밖 좌표예요.";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};

        class Validator implements ConstraintValidator<InWeatherGrid, BakjiCreateRequest> {

            private static final double MAX_ABS_LATITUDE = 90;
            private static final double MAX_ABS_LONGITUDE = 180;

            @Override
            public boolean isValid(BakjiCreateRequest request, ConstraintValidatorContext context) {
                if (request == null || request.lat() == null || request.lng() == null) {
                    return true;
                }
                if (!Double.isFinite(request.lat())
                        || !Double.isFinite(request.lng())
                        || Math.abs(request.lat()) > MAX_ABS_LATITUDE
                        || Math.abs(request.lng()) > MAX_ABS_LONGITUDE) {
                    return true;
                }
                if (WeatherGrid.covers(new GeoPoint(request.lat(), request.lng()))) {
                    return true;
                }
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                        .addPropertyNode("lat")
                        .addConstraintViolation();
                context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                        .addPropertyNode("lng")
                        .addConstraintViolation();
                return false;
            }
        }
    }
}
