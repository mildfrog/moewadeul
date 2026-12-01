import { useEffect } from 'react';
import type { ReactNode } from 'react';
import { ApiError } from '../api/client';
import { toUserMessage } from '../api/errors';
import { navigate } from '../app/router';
import { Button } from './Button';
import { EmptyState } from './EmptyState';
import { Notice } from './Notice';
import { Skeleton } from './Skeleton';
import { useDelayedFlag } from './useDelayedFlag';
import { useResource } from './useResource';
import type { ResourceKey } from './useResource';

type OwnerEditLoaderProps<K extends ResourceKey, T> = {
  resourceKey: K;
  load: (signal: AbortSignal, key: K) => Promise<T>;
  authorId: (item: T) => number;
  myMemberId: number;
  detailPath: string;
  notFound: { title: string; description: string };
  failedTitle: string;
  children: (item: T) => ReactNode;
};

export function OwnerEditLoader<const K extends ResourceKey, T>({
  resourceKey,
  load,
  authorId,
  myMemberId,
  detailPath,
  notFound,
  failedTitle,
  children,
}: OwnerEditLoaderProps<K, T>) {
  const { state, reload } = useResource(resourceKey, load);
  const showSkeleton = useDelayedFlag(state.status === 'loading');

  const notMine = state.status === 'ready' && authorId(state.data) !== myMemberId;
  useEffect(() => {
    if (notMine) navigate(detailPath, { replace: true });
  }, [notMine, detailPath]);

  if (state.status === 'loading' || notMine) {
    return showSkeleton ? (
      <div className="rounded-sheet bg-fill p-4 sm:p-5">
        <Skeleton className="h-64 w-full" />
      </div>
    ) : null;
  }
  if (state.status === 'error') {
    if (state.error instanceof ApiError && state.error.code === 'NOT_FOUND') {
      return <EmptyState framed title={notFound.title} description={notFound.description} />;
    }
    return (
      <div className="flex flex-col gap-3">
        <Notice tone="danger" title={failedTitle}>
          {toUserMessage(state.error)}
        </Notice>
        <div>
          <Button variant="secondary" onClick={reload}>
            다시 불러오기
          </Button>
        </div>
      </div>
    );
  }
  return children(state.data);
}
