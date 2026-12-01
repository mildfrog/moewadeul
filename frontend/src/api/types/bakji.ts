import type { Schemas } from './helpers';

export type SignalLevel = NonNullable<Schemas['BakjiCreateRequest']['signalLevel']>;

export type BakjiReporter = Schemas['SpotDetailResponse.Reporter'];

export type BakjiDetail = Schemas['SpotDetailResponse.Bakji'];

export type GroundType = NonNullable<Schemas['BakjiCreateRequest']['groundType']>;

export type BakjiCreateRequest = Schemas['BakjiCreateRequest'];

export type BakjiUpdateRequest = Schemas['BakjiUpdateRequest'];

export type DuplicateCandidate = Schemas['DuplicateCandidateResponse'];

export type BakjiSubmissionResponse = Schemas['BakjiSubmissionResponse'];

export type BakjiConfirmationResponse = Schemas['BakjiConfirmationResponse'];

export type BakjiReportReason = Schemas['BakjiProblemReportRequest']['reason'];

export type BakjiProblemReportRequest = Schemas['BakjiProblemReportRequest'];
