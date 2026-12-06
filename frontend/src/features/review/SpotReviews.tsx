import { useState } from 'react';
import type { FormEvent } from 'react';
import { ApiError } from '../../api/client';
import { toUserMessage } from '../../api/errors';
import {
  confirmReviewImageUpload,
  createSpotReview,
  deleteSpotReview,
  fetchSpotReviews,
  requestReviewImageUpload,
  updateSpotReview,
} from '../../api/reviews';
import { fetchSpotDetail } from '../../api/spots';
import type { SpotRating, SpotReview } from '../../api/types';
import { Link } from '../../app/router';
import { Button } from '../../components/Button';
import { ChoiceGroup } from '../../components/ChoiceGroup';
import type { ChoiceOption } from '../../components/ChoiceGroup';
import { Dialog } from '../../components/Dialog';
import { ImageUploadField } from '../../components/ImageUploadField';
import { ErrorNotice } from '../../components/ErrorNotice';
import { Skeleton } from '../../components/Skeleton';
import { TextArea } from '../../components/TextArea';
import { TextField } from '../../components/TextField';
import { useDelayedFlag } from '../../components/useDelayedFlag';
import { usePagedList } from '../../components/usePagedList';
import { useImageUploads } from '../../components/useImageUploads';
import { formatKstDateTime, formatLocalDate, todayKst } from '../../lib/datetime';
import { useSession } from '../../app/session/session';
import { GatedButton } from '../../app/session/GatedButton';

const itemKey = (item: SpotReview) => item.reviewId;

const CONTENT_MAX = 2000;
const MAX_RATING = 5;
const MAX_IMAGES = 3;

const RATING_OPTIONS: ReadonlyArray<ChoiceOption<string>> = [5, 4, 3, 2, 1].map((value) => ({
  value: String(value),
  label: `${'★'.repeat(value)}${'☆'.repeat(MAX_RATING - value)} ${value}점`,
}));

type SpotReviewsProps = {
  spotId: number;
  initialRating: SpotRating;
};

export function SpotReviews({ spotId, initialRating }: SpotReviewsProps) {
  const session = useSession();
  const myMemberId = session.status === 'authenticated' ? (session.me?.memberId ?? null) : null;
  const [rating, setRating] = useState(initialRating);
  const {
    current: list,
    loadingMore,
    loadMore,
    retry,
    reload,
  } = usePagedList(true, spotId, (id, { page }, signal) => fetchSpotReviews(id, page, signal), itemKey);
  const [writing, setWriting] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [deleting, setDeleting] = useState<SpotReview | null>(null);
  const [status, setStatus] = useState<string | null>(null);
  const showSkeleton = useDelayedFlag(list === null);

  async function refreshAfterChange(message: string) {
    setStatus(message);
    reload();
    const detail = await fetchSpotDetail(spotId).catch(() => null);
    if (detail) setRating(detail.rating);
  }

  return (
    <section className="mt-8" aria-labelledby="spot-review-title">
      <div className="flex items-center justify-between gap-2">
        <h3 id="spot-review-title" className="text-[1.1875rem] font-extrabold tracking-[-0.02em] text-ink">
          후기
        </h3>
        <WriteAction
          writing={writing}
          onStart={() => {
            setStatus(null);
            setEditingId(null);
            setWriting(true);
          }}
        />
      </div>
      <p className="mt-2 text-base text-ink tabular-nums">
        {rating.average === null ? '아직 후기가 없어요' : `평점 ${rating.average.toFixed(1)} · 후기 ${rating.count}개`}
      </p>

      {status && (
        <p role="status" className="mt-2 text-sm text-accent-deep">
          {status}
        </p>
      )}

      {writing && (
        <ReviewForm
          mode="create"
          onCancel={() => setWriting(false)}
          onSubmit={async (values) => {
            await createSpotReview(spotId, values);
            setWriting(false);
            await refreshAfterChange('후기를 남겼어요.');
          }}
        />
      )}

      {list?.error && (
        <div role="alert" className="mt-3 flex flex-col gap-2">
          <ErrorNotice title="후기를 불러오지 못했어요" error={list.error} traceId={list.traceId ?? undefined} />
          <div>
            <Button variant="secondary" onClick={retry}>
              다시 불러오기
            </Button>
          </div>
        </div>
      )}

      {showSkeleton && (
        <div className="mt-3 flex flex-col gap-2">
          <Skeleton className="h-5 w-1/2" />
          <Skeleton className="h-12 w-full" />
        </div>
      )}

      {list && list.items.length > 0 && (
        <ul className="mt-3 flex flex-col gap-2">
          {list.items.map((review) =>
            editingId === review.reviewId ? (
              <li key={review.reviewId} className="rounded-sheet bg-fill p-4">
                <ReviewForm
                  mode="edit"
                  initial={review}
                  onCancel={() => setEditingId(null)}
                  onSubmit={async (values) => {
                    await updateSpotReview(review.reviewId, {
                      rating: values.rating,
                      content: values.content,
                      imageIds: values.imageIds,
                    });
                    setEditingId(null);
                    await refreshAfterChange('후기를 수정했어요.');
                  }}
                />
              </li>
            ) : (
              <ReviewItem
                key={review.reviewId}
                review={review}
                mine={myMemberId !== null && review.author.memberId === myMemberId}
                onEdit={() => {
                  setStatus(null);
                  setWriting(false);
                  setEditingId(review.reviewId);
                }}
                onDelete={() => setDeleting(review)}
              />
            ),
          )}
        </ul>
      )}

      {list?.hasNext && (
        <div className="mt-2">
          <Button variant="secondary" loading={loadingMore} onClick={() => void loadMore()}>
            후기 더 보기
          </Button>
        </div>
      )}

      {deleting && (
        <DeleteDialog
          review={deleting}
          onClose={() => setDeleting(null)}
          onDeleted={async () => {
            setDeleting(null);
            await refreshAfterChange('후기를 삭제했어요.');
          }}
        />
      )}
    </section>
  );
}

function WriteAction({ writing, onStart }: { writing: boolean; onStart: () => void }) {
  if (writing) return null;
  return (
    <GatedButton variant="secondary" onClick={onStart}>
      후기 쓰기
    </GatedButton>
  );
}

function Stars({ rating }: { rating: number }) {
  return (
    <span aria-label={`평점 ${rating}점`} className="text-ink">
      <span aria-hidden="true">
        {'★'.repeat(rating)}
        {'☆'.repeat(Math.max(0, MAX_RATING - rating))}
      </span>
    </span>
  );
}

function ReviewItem({
  review,
  mine,
  onEdit,
  onDelete,
}: {
  review: SpotReview;
  mine: boolean;
  onEdit: () => void;
  onDelete: () => void;
}) {
  return (
    <li className="rounded-sheet bg-fill p-4">
      <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-sm">
        <Stars rating={review.rating} />
        <Link
          to={`/members/${review.author.memberId}`}
          className="font-semibold text-ink underline-offset-2 hover:underline"
        >
          {review.author.nickname}
        </Link>
        <span className="text-ink-muted">{formatLocalDate(review.visitedDate)} 방문</span>
      </div>
      <p className="mt-2 whitespace-pre-line break-words text-base text-ink">{review.content}</p>
      {review.images.length > 0 && (
        <ul aria-label="후기 사진" className="mt-2 grid grid-cols-3 gap-2">
          {review.images.map((image, index) => (
            <li key={image.imageId}>
              <img
                src={image.url}
                alt={`${review.author.nickname}님 후기 사진 ${index + 1}`}
                loading="lazy"
                className="aspect-square w-full rounded-row bg-fill object-cover"
              />
            </li>
          ))}
        </ul>
      )}
      <div className="mt-1 flex flex-wrap items-center gap-2">
        <span className="text-xs text-ink-muted tabular-nums">{formatKstDateTime(review.createdAt)}</span>
        {mine && (
          <>
            <Button variant="ghost" onClick={onEdit} className="px-2">
              수정
            </Button>
            <Button variant="danger-outline" onClick={onDelete} className="px-2">
              삭제
            </Button>
          </>
        )}
      </div>
    </li>
  );
}

type ReviewValues = { visitedDate: string; rating: number; content: string; imageIds: number[] };
type ReviewField = 'visitedDate' | 'rating' | 'content' | 'imageIds';
type ReviewFieldErrors = Partial<Record<ReviewField, string>>;

function isReviewField(field: string): field is ReviewField {
  return field === 'visitedDate' || field === 'rating' || field === 'content' || field === 'imageIds';
}

function ReviewForm({
  mode,
  initial,
  onCancel,
  onSubmit,
}: {
  mode: 'create' | 'edit';
  initial?: SpotReview;
  onCancel: () => void;
  onSubmit: (values: ReviewValues) => Promise<void>;
}) {
  const today = todayKst();
  const [visitedDate, setVisitedDate] = useState(initial?.visitedDate ?? today);
  const [rating, setRating] = useState<string | null>(initial ? String(initial.rating) : null);
  const [content, setContent] = useState(initial?.content ?? '');
  const [fieldErrors, setFieldErrors] = useState<ReviewFieldErrors>({});
  const [formError, setFormError] = useState<{ cause: unknown } | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const uploads = useImageUploads({
    max: MAX_IMAGES,
    initial: initial?.images,
    requestUpload: requestReviewImageUpload,
    confirmUpload: confirmReviewImageUpload,
    thumbnail: true,
  });

  function validate(): ReviewFieldErrors {
    const errors: ReviewFieldErrors = {};
    if (mode === 'create') {
      if (!/^\d{4}-\d{2}-\d{2}$/.test(visitedDate)) errors.visitedDate = '방문일을 선택해 주세요.';
      else if (visitedDate > today) errors.visitedDate = '오늘 이전 날짜만 선택할 수 있어요.';
    }
    if (rating === null) errors.rating = '평점을 선택해 주세요.';
    if (content.trim() === '') errors.content = '후기 내용을 입력해 주세요.';
    else if (content.length > CONTENT_MAX) errors.content = `${CONTENT_MAX.toLocaleString()}자 이하로 입력해 주세요.`;
    return errors;
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting || uploads.uploading || uploads.failed) return;
    setFormError(null);
    const errors = validate();
    setFieldErrors(errors);
    if (Object.keys(errors).length > 0 || rating === null) return;

    setSubmitting(true);
    try {
      await onSubmit({ visitedDate, rating: Number(rating), content: content.trim(), imageIds: uploads.imageIds });
    } catch (error) {
      setSubmitting(false);
      handleError(error);
    }
  }

  function handleError(error: unknown) {
    if (error instanceof ApiError && error.code === 'INVALID_INPUT' && error.fieldErrors.length > 0) {
      const errors: ReviewFieldErrors = {};
      const others: string[] = [];
      for (const { field, reason } of error.fieldErrors) {
        if (isReviewField(field)) errors[field] = reason;
        else others.push(reason);
      }
      setFieldErrors(errors);
      if (others.length > 0) setFormError({ cause: others.join(' ') });
      return;
    }
    if (error instanceof ApiError && error.code === 'SPOT_REVIEW_DUPLICATED') {
      setFieldErrors({ visitedDate: toUserMessage(error) });
      return;
    }
    setFormError({ cause: error });
  }

  const title = mode === 'create' ? '후기 쓰기' : '후기 수정';
  return (
    <form
      noValidate
      onSubmit={handleSubmit}
      aria-label={title}
      className="mt-3 flex flex-col gap-4 rounded-sheet bg-fill p-5"
    >
      {formError && (
        <div role="alert">
          <ErrorNotice
            title={mode === 'create' ? '후기를 남기지 못했어요' : '후기를 수정하지 못했어요'}
            error={formError.cause}
          />
        </div>
      )}
      {mode === 'create' ? (
        <TextField
          label="방문한 날"
          name="visitedDate"
          type="date"
          max={today}
          value={visitedDate}
          onChange={(event) => setVisitedDate(event.target.value)}
          error={fieldErrors.visitedDate}
          hint="같은 장소에 같은 날 다녀온 후기는 하나만 쓸 수 있어요."
        />
      ) : (
        initial && <p className="text-sm text-ink-muted">{formatLocalDate(initial.visitedDate)} 방문 후기</p>
      )}
      <ChoiceGroup
        legend="평점"
        name={`rating-${initial?.reviewId ?? 'new'}`}
        options={RATING_OPTIONS}
        value={rating}
        onChange={setRating}
        error={fieldErrors.rating}
      />
      <TextArea
        label="후기"
        name="content"
        maxLength={CONTENT_MAX}
        value={content}
        onChange={(event) => setContent(event.target.value)}
        error={fieldErrors.content}
        hint="다음에 갈 사람에게 도움이 될 내용을 적어 주세요."
      />
      <ImageUploadField
        uploads={uploads}
        inputId={`review-image-input-${initial?.reviewId ?? 'new'}`}
        error={fieldErrors.imageIds}
        disabled={submitting}
      />
      <div className="flex flex-wrap justify-end gap-2">
        <Button variant="secondary" onClick={onCancel} disabled={submitting}>
          취소
        </Button>
        <Button
          type="submit"
          loading={submitting}
          disabled={uploads.uploading || uploads.failed}
          disabledReason={
            uploads.uploading
              ? '사진을 올리는 중이에요. 완료된 뒤 저장할 수 있어요.'
              : uploads.failed
                ? '업로드에 실패한 사진은 다시 시도하거나 삭제해 주세요.'
                : undefined
          }
        >
          {mode === 'create' ? '후기 남기기' : '수정하기'}
        </Button>
      </div>
    </form>
  );
}

function DeleteDialog({
  review,
  onClose,
  onDeleted,
}: {
  review: SpotReview;
  onClose: () => void;
  onDeleted: () => Promise<void>;
}) {
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<{ cause: unknown } | null>(null);

  async function handleDelete() {
    if (submitting) return;
    setSubmitting(true);
    setError(null);
    try {
      await deleteSpotReview(review.reviewId);
      await onDeleted();
    } catch (cause) {
      setSubmitting(false);
      setError({ cause });
    }
  }

  return (
    <Dialog title="후기를 삭제할까요?" onClose={onClose}>
      <div className="flex flex-col gap-4">
        <p className="text-base text-ink">
          {formatLocalDate(review.visitedDate)} 방문 후기를 삭제하면 되돌릴 수 없어요.
        </p>
        {error && (
          <div role="alert">
            <ErrorNotice title="삭제하지 못했어요" error={error.cause} />
          </div>
        )}
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="secondary" onClick={onClose} disabled={submitting}>
            취소
          </Button>
          <Button variant="danger" loading={submitting} onClick={() => void handleDelete()}>
            삭제
          </Button>
        </div>
      </div>
    </Dialog>
  );
}
