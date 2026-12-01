import type { paths } from '../generated/schema';
import type { Merged, Schemas, With } from './helpers';

export type BasecampStatus = Schemas['BasecampOpenResponse']['status'];

export type BasecampRelation = Schemas['BasecampDetailResponse.Member']['myRelation'];

export type JoinUnmetReason = NonNullable<Schemas['BasecampSearchItemResponse.Member']['unmetReasons']>[number];

export type JoinCondition = Schemas['JoinConditionSummary'];

export type BasecampSpotSummary = Schemas['BasecampSearchItemResponse.SpotResponse'];

export type BasecampSearchItem = Merged<
  Schemas['BasecampSearchItemResponse.Member'],
  Schemas['BasecampSearchItemResponse.Anonymous']
>;

export type BasecampSearchQuery = NonNullable<paths['/api/basecamps']['get']['parameters']['query']>;

export type BasecampDetailSpot = Schemas['BasecampDetailResponse.SpotResponse'];

export type BasecampLeader = Merged<
  Schemas['BasecampDetailResponse.LeaderEntry'],
  Schemas['BasecampDetailResponse.AnonymousLeader']
>;

export type BasecampMember = Merged<
  Schemas['BasecampDetailResponse.MemberEntry'],
  Schemas['BasecampDetailResponse.AnonymousMemberEntry']
>;

export type BasecampDetail = With<
  Merged<Schemas['BasecampDetailResponse.Member'], Schemas['BasecampDetailResponse.Anonymous']>,
  { leader: BasecampLeader; members: BasecampMember[]; unmetReasons?: JoinUnmetReason[] }
>;

export type BasecampOpenRequest = Schemas['BasecampOpenRequest'];

export type BasecampOpenResponse = Schemas['BasecampOpenResponse'];

export type BasecampApplyResponse = Schemas['BasecampApplyResponse'];

export type BasecampApplicationStatus = Schemas['BasecampApplicationResponse']['status'];

export type BasecampApplicant = Schemas['BasecampApplicationResponse.ApplicantEntry'];

export type BasecampApplicationItem = Schemas['BasecampApplicationResponse'];

export type BasecampApproveResponse = Schemas['BasecampApproveResponse'];

export type BasecampRejectResponse = Schemas['BasecampRejectResponse'];

export type BasecampStatusResponse = Schemas['BasecampStatusResponse'];

export type KickReason = Schemas['BasecampKickRequest']['reason'];

export type MyBasecampsQuery = NonNullable<paths['/api/me/basecamps']['get']['parameters']['query']>;

export type MyBasecampRelation = NonNullable<MyBasecampsQuery['relation']>;

export type MyBasecampItem = With<Schemas['MyBasecampResponse'], { myRelation: MyBasecampRelation }>;
