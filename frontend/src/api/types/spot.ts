import type { paths } from '../generated/schema';
import type { Schemas, With } from './helpers';

export type SpotType = Schemas['SpotDetailResponse']['type'];

export type SpotMarker = Schemas['SpotMarkerResponse'];

export type SpotCluster = Schemas['SpotClusterResponse'];

export type SpotAreaResponse = Schemas['SpotAreaResponse'];

export type NearbySpot = Schemas['SpotNearbyItemResponse'];

export type SpotNearbyQuery = NonNullable<paths['/api/spots/nearby']['get']['parameters']['query']>;

export type SpotSetting = NonNullable<SpotNearbyQuery['settings']>[number];

export type SpotAreaQuery = NonNullable<paths['/api/spots']['get']['parameters']['query']>;

export type AiInterpretResponse = With<
  Schemas['AiInterpretResponse'],
  { types?: SpotType[]; settings?: SpotSetting[] }
>;

export type PublicFacilities = Schemas['SpotDetailResponse.Facilities'];

export type PublicDetail = Schemas['SpotDetailResponse.PublicDetail'];

export type PublicSpotSource = PublicDetail['source'];

export type OperatingStatus = NonNullable<PublicDetail['operatingStatus']>;

export type ParkWarning = Schemas['ParkWarningResponse'];

export type SpotRating = Schemas['SpotDetailResponse.Rating'];

export type ExpectedPeople = Schemas['SpotDetailResponse.ExpectedPeople'];

export type ShortTermForecast = Schemas['SpotWeatherResponse.ShortTerm'];

export type MidTermForecast = Schemas['SpotWeatherResponse.MidTerm'];

export type SunInfo = Schemas['SpotWeatherResponse.Sun'];

export type Weather = Schemas['SpotWeatherResponse.Weather'];

export type SpotDetail = Schemas['SpotDetailResponse'];

export type SpotWeatherResponse = Schemas['SpotWeatherResponse'];
