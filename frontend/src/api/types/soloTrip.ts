import type { Schemas, With } from './helpers';
import type { SpotType } from './spot';

export type SoloTripCreateRequest = Schemas['SoloTripRegisterRequest'];

export type SoloTrip = With<
  Schemas['SoloTripItemResponse'],
  { spot: With<Schemas['SoloTripItemResponse.Spot'], { type: SpotType }> }
>;
