package com.moewadeul.content.post.presentation;

import static com.moewadeul.common.testsupport.TestCsrf.csrf;
import static com.moewadeul.content.post.application.CommunityApiFixture.POSTS;
import static com.moewadeul.content.post.application.CommunityApiFixture.postIdOf;
import static org.assertj.core.api.Assertions.assertThat;

import com.moewadeul.common.testsupport.IntegrationTest;
import com.moewadeul.common.testsupport.MemberRepositoryFixture;
import com.moewadeul.common.testsupport.TestImageStorage;
import com.moewadeul.content.post.application.CommunityApiFixture;
import com.moewadeul.content.post.domain.CommunityImage;
import com.moewadeul.member.account.domain.Member;
import com.moewadeul.member.verification.application.EmailVerificationFixture;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
@AutoConfigureMockMvc
class CommunityImageApiIntegrationTest {

    private static final String IMAGES = "/api/community/images";
    private static final long SIZE = 2483011L;
    private static final long THUMBNAIL_SIZE = 48000L;
    private static final String UNUSABLE = "붙일 수 없는 이미지가 있어요.";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepositoryFixture memberRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailVerificationFixture emailVerificationIssuer;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TestImageStorage storage;

    @Autowired
    private MeterRegistry meterRegistry;

    private CommunityApiFixture fixture;
    private Member author;
    private Cookie session;

    @BeforeEach
    void setUp() {
        fixture = new CommunityApiFixture(mvc, memberRepository, passwordEncoder, emailVerificationIssuer, jdbc);
        author = fixture.saveMember("새벽능선");
        session = fixture.verifiedSession(author);
    }

    @Test
    @DisplayName("인증 회원이 업로드 URL을 받으면 201과 PUT 방식, 서명 헤더를 응답하고 글에 붙지 않은 이미지 행을 만든다")
    void issueUploadUrl() {
        // when
        MvcTestResult result = fixture.send(
                mvc.post().uri(IMAGES), session, "{\"contentType\":\"image/png\",\"sizeBytes\":" + SIZE + "}");

        // then
        assertThat(result).hasStatus(HttpStatus.CREATED);
        long imageId = idOf(result);
        assertThat(result).bodyJson().extractingPath("$.method").isEqualTo("PUT");
        assertThat(result).bodyJson().extractingPath("$.headers.Content-Type").isEqualTo("image/png");
        assertThat(result).bodyJson().extractingPath("$.headers.Content-Length").isEqualTo(String.valueOf(SIZE));
        assertThat(result).bodyJson().extractingPath("$.uploadUrl").asString().contains(keyOf(imageId));
        assertThat(keyOf(imageId)).matches("community/" + author.getId() + "/[0-9a-f-]{36}\\.png");
        assertThat(postIdOfImage(imageId)).isNull();
        assertThat(jdbc.queryForObject("SELECT member_id FROM community_image WHERE id = ?", Long.class, imageId))
                .isEqualTo(author.getId());
        assertThat(result).bodyJson().doesNotHavePath("$.thumbnailUpload");
        assertThat(thumbnailKeyOf(imageId)).isNull();
    }

    @Test
    @DisplayName("썸네일 크기를 보내면 같은 UUID에 _thumb.jpg를 붙인 키로 JPEG 썸네일 업로드 URL을 더 응답한다")
    void issueUploadUrlWithThumbnail() {
        // when
        MvcTestResult result = fixture.send(
                mvc.post().uri(IMAGES),
                session,
                "{\"contentType\":\"image/png\",\"sizeBytes\":%d,\"thumbnailSizeBytes\":%d}"
                        .formatted(SIZE, THUMBNAIL_SIZE));

        // then
        assertThat(result).hasStatus(HttpStatus.CREATED);
        long imageId = idOf(result);
        String key = keyOf(imageId);
        assertThat(thumbnailKeyOf(imageId)).isEqualTo(key.substring(0, key.length() - ".png".length()) + "_thumb.jpg");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.thumbnailUpload.uploadUrl")
                .isEqualTo("https://upload.test.invalid/" + thumbnailKeyOf(imageId) + "?signed=1");
        assertThat(result).bodyJson().extractingPath("$.thumbnailUpload.method").isEqualTo("PUT");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.thumbnailUpload.headers.Content-Type")
                .isEqualTo("image/jpeg");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.thumbnailUpload.headers.Content-Length")
                .isEqualTo(String.valueOf(THUMBNAIL_SIZE));
    }

    @Test
    @DisplayName("썸네일 URL도 받은 이미지는 썸네일이 올라오지 않았거나 크기가 다르면 확인이 400 imageId 오류이고, 둘 다 올라오면 확인되어 붙는다")
    void confirmRequiresUploadedThumbnail() {
        // given
        long missingThumbnail = issueImageWithThumbnail(session);
        storage.markUploaded(keyOf(missingThumbnail), SIZE);
        long wrongThumbnail = issueImageWithThumbnail(session);
        storage.markUploaded(keyOf(wrongThumbnail), SIZE);
        storage.markUploaded(thumbnailKeyOf(wrongThumbnail), THUMBNAIL_SIZE + 1);
        long complete = issueImageWithThumbnail(session);
        storage.markUploaded(keyOf(complete), SIZE);
        storage.markUploaded(thumbnailKeyOf(complete), THUMBNAIL_SIZE);

        // when
        MvcTestResult missing = confirm(session, missingThumbnail);
        MvcTestResult different = confirm(session, wrongThumbnail);
        MvcTestResult confirmed = confirm(session, complete);

        // then
        assertImageIdRejected(missing);
        assertImageIdRejected(different);
        assertThat(confirmed).hasStatus(HttpStatus.NO_CONTENT);
        assertImageIdsRejected(writePost(session, List.of(missingThumbnail)), UNUSABLE);
        assertImageIdsRejected(writePost(session, List.of(wrongThumbnail)), UNUSABLE);
        assertThat(writePost(session, List.of(complete))).hasStatus(HttpStatus.CREATED);
    }

    @Test
    @DisplayName("목록 thumbnailUrl은 첫 이미지에 썸네일이 있으면 썸네일 키를, 없으면 원본 키를 서명하고, 상세 images는 원본을 준다")
    void listSignsThumbnailKeyWithOriginalFallback() {
        // given
        long withThumbnail = uploadedImageWithThumbnail(session);
        long plain = uploadedImage(session, SIZE);
        long plainFirst = uploadedImage(session, SIZE);
        long postWithThumbnail = postIdOf(writePost(session, List.of(withThumbnail, plain)));
        long postWithoutThumbnail = postIdOf(writePost(session, List.of(plainFirst)));

        // when
        MvcTestResult list = mvc.get().uri(POSTS).exchange();
        MvcTestResult detail = mvc.get().uri(POSTS + "/" + postWithThumbnail).exchange();

        // then
        assertThat(list).bodyJson().extractingPath("$.content[0].postId").isEqualTo((int) postWithoutThumbnail);
        assertThat(list).bodyJson().extractingPath("$.content[0].thumbnailUrl").isEqualTo(viewUrl(keyOf(plainFirst)));
        assertThat(list).bodyJson().extractingPath("$.content[1].postId").isEqualTo((int) postWithThumbnail);
        assertThat(list)
                .bodyJson()
                .extractingPath("$.content[1].thumbnailUrl")
                .isEqualTo(viewUrl(thumbnailKeyOf(withThumbnail)));
        assertThat(detail).bodyJson().extractingPath("$.images[0].url").isEqualTo(viewUrl(keyOf(withThumbnail)));
    }

    @Test
    @DisplayName("로그인하지 않으면 401, 이메일 인증 전이면 403, 허용하지 않는 형식이면 400이고 이미지 행이 생기지 않는다")
    void issueUploadUrlRequiresVerifiedMemberAndValidBody() {
        // given
        Cookie unverified = fixture.loginOnly(fixture.saveMember("미인증"));
        String body = "{\"contentType\":\"image/jpeg\",\"sizeBytes\":1000}";

        // when
        MvcTestResult anonymous = mvc.post()
                .uri(IMAGES)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
                .exchange();
        MvcTestResult notVerified = fixture.send(mvc.post().uri(IMAGES), unverified, body);
        MvcTestResult gif =
                fixture.send(mvc.post().uri(IMAGES), session, "{\"contentType\":\"image/gif\",\"sizeBytes\":1000}");

        // then
        assertThat(anonymous).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(notVerified).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(gif).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(imageRowCount()).isZero();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
                    {"contentType":"image/gif","sizeBytes":1000}                                 | contentType
                    {"contentType":"IMAGE/JPEG","sizeBytes":1000}                                | contentType
                    {"contentType":"image/png","sizeBytes":0}                                    | sizeBytes
                    {"contentType":"image/png","sizeBytes":-1}                                   | sizeBytes
                    {"contentType":"image/png","sizeBytes":5242881}                              | sizeBytes
                    {"contentType":"image/png","sizeBytes":1000,"thumbnailSizeBytes":0}          | thumbnailSizeBytes
                    {"contentType":"image/png","sizeBytes":1000,"thumbnailSizeBytes":-1}         | thumbnailSizeBytes
                    {"contentType":"image/png","sizeBytes":1000,"thumbnailSizeBytes":262145}     | thumbnailSizeBytes
                    """)
    @DisplayName("허용하지 않는 형식이거나 크기와 썸네일 크기가 한도 밖이면 400 INVALID_INPUT과 해당 필드 오류이고 이미지 행이 생기지 않는다")
    void issueUploadUrlRejectsUnsupportedTypeAndOutOfRangeSizes(String body, String field) {
        // when
        MvcTestResult result = fixture.send(mvc.post().uri(IMAGES), session, body);

        // then
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result).bodyJson().extractingPath("$.fieldErrors[0].field").isEqualTo(field);
        assertThat(imageRowCount()).isZero();
    }

    @Test
    @DisplayName("23시간 안에 발급해 글에 붙지 않은 이미지가 15장이면 다음 발급은 429 IMAGE_UPLOAD_LIMITED와 Retry-After이고 이미지 행이 생기지 않는다")
    void issueUploadUrlOverUnattachedLimitIsRejected() {
        // given
        for (int i = 0; i < CommunityImage.KIND.maxUnattachedPerMember(); i++) {
            issueImage(session, SIZE);
        }

        // when
        MvcTestResult limited = fixture.send(
                mvc.post().uri(IMAGES), session, "{\"contentType\":\"image/jpeg\",\"sizeBytes\":" + SIZE + "}");

        // then
        assertThat(limited).hasStatus(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(limited).bodyJson().extractingPath("$.code").isEqualTo("IMAGE_UPLOAD_LIMITED");
        assertThat(limited.getResponse().getHeader(HttpHeaders.RETRY_AFTER))
                .isEqualTo(String.valueOf(Duration.ofHours(23).toSeconds()));
        assertThat(imageRowCount()).isEqualTo(CommunityImage.KIND.maxUnattachedPerMember());
    }

    @Test
    @DisplayName("이미지 2장을 붙여 글을 쓰면 상세에 글 안 순서대로 URL이 나오고, 목록에는 첫 이미지 thumbnailUrl과 imageCount가 나온다")
    void createPostWithImages() {
        // given
        long first = uploadedImage(session, SIZE);
        long second = uploadedImage(session, 1000L);

        // when
        MvcTestResult created = writePost(session, List.of(second, first));
        long postId = postIdOf(created);
        MvcTestResult detail = mvc.get().uri(POSTS + "/" + postId).exchange();
        MvcTestResult list = mvc.get().uri(POSTS).exchange();

        // then
        assertThat(created).hasStatus(HttpStatus.CREATED);
        assertThat(detail).hasStatus(HttpStatus.OK);
        assertThat(detail).bodyJson().extractingPath("$.images").asList().hasSize(2);
        assertThat(detail).bodyJson().extractingPath("$.images[0].imageId").isEqualTo((int) second);
        assertThat(detail).bodyJson().extractingPath("$.images[1].imageId").isEqualTo((int) first);
        assertThat(detail)
                .bodyJson()
                .extractingPath("$.images[0].url")
                .asString()
                .startsWith("https://view.test.invalid/" + keyOf(second));
        assertThat(detail).bodyJson().doesNotHavePath("$.thumbnailUrl");
        assertThat(list).bodyJson().extractingPath("$.content[0].imageCount").isEqualTo(2);
        assertThat(list)
                .bodyJson()
                .extractingPath("$.content[0].thumbnailUrl")
                .asString()
                .startsWith("https://view.test.invalid/" + keyOf(second));
        assertThat(postIdOfImage(first)).isEqualTo(postId);
        assertThat(orderOfImage(second)).isZero();
        assertThat(orderOfImage(first)).isEqualTo(1);
    }

    @Test
    @DisplayName("이미지가 없는 글의 목록 항목은 imageCount가 0이고 thumbnailUrl 필드가 없으며, 비로그인 목록 조회도 된다")
    void postWithoutImagesHasNoThumbnail() {
        // given
        fixture.writePost(session, "제목", "본문", null);

        // when
        MvcTestResult list = mvc.get().uri(POSTS).exchange();

        // then
        assertThat(list).hasStatus(HttpStatus.OK);
        assertThat(list).bodyJson().extractingPath("$.content[0].imageCount").isEqualTo(0);
        assertThat(list).bodyJson().doesNotHavePath("$.content[0].thumbnailUrl");
    }

    @Test
    @DisplayName("저장소에 올라오지 않았거나 올린 크기가 서명한 크기와 다른 이미지는 확인이 400 imageId 오류이고, 확인 없이 붙이면 400 imageIds 오류이며 글도 저장하지 않는다")
    void rejectsNotUploadedOrDifferentSize() {
        // given
        long notUploaded = issueImage(session, SIZE);
        long wrongSize = issueImage(session, SIZE);
        storage.markUploaded(keyOf(wrongSize), SIZE + 1);

        // when
        MvcTestResult missingConfirm = confirm(session, notUploaded);
        MvcTestResult differentConfirm = confirm(session, wrongSize);
        MvcTestResult missing = writePost(session, List.of(notUploaded));
        MvcTestResult different = writePost(session, List.of(wrongSize));

        // then
        assertImageIdRejected(missingConfirm);
        assertImageIdRejected(differentConfirm);
        assertImageIdsRejected(missing, UNUSABLE);
        assertImageIdsRejected(different, UNUSABLE);
        assertThat(fixture.postCount()).isZero();
    }

    @Test
    @DisplayName("업로드 확인 없이 붙이면 저장소에 올라와 있어도 400 imageIds 오류다")
    void attachBeforeConfirmIsRejected() {
        // given
        long imageId = issueImage(session, SIZE);
        storage.markUploaded(keyOf(imageId), SIZE);

        // when
        MvcTestResult result = writePost(session, List.of(imageId));

        // then
        assertImageIdsRejected(result, UNUSABLE);
        assertThat(fixture.postCount()).isZero();
    }

    @Test
    @DisplayName("확인을 마친 이미지를 붙이는 요청은 저장소를 한 번도 부르지 않는다")
    void attachMakesNoStorageCall() {
        // given
        long imageId = uploadedImage(session, SIZE);
        storage.reset();

        // when
        MvcTestResult result = writePost(session, List.of(imageId));

        // then
        assertThat(result).hasStatus(HttpStatus.CREATED);
        assertThat(storage.sizeCheckCalls()).isZero();
    }

    @Test
    @DisplayName("이미 확인한 이미지를 다시 확인하면 저장소를 부르지 않고 204다")
    void secondConfirmMakesNoStorageCall() {
        // given
        long imageId = uploadedImage(session, SIZE);
        int callsAfterFirst = storage.sizeCheckCalls();

        // when
        MvcTestResult again = confirm(session, imageId);

        // then
        assertThat(again).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(storage.sizeCheckCalls()).isEqualTo(callsAfterFirst);
    }

    @Test
    @DisplayName("다른 회원이 올린 이미지나 없는 이미지를 확인하면 404다")
    void confirmOthersOrMissingImageIsNotFound() {
        // given
        Cookie other = fixture.verifiedSession(fixture.saveMember("다른사람"));
        long othersImage = issueImage(other, SIZE);
        storage.markUploaded(keyOf(othersImage), SIZE);

        // when
        MvcTestResult others = confirm(session, othersImage);
        MvcTestResult missing = confirm(session, 999_999L);

        // then
        assertThat(others).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(missing).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(writePost(other, List.of(othersImage))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("확인할 때 저장소가 동시 호출 한도에 닿으면 503 IMAGE_STORAGE_UNAVAILABLE이고, 거부한 수를 지표에 남기고 이미지는 확인되지 않는다")
    void storageCheckRejectedAtConcurrencyLimit() {
        // given
        long imageId = issueImage(session, SIZE);
        storage.markUploaded(keyOf(imageId), SIZE);
        double rejectedBefore = s3Rejected();
        storage.rejectSizeChecks();

        // when
        MvcTestResult result = confirm(session, imageId);

        // then
        assertThat(result).hasStatus(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("IMAGE_STORAGE_UNAVAILABLE");
        assertThat(s3Rejected() - rejectedBefore).isEqualTo(1.0);
        assertThat(jdbc.queryForObject(
                        "SELECT upload_confirmed FROM community_image WHERE id = ?", Boolean.class, imageId))
                .isFalse();
    }

    private double s3Rejected() {
        Counter counter = meterRegistry
                .find("moewadeul.external.api.rejected")
                .tag("api", "s3")
                .counter();
        return counter == null ? 0 : counter.count();
    }

    @Test
    @DisplayName("이미지 6장을 붙이거나 같은 ID를 겹쳐 보내면 400 INVALID_INPUT과 imageIds 필드 오류다")
    void rejectsTooManyAndDuplicates() {
        // given
        List<Long> six = LongStream.range(0, 6)
                .mapToObj(i -> uploadedImage(session, 1000L))
                .collect(Collectors.toList());
        long one = six.get(0);

        // when
        MvcTestResult tooMany = writePost(session, six);
        MvcTestResult duplicated = writePost(session, List.of(one, one));

        // then
        assertImageIdsRejected(tooMany, "이미지는 5장까지 붙일 수 있어요.");
        assertImageIdsRejected(duplicated, "같은 이미지를 두 번 붙일 수 없어요.");
        assertThat(fixture.postCount()).isZero();
    }

    @Test
    @DisplayName("5장은 붙일 수 있다")
    void acceptsFiveImages() {
        // given
        List<Long> five = LongStream.range(0, 5)
                .mapToObj(i -> uploadedImage(session, 1000L))
                .collect(Collectors.toList());

        // when
        MvcTestResult created = writePost(session, five);

        // then
        assertThat(created).hasStatus(HttpStatus.CREATED);
    }

    @Test
    @DisplayName("다른 회원이 올린 이미지나 없는 이미지를 붙이면 400 INVALID_INPUT이고 그 이미지는 글에 붙지 않는다")
    void rejectsOthersAndMissingImages() {
        // given
        Cookie other = fixture.verifiedSession(fixture.saveMember("다른회원"));
        long othersImage = uploadedImage(other, SIZE);

        // when
        MvcTestResult stolen = writePost(session, List.of(othersImage));
        MvcTestResult missing = writePost(session, List.of(999_999L));

        // then
        assertImageIdsRejected(stolen, UNUSABLE);
        assertImageIdsRejected(missing, UNUSABLE);
        assertThat(postIdOfImage(othersImage)).isNull();
    }

    @Test
    @DisplayName("이미 다른 글에 붙은 이미지를 붙이면 400 INVALID_INPUT이고 원래 글에 붙은 채 남는다")
    void rejectsImageAttachedToAnotherPost() {
        // given
        long image = uploadedImage(session, SIZE);
        long firstPost = postIdOf(writePost(session, List.of(image)));

        // when
        MvcTestResult second = writePost(session, List.of(image));

        // then
        assertImageIdsRejected(second, UNUSABLE);
        assertThat(postIdOfImage(image)).isEqualTo(firstPost);
        assertThat(fixture.postCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("글을 고치면서 imageIds로 이미지를 통째로 바꾸면 빠진 이미지는 post_id와 순서가 NULL이 되고 새 순서로 응답한다")
    void reviseReplacesImages() {
        // given
        long kept = uploadedImage(session, SIZE);
        long removed = uploadedImage(session, SIZE);
        long added = uploadedImage(session, SIZE);
        long postId = postIdOf(writePost(session, List.of(kept, removed)));

        // when
        MvcTestResult revised = patch(session, postId, "{\"imageIds\":[" + added + "," + kept + "]}");

        // then
        assertThat(revised).hasStatus(HttpStatus.OK);
        assertThat(revised).bodyJson().extractingPath("$.images[0].imageId").isEqualTo((int) added);
        assertThat(revised).bodyJson().extractingPath("$.images[1].imageId").isEqualTo((int) kept);
        assertThat(revised).bodyJson().extractingPath("$.images").asList().hasSize(2);
        assertThat(postIdOfImage(removed)).isNull();
        assertThat(orderOfImage(removed)).isNull();
        assertThat(postIdOfImage(added)).isEqualTo(postId);
        assertThat(orderOfImage(kept)).isEqualTo(1);
    }

    @Test
    @DisplayName("수정에서 imageIds를 빈 배열로 보내면 이미지를 모두 떼고, 보내지 않으면 이미지를 그대로 둔다")
    void reviseWithEmptyListDetachesAndAbsentKeeps() {
        // given
        long image = uploadedImage(session, SIZE);
        long postId = postIdOf(writePost(session, List.of(image)));

        // when
        MvcTestResult titleOnly = patch(session, postId, "{\"title\":\"새 제목\"}");
        MvcTestResult cleared = patch(session, postId, "{\"imageIds\":[]}");

        // then
        assertThat(titleOnly).bodyJson().extractingPath("$.images").asList().hasSize(1);
        assertThat(cleared).hasStatus(HttpStatus.OK);
        assertThat(cleared).bodyJson().extractingPath("$.images").asList().isEmpty();
        assertThat(postIdOfImage(image)).isNull();
    }

    @Test
    @DisplayName("수정에서 imageIds를 null로 보내면 400, 남의 글이면 이미지 검사보다 먼저 403, 없는 글이면 404다")
    void reviseImageIdsErrors() {
        // given
        long postId = fixture.writePost(session, "제목", "본문", null);
        Cookie other = fixture.verifiedSession(fixture.saveMember("다른회원"));
        long otherImage = uploadedImage(other, SIZE);

        // when
        MvcTestResult cleared = patch(session, postId, "{\"imageIds\":null}");
        MvcTestResult forbidden = patch(other, postId, "{\"imageIds\":[" + otherImage + "]}");
        MvcTestResult missing = patch(session, 999_999L, "{\"imageIds\":[1]}");

        // then
        assertImageIdsRejected(cleared, "imageIds는 비울 수 없어요. 이미지를 모두 떼려면 빈 배열을 보내 주세요.");
        assertThat(forbidden).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(missing).hasStatus(HttpStatus.NOT_FOUND);
        assertThat(postIdOfImage(otherImage)).isNull();
    }

    @Test
    @DisplayName("수정에서 imageIds에 빈 ID를 섞어 보내면 빈 ID가 여러 개여도 붙일 수 없는 이미지로 400이고 이미지는 그대로다")
    void reviseRejectsNullImageId() {
        // given
        long image = uploadedImage(session, SIZE);
        long postId = postIdOf(writePost(session, List.of(image)));

        // when
        MvcTestResult withNull = patch(session, postId, "{\"imageIds\":[" + image + ",null]}");
        MvcTestResult onlyNulls = patch(session, postId, "{\"imageIds\":[null,null]}");

        // then
        assertImageIdsRejected(withNull, UNUSABLE);
        assertImageIdsRejected(onlyNulls, UNUSABLE);
        assertThat(postIdOfImage(image)).isEqualTo(postId);
    }

    @Test
    @DisplayName("작성자가 글을 지우면 붙은 이미지가 글에서 떨어져 정리 대상이 된다")
    void deletingPostDetachesImages() {
        // given
        long image = uploadedImage(session, SIZE);
        long postId = postIdOf(writePost(session, List.of(image)));

        // when
        MvcTestResult deleted = fixture.send(mvc.delete().uri(POSTS + "/" + postId), session, null);

        // then
        assertThat(deleted).hasStatus(HttpStatus.NO_CONTENT);
        assertThat(postIdOfImage(image)).isNull();
        assertThat(orderOfImage(image)).isNull();
    }

    private void assertImageIdsRejected(MvcTestResult result, String reason) {
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result).bodyJson().extractingPath("$.fieldErrors[0].field").isEqualTo("imageIds");
        assertThat(result).bodyJson().extractingPath("$.fieldErrors[0].reason").isEqualTo(reason);
    }

    private MvcTestResult writePost(Cookie cookie, List<Long> imageIds) {
        return fixture.send(
                mvc.post().uri(POSTS),
                cookie,
                "{\"title\":\"제목\",\"content\":\"본문\",\"imageIds\":%s}".formatted(imageIds));
    }

    private MvcTestResult patch(Cookie cookie, long postId, String body) {
        return fixture.send(mvc.patch().uri(POSTS + "/" + postId), cookie, body);
    }

    private long issueImage(Cookie cookie, long sizeBytes) {
        MvcTestResult result = fixture.send(
                mvc.post().uri(IMAGES), cookie, "{\"contentType\":\"image/jpeg\",\"sizeBytes\":" + sizeBytes + "}");
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return idOf(result);
    }

    private long issueImageWithThumbnail(Cookie cookie) {
        MvcTestResult result = fixture.send(
                mvc.post().uri(IMAGES),
                cookie,
                "{\"contentType\":\"image/jpeg\",\"sizeBytes\":%d,\"thumbnailSizeBytes\":%d}"
                        .formatted(SIZE, THUMBNAIL_SIZE));
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return idOf(result);
    }

    private long uploadedImageWithThumbnail(Cookie cookie) {
        long imageId = issueImageWithThumbnail(cookie);
        storage.markUploaded(keyOf(imageId), SIZE);
        storage.markUploaded(thumbnailKeyOf(imageId), THUMBNAIL_SIZE);
        assertThat(confirm(cookie, imageId)).hasStatus(HttpStatus.NO_CONTENT);
        return imageId;
    }

    private MvcTestResult confirm(Cookie cookie, long imageId) {
        return mvc.post()
                .uri(IMAGES + "/" + imageId + "/uploaded")
                .cookie(cookie)
                .with(csrf())
                .exchange();
    }

    private void assertImageIdRejected(MvcTestResult result) {
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("INVALID_INPUT");
        assertThat(result).bodyJson().extractingPath("$.fieldErrors[0].field").isEqualTo("imageId");
        assertThat(result).bodyJson().extractingPath("$.fieldErrors[0].reason").isEqualTo(UNUSABLE);
    }

    private static String viewUrl(String key) {
        return "https://view.test.invalid/" + key + "?signed=1";
    }

    private String thumbnailKeyOf(long imageId) {
        return jdbc.queryForObject(
                "SELECT thumbnail_object_key FROM community_image WHERE id = ?", String.class, imageId);
    }

    private long uploadedImage(Cookie cookie, long sizeBytes) {
        long imageId = issueImage(cookie, sizeBytes);
        storage.markUploaded(keyOf(imageId), sizeBytes);
        assertThat(confirm(cookie, imageId)).hasStatus(HttpStatus.NO_CONTENT);
        return imageId;
    }

    private static long idOf(MvcTestResult result) {
        AtomicLong imageId = new AtomicLong();
        assertThat(result)
                .bodyJson()
                .extractingPath("$.imageId")
                .asNumber()
                .satisfies(number -> imageId.set(number.longValue()));
        return imageId.get();
    }

    private String keyOf(long imageId) {
        return jdbc.queryForObject("SELECT object_key FROM community_image WHERE id = ?", String.class, imageId);
    }

    private Long postIdOfImage(long imageId) {
        return jdbc.queryForObject("SELECT post_id FROM community_image WHERE id = ?", Long.class, imageId);
    }

    private Integer orderOfImage(long imageId) {
        return jdbc.queryForObject("SELECT display_order FROM community_image WHERE id = ?", Integer.class, imageId);
    }

    private int imageRowCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM community_image", Integer.class);
    }
}
