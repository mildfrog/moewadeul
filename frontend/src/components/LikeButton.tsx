import { useState } from 'react';
import { toUserMessage } from '../api/errors';
import { Link, useLocation } from '../app/router';
import { withNext } from '../app/session/nextPath';
import { useSession } from '../app/session/session';
import { Button } from './Button';
import { SECONDARY_LINK_CLASS } from './buttonClass';
import { Icon } from './icons';

type LikeButtonProps = {
  liked: boolean;
  likeCount: number;
  // 좋아요 상태를 서버에 바꾸고, 화면에 반영하는 일까지 마치면 끝난다. 던지면 오류 문구를 보여 준다.
  onToggle: () => Promise<void>;
};

export function LikeButton({ liked, likeCount, onToggle }: LikeButtonProps) {
  const session = useSession();
  const { pathname, search } = useLocation();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const content = (
    <>
      <Icon name="heart" size={20} fill={liked ? 'currentColor' : 'none'} />
      <span>좋아요</span>
      <span className="font-mono tabular-nums">{likeCount}</span>
    </>
  );

  if (session.status === 'loading') return null;
  if (session.status === 'anonymous' || session.me === null) {
    return (
      <Link to={withNext('/login', pathname + search)} className={SECONDARY_LINK_CLASS}>
        <span className="inline-flex items-center gap-2">{content}</span>
      </Link>
    );
  }
  if (session.me.status === 'UNVERIFIED') {
    return (
      <Button variant="secondary" disabled>
        {content}
      </Button>
    );
  }

  async function toggle() {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      await onToggle();
    } catch (caught) {
      setError(toUserMessage(caught));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="flex flex-col gap-1">
      <Button
        variant={liked ? 'primary' : 'secondary'}
        aria-pressed={liked}
        loading={busy}
        onClick={() => void toggle()}
      >
        {content}
      </Button>
      {error && (
        <p role="alert" className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}
