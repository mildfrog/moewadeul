import type { Schemas, With } from './helpers';
import type { BakjiReportReason } from './bakji';
import type { BasecampStatus } from './basecamp';
import type { CommunityReportReason } from './community';
import type { ProgramApplicationStatus, ProgramCancelReason, ProgramStatus } from './program';
import type { ReportKind, ReportStatus, ReportType } from './report';
import type { SpotType } from './spot';

export type AdminMemberRef = Schemas['AdminMemberReportSummaryResponse.MemberRef'];

export type AdminReportSummary = With<
  Schemas['AdminMemberReportSummaryResponse'],
  { kind: ReportKind; type: ReportType; status: ReportStatus }
>;

export type AdminReportBasecamp = With<
  Schemas['AdminMemberReportDetailResponse.BasecampResponse'],
  { status: BasecampStatus }
>;

export type AdminReportReview = Schemas['AdminMemberReportDetailResponse.CompanionReviewResponse'];

export type AdminSanctionHistoryItem = Schemas['AdminMemberReportDetailResponse.SanctionHistoryResponse'];

export type AdminReportDetail = With<
  Schemas['AdminMemberReportDetailResponse'],
  {
    kind: ReportKind;
    type: ReportType;
    status: ReportStatus;
    basecamp: AdminReportBasecamp;
  }
>;

export type ConfirmableSanctionType = Exclude<
  Schemas['AdminMemberReportRequests.SanctionRequest']['type'],
  'TEMPORARY_72H'
>;

export type AdminReportActionRequest = With<
  Schemas['AdminMemberReportRequests.ActionRequest'],
  { sanction: With<Schemas['AdminMemberReportRequests.SanctionRequest'], { type: ConfirmableSanctionType }> | null }
>;

export type AdminReportActionResponse = With<Schemas['MemberReportActionResponse'], { status: ReportStatus }>;

export type AdminSpotStatus = Extract<Schemas['AdminSpotSummaryResponse']['status'], 'PENDING_REVIEW' | 'HIDDEN'>;

export type AdminSpotSummary = With<
  Schemas['AdminSpotSummaryResponse'],
  {
    type: SpotType;
    reasonCounts: Record<BakjiReportReason, number>;
    recentReports: With<Schemas['AdminModerationReports.RecentReport'], { reason: BakjiReportReason }>[];
  }
>;

export type SyncJobType = Schemas['SyncJobRunResponse']['jobType'];

export type SyncJobStatus = Schemas['SyncJobRunResponse']['status'];

export type SyncJobRun = Schemas['SyncJobRunResponse'];

export type AdminCommunityStatus = Extract<
  Schemas['AdminCommunityPostResponse']['status'],
  'PENDING_REVIEW' | 'HIDDEN'
>;

export type AdminModerationResultStatus = Schemas['CommunityPostStatusResponse']['status'];

export type AdminCommunityRecentReport = With<
  Schemas['AdminModerationReports.RecentReport'],
  { reason: CommunityReportReason }
>;

export type AdminCommunityImage = Schemas['AdminCommunityPostResponse.Image'];

export type AdminCommunityPost = With<
  Schemas['AdminCommunityPostResponse'],
  {
    status: AdminCommunityStatus;
    reasonCounts: Partial<Record<CommunityReportReason, number>>;
    recentReports: AdminCommunityRecentReport[];
  }
>;

export type AdminCommentPostStatus = Schemas['AdminCommunityCommentResponse']['postStatus'];

export type AdminCommunityComment = With<
  Schemas['AdminCommunityCommentResponse'],
  {
    status: AdminCommunityStatus;
    reasonCounts: Partial<Record<CommunityReportReason, number>>;
    recentReports: AdminCommunityRecentReport[];
  }
>;

export type AdminProgramCreateRequest = Schemas['AdminProgramCreateRequest'];

export type AdminProgramReviseRequest = Schemas['AdminProgramReviseRequest'];

export type AdminProgramDetail = With<Schemas['AdminProgramDetailResponse'], { status: ProgramStatus }>;

export type AdminProgramCancelResponse = Schemas['AdminProgramCancelResponse'];

export type AdminProgramApplicant = With<
  Schemas['AdminProgramApplicantResponse'],
  { status: ProgramApplicationStatus; cancelReason: ProgramCancelReason | null }
>;

export type AdminAuditAction = Schemas['AuditLogResponse']['action'];

export type AdminAuditTargetType = Schemas['AuditLogResponse']['targetType'];

export type AdminAuditLog = Schemas['AuditLogResponse'];

export type AdminDisposableEmailDomain = Schemas['DisposableEmailDomainAdminResponse'];
