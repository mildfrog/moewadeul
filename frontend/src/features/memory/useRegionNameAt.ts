import { useResource } from '../../components/useResource';
import { regionNameAt } from '../../map/regionName';
import type { LatLng } from '../../map/types';

export type RegionLookup = { status: 'loading' } | { status: 'ready'; name: string } | { status: 'none' };

export function useRegionNameAt(position: LatLng): RegionLookup {
  const { state } = useResource([position.lat, position.lng] as const, (_signal, [lat, lng]) =>
    regionNameAt({ lat, lng }),
  );
  if (state.status === 'loading') return { status: 'loading' };
  if (state.status === 'error' || state.data === null) return { status: 'none' };
  return { status: 'ready', name: state.data };
}
