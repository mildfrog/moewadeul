import { fetchSpotDetail } from '../api/spots';
import { useResource } from './useResource';

export type LinkedSpot = { spotId: number; name: string | null };

// 주소의 spotId로만 들어온 장소는 이름을 장소 상세에서 받아 채운다. 받지 못하면 이름 없이 둔다.
export function useNamedSpot(spot: LinkedSpot | null): LinkedSpot | null {
  const unnamedSpotId = spot !== null && spot.name === null ? spot.spotId : null;
  const { state } = useResource(unnamedSpotId === null ? null : (['spot', unnamedSpotId] as const), (signal, [, id]) =>
    fetchSpotDetail(id, signal),
  );
  if (spot === null || unnamedSpotId === null || state.status !== 'ready') return spot;
  return { spotId: unnamedSpotId, name: state.data.name };
}
