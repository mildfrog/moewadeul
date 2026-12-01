import type { Schemas, With } from './helpers';

export type PendingCompanionTarget = Schemas['PendingCompanionReviewResponse.TargetResponse'];

export type PendingCompanionReview = Schemas['PendingCompanionReviewResponse'];

export type CompanionReviewCreateRequest = Schemas['CompanionReviewWriteRequest'];

export type CompanionReviewTag = NonNullable<CompanionReviewCreateRequest['tags']>[number];

export type RevealedReceivedCompanionReview = With<
  Schemas['ReceivedCompanionReviewResponse.Revealed'],
  { revealed: true }
>;

export type SealedReceivedCompanionReview = With<
  Schemas['ReceivedCompanionReviewResponse.Sealed'],
  { revealed: false }
>;

export type ReceivedCompanionReview = RevealedReceivedCompanionReview | SealedReceivedCompanionReview;

export type PublicCompanionReview = Schemas['PublicCompanionReviewResponse'];
