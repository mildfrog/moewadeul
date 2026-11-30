import { useMemo } from 'react';
import { ApiError } from '../../api/client';
import { fetchMemberProfile } from '../../api/members';
import { fetchMemberMemories } from '../../api/memories';

import { Link } from '../../app/router';
import { Button } from '../../components/Button';
import { EmptyState } from '../../components/EmptyState';
import { HubLayout } from '../../components/HubLayout';
import { ErrorNotice } from '../../components/ErrorNotice';
import { Skeleton } from '../../components/Skeleton';
import { useDelayedFlag } from '../../components/useDelayedFlag';
import { useResource } from '../../components/useResource';
import { SECONDARY_LINK_CLASS } from '../../components/buttonClass';
import { useDocumentTitle } from '../../components/useDocumentTitle';
import { useViewerEpoch } from '../../app/session/useViewerEpoch';
import type { MemoryCellItem } from './memoryItems';
import { MemoryMapGrid } from './MemoryMapGrid';

export function MemberMemoriesPage({ memberId }: { memberId: number }) {
  const viewerEpoch = useViewerEpoch();
  const { state, reload } = useResource(['member-memories', memberId, viewerEpoch], (signal) =>
    fetchMemberMemories(memberId, signal),
  );
  const profile = useResource(['member-profile', memberId], (signal) => fetchMemberProfile(memberId, signal));

  const memories = state.status === 'ready' ? state.data : null;
  const showSkeleton = useDelayedFlag(state.status === 'loading');
  const name = profile.state.status === 'ready' ? profile.state.data.nickname : null;
  const title = name ? `${name}님의 기록` : '회원 기록';

  useDocumentTitle(`${title} · 뫼와들`);

  const items = useMemo<MemoryCellItem[]>(
    () =>
      (memories ?? []).map((memory) => ({
        id: memory.memoryId,
        position: { lat: memory.approxLat, lng: memory.approxLng },
        thumbnailUrl: memory.thumbnailUrl,
        visitedDate: memory.visitedDate,
        nights: memory.nights,
        spotName: memory.spot?.name,
        imageCount: memory.imageCount,
      })),
    [memories],
  );

  const actions = (
    <>
      <Link to={`/members/${memberId}`} className={SECONDARY_LINK_CLASS}>
        프로필
      </Link>
    </>
  );

  let body;
  if (state.status === 'loading') {
    body = (
      <div aria-busy="true">
        {showSkeleton && (
          <div className="flex flex-col gap-3">
            <Skeleton className="h-72 w-full" />
            <Skeleton className="h-32 w-full" />
          </div>
        )}
      </div>
    );
  } else if (state.status === 'error') {
    if (state.error instanceof ApiError && state.error.code === 'NOT_FOUND') {
      return (
        <HubLayout title="회원을 찾을 수 없어요" width="narrow">
          <EmptyState
            framed
            title="탈퇴한 회원이거나 잘못된 주소예요"
            description="피드에서 다른 회원의 기록을 둘러볼 수 있어요."
          />
        </HubLayout>
      );
    }
    body = (
      <div role="alert" className="flex flex-col gap-3">
        <ErrorNotice title="기록을 불러오지 못했어요" error={state.error} />
        <div>
          <Button variant="secondary" onClick={reload}>
            다시 불러오기
          </Button>
        </div>
      </div>
    );
  } else if (items.length === 0) {
    body = <EmptyState framed title="아직 공개된 기록이 없어요" description="공개로 설정된 기록이 이곳에 표시돼요." />;
  } else {
    body = (
      <>
        <p className="text-sm text-ink-muted">정확한 좌표 대신 약 1km 범위의 대략적인 위치만 표시돼요.</p>
        <MemoryMapGrid items={items} />
      </>
    );
  }

  return (
    <HubLayout title={title} width="narrow" actions={actions}>
      {body}
    </HubLayout>
  );
}
