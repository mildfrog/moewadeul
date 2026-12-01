import type { ReactNode } from 'react';
import { Link } from '../app/router';
import { useRequireAuth } from '../app/session/useRequireAuth';
import { SECONDARY_LINK_CLASS } from './buttonClass';
import { Notice } from './Notice';
import { Skeleton } from './Skeleton';
import { useDelayedFlag } from './useDelayedFlag';

type VerifiedWriterGateProps = {
  layout: (content: ReactNode) => ReactNode;
  unverifiedTitle: string;
  children: (myMemberId: number) => ReactNode;
};

export function VerifiedWriterGate({ layout, unverifiedTitle, children }: VerifiedWriterGateProps) {
  const session = useRequireAuth();
  const showSkeleton = useDelayedFlag(session.status === 'loading');

  if (session.status !== 'authenticated' || !session.me) {
    return layout(
      showSkeleton ? (
        <div className="rounded-sheet bg-fill p-4 sm:p-5">
          <Skeleton className="h-40 w-full" />
        </div>
      ) : null,
    );
  }
  if (session.me.status === 'UNVERIFIED') {
    return layout(
      <div className="rounded-sheet bg-fill p-4 sm:p-5">
        <Notice tone="warning" title={unverifiedTitle}>
          <div className="flex flex-col gap-3">
            <p>메일로 받은 인증 코드만 입력하면 돼요.</p>
            <div>
              <Link to="/verify-email" className={SECONDARY_LINK_CLASS}>
                이메일 인증하기
              </Link>
            </div>
          </div>
        </Notice>
      </div>,
    );
  }
  return layout(children(session.me.memberId));
}
