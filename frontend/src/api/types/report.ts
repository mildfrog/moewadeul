import type { Schemas } from './helpers';

export type ReportKind = Schemas['MemberReportRequest']['kind'];

export type ReportType = Schemas['MemberReportRequest']['type'];

export type ReportStatus = Schemas['MemberReportCreatedResponse']['status'];

export type SanctionType = Schemas['AdminMemberReportDetailResponse.SanctionHistoryResponse']['type'];

export type SanctionStatus = Schemas['AdminMemberReportDetailResponse.SanctionHistoryResponse']['status'];

export type SanctionLiftReason = Schemas['SanctionLiftRequest']['reason'];

export type MemberReportCreateRequest = Schemas['MemberReportRequest'];

export type MemberReportCreateResponse = Schemas['MemberReportCreatedResponse'];
