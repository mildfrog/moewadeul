import { addressAt } from '../map/addressName';
import type { LatLng } from '../map/types';
import { useResource } from './useResource';

export type AddressLookup = { status: 'loading' } | { status: 'ready'; address: string } | { status: 'none' };

export function useAddress(position: LatLng | null): AddressLookup {
  const { state } = useResource(position ? ([position.lat, position.lng] as const) : null, (_signal, [lat, lng]) =>
    addressAt({ lat, lng }),
  );
  if (state.status === 'loading') return { status: 'loading' };
  if (state.status === 'error' || state.data === null) return { status: 'none' };
  return { status: 'ready', address: state.data };
}
