import { useState } from 'react';
import { likeMemory, unlikeMemory } from '../../api/memories';
import type { MemoryLikeResponse } from '../../api/types';
import { LikeButton } from '../../components/LikeButton';

export function MemoryLikeButton({
  memoryId,
  likedByMe,
  likeCount,
}: {
  memoryId: number;
  likedByMe: boolean;
  likeCount: number;
}) {
  const [confirmed, setConfirmed] = useState<MemoryLikeResponse | null>(null);
  const liked = confirmed ? confirmed.liked : likedByMe;

  return (
    <LikeButton
      liked={liked}
      likeCount={confirmed ? confirmed.likeCount : likeCount}
      onToggle={async () => setConfirmed(liked ? await unlikeMemory(memoryId) : await likeMemory(memoryId))}
    />
  );
}
