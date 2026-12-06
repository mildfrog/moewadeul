package com.moewadeul.content.review.presentation;

import com.moewadeul.common.security.LoginMember;
import com.moewadeul.content.review.application.ReviewImageUploadService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReviewImageController {

    private final ReviewImageUploadService reviewImageUploadService;

    ReviewImageController(ReviewImageUploadService reviewImageUploadService) {
        this.reviewImageUploadService = reviewImageUploadService;
    }

    @Operation(
            summary = "후기 이미지 업로드 URL 발급",
            description = "이메일 인증을 마친 회원이 장소 후기에 붙일 이미지를 올릴 URL을 받는다. 서버는 파일을 받지 않는다. "
                    + "contentType은 image/jpeg, image/png, image/webp 중 하나이고, sizeBytes는 1~5242880(5MB)이다. 어기면 400 INVALID_INPUT이다. "
                    + "201과 함께 imageId, uploadUrl, method(PUT), headers(Content-Type, Content-Length), expiresAt을 준다. "
                    + "화면은 uploadUrl로 파일을 PUT하면서 headers를 그대로 보낸다. 서명에 형식과 크기가 들어 있어서 다르게 올리면 저장소가 거부한다. "
                    + "URL은 10분 동안 쓸 수 있다. 올린 뒤 화면은 PUT이 모두 끝난 이미지마다 업로드 완료 API(/api/reviews/images/{imageId}/uploaded)를 부르고, 그다음 후기 작성·수정 요청의 imageIds에 imageId를 넣는다. 완료 API를 부르지 않은 이미지는 붙일 수 없다. 후기 하나에 3장까지 붙인다. "
                    + "목록 화면용 썸네일을 함께 올리려면 thumbnailSizeBytes(1~262144, 256KB)를 보낸다. 범위를 벗어나면 400 INVALID_INPUT이다. "
                    + "그러면 응답에 thumbnailUpload(uploadUrl, method, headers, expiresAt)가 더 들어 있고, 화면은 브라우저가 만든 JPEG 썸네일을 "
                    + "Content-Type image/jpeg로 그 URL에 PUT한다. 썸네일 크기를 보냈으면 업로드 완료 API가 원본과 썸네일이 모두 올라왔는지 확인한다. "
                    + "후기 목록과 장소 상세의 후기 이미지 url은 썸네일이 있으면 썸네일을, 없으면 원본을 가리킨다. "
                    + "이미지는 받은 지 23시간 안에 후기에 붙여야 하고, 붙이지 않은 이미지는 24시간이 지나면 서버가 지운다. "
                    + "최근 23시간 안에 받고 아직 후기에 붙이지 않은 이미지가 9장이면 429 IMAGE_UPLOAD_LIMITED이고, "
                    + "Retry-After는 그중 가장 오래된 이미지가 23시간을 넘길 때까지 남은 초다.")
    @PostMapping("/api/reviews/images")
    @ResponseStatus(HttpStatus.CREATED)
    ReviewImageUploadResponse issueUpload(
            @AuthenticationPrincipal LoginMember loginMember, @Valid @RequestBody ReviewImageUploadRequest request) {
        return ReviewImageUploadResponse.from(
                reviewImageUploadService.issue(loginMember.memberId(), request.toCommand()));
    }

    @Operation(
            summary = "후기 이미지 업로드 완료 확인",
            description = "업로드 URL로 이미지를 PUT한 뒤(썸네일을 올렸으면 썸네일도) 화면이 부른다. "
                    + "서버는 저장소에 원본과 썸네일이 발급 때 보낸 크기대로 올라왔는지 한 번 확인하고 그 결과를 남긴다. "
                    + "확인되면 204이고, 이미 확인한 이미지를 다시 불러도 저장소를 확인하지 않고 204이다. "
                    + "저장소에 없거나 크기가 다르거나 받은 지 23시간이 지났으면 400이다. "
                    + "없는 이미지이거나 다른 회원이 올린 이미지이면 404 NOT_FOUND이다. "
                    + "저장소가 한도 때문에 요청을 거절하면 IMAGE_STORAGE_UNAVAILABLE이다. "
                    + "후기 작성·수정 요청은 이 확인을 마친 이미지만 받는다.")
    @PostMapping("/api/reviews/images/{imageId}/uploaded")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmUpload(@AuthenticationPrincipal LoginMember loginMember, @PathVariable long imageId) {
        reviewImageUploadService.confirmUpload(loginMember.memberId(), imageId);
    }
}
