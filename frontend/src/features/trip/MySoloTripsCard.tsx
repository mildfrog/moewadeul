import { useState } from 'react';
import { deleteSoloTrip, fetchMySoloTrips } from '../../api/soloTrips';
import type { SoloTrip } from '../../api/types';
import { Link } from '../../app/router';
import { Button } from '../../components/Button';
import { Dialog } from '../../components/Dialog';
import { ErrorNotice } from '../../components/ErrorNotice';
import { BoardSection } from '../../components/PageLayout';
import { Skeleton } from '../../components/Skeleton';
import { useDelayedFlag } from '../../components/useDelayedFlag';
import { useResource } from '../../components/useResource';
import { formatLocalDate } from '../../lib/datetime';

export function MySoloTripsCard() {
  const { state, reload } = useResource(['my-solo-trips'], fetchMySoloTrips);
  const [deleting, setDeleting] = useState<SoloTrip | null>(null);

  const showSkeleton = useDelayedFlag(state.status === 'loading');

  return (
    <BoardSection title="혼자 가는 일정">
      <div className="flex flex-col gap-3 px-5 py-4">
        <p className="text-sm text-ink-muted">
          나만 볼 수 있는 비공개 일정이에요. 다른 회원에게는 해당 날짜의 예상 인원 수에만 반영돼요.
        </p>
        {state.status === 'loading' ? (
          showSkeleton && <Skeleton className="h-16 w-full" />
        ) : state.status === 'error' ? (
          <div className="flex flex-col gap-2">
            <ErrorNotice title="일정을 불러오지 못했어요" error={state.error} />
            <div>
              <Button variant="secondary" onClick={reload}>
                다시 불러오기
              </Button>
            </div>
          </div>
        ) : state.data.length === 0 ? (
          <p className="text-sm text-ink-muted">
            다가오는 일정이 없어요. 혼자 가는 일정은{' '}
            <Link to="/map" className="font-semibold text-accent underline underline-offset-2">
              지도
            </Link>
            에서 장소를 고른 뒤 등록할 수 있어요.
          </p>
        ) : (
          <ul className="flex flex-col">
            {state.data.map((trip) => (
              <li key={trip.soloTripId} className="flex items-center justify-between gap-3 py-2.5">
                <div className="flex min-w-0 flex-col">
                  <Link to={`/spots/${trip.spot.spotId}`} className="truncate font-semibold text-ink hover:underline">
                    {trip.spot.name}
                  </Link>
                  <span className="text-sm text-ink-muted">
                    {formatLocalDate(trip.startDate)} ~ {formatLocalDate(trip.endDate)}
                  </span>
                </div>
                <Button variant="danger-outline" onClick={() => setDeleting(trip)}>
                  삭제
                </Button>
              </li>
            ))}
          </ul>
        )}
        {deleting && (
          <DeleteTripDialog
            trip={deleting}
            onClose={() => setDeleting(null)}
            onDeleted={() => {
              setDeleting(null);
              reload();
            }}
          />
        )}
      </div>
    </BoardSection>
  );
}

function DeleteTripDialog({
  trip,
  onClose,
  onDeleted,
}: {
  trip: SoloTrip;
  onClose: () => void;
  onDeleted: () => void;
}) {
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<{ cause: unknown } | null>(null);

  async function handleDelete() {
    if (submitting) return;
    setSubmitting(true);
    setError(null);
    try {
      await deleteSoloTrip(trip.soloTripId);
      onDeleted();
    } catch (cause) {
      setSubmitting(false);
      setError({ cause });
    }
  }

  return (
    <Dialog title="일정을 삭제할까요?" onClose={onClose}>
      <div className="flex flex-col gap-4">
        <p className="text-base text-ink">
          {trip.spot.name} {formatLocalDate(trip.startDate)} 출발 일정을 삭제하면 되돌릴 수 없어요.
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
