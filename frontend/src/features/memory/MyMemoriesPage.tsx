import { useMemo } from 'react';
import { fetchMyMemories } from '../../api/memories';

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
import { useRequireAuth } from '../../app/session/useRequireAuth';
import type { MemoryCellItem } from './memoryItems';
import { MEMORY_STATUS_LABEL } from './memoryLabels';
import { MemoryMapGrid } from './MemoryMapGrid';

export function MyMemoriesPage() {
  const session = useRequireAuth();
  const authenticated = session.status === 'authenticated';
  const { state, reload } = useResource(authenticated ? ['my-memories'] : null, fetchMyMemories);

  useDocumentTitle('내 기록 지도 · 뫼와들');

  const memories = state.status === 'ready' ? state.data : null;
  const showSkeleton = useDelayedFlag(authenticated && state.status === 'loading');

  const items = useMemo<MemoryCellItem[]>(
    () =>
      (memories ?? []).map((memory) => ({
        id: memory.memoryId,
        position: { lat: memory.lat, lng: memory.lng },
        thumbnailUrl: memory.thumbnailUrl,
        visitedDate: memory.visitedDate,
        nights: memory.nights,
        spotName: memory.spot?.name,
        isPrivate: memory.visibility === 'PRIVATE',
        hiddenLabel: memory.status === 'ACTIVE' ? undefined : MEMORY_STATUS_LABEL[memory.status],
        imageCount: memory.imageCount,
      })),
    [memories],
  );

  if (!authenticated) {
    return (
      <HubLayout title="내 기록 지도" width="narrow">
        {null}
      </HubLayout>
    );
  }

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
    body = (
      <EmptyState
        framed
        title="아직 남긴 기록이 없어요"
        description="지도에서 다녀온 곳을 길게 누르거나 우클릭하고, 장소 상세에서도 기록을 남길 수 있어요."
        action={
          <Link to="/map" className={SECONDARY_LINK_CLASS}>
            지도에서 기록 남기기
          </Link>
        }
      />
    );
  } else {
    body = <MemoryMapGrid items={items} />;
  }

  return (
    <HubLayout
      title="내 기록 지도"
      width="narrow"
      actions={
        <Link to="/memories" className={SECONDARY_LINK_CLASS}>
          피드
        </Link>
      }
    >
      {body}
    </HubLayout>
  );
}
