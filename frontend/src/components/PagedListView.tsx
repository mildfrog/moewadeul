import type { ReactNode } from 'react';
import { Button } from './Button';
import { ErrorNotice } from './ErrorNotice';
import { Skeleton } from './Skeleton';
import { useDelayedFlag } from './useDelayedFlag';
import type { PagedList } from './usePagedList';

type PagedListViewProps<T, F> = {
  list: PagedList<T, F>;
  errorTitle: string;
  empty: ReactNode;
  children: (items: T[]) => ReactNode;
};

export function PagedListView<T, F>({ list, errorTitle, empty, children }: PagedListViewProps<T, F>) {
  const { current, loadingMore, loadMore, retry } = list;
  const showSkeleton = useDelayedFlag(current === null);

  return (
    <>
      {current?.error && (
        <div role="alert" className="flex flex-col gap-3">
          <ErrorNotice title={errorTitle} error={current.error} traceId={current.traceId ?? undefined} />
          {current.failedOn === 'first' && (
            <div>
              <Button variant="secondary" onClick={retry}>
                다시 불러오기
              </Button>
            </div>
          )}
        </div>
      )}
      {current === null && showSkeleton && <Skeleton className="h-40 w-full" />}
      {current !== null && current.items.length === 0 && !current.error && empty}
      {current !== null && current.items.length > 0 && children(current.items)}
      {current?.hasNext && (
        <div>
          <Button variant="secondary" loading={loadingMore} onClick={() => void loadMore()}>
            더 보기
          </Button>
        </div>
      )}
    </>
  );
}
