import type { Schemas } from './helpers';

export type ReportKind = Schemas['MemberReportRequest']['kind'];

export type ReportType = Schemas['MemberReportRequest']['type'];

export type ReportStatus = Schemas['MemberReportCreatedResponse']['status'];

// 제재 종류와 상태는 백엔드가 문자열로 내려서 명세에 값 목록이 없다.
export type SanctionType = 'WARNING' | 'SUSPEND_7D' | 'SUSPEND_30D' | 'PERMANENT' | 'TEMPORARY_72H';

export type SanctionStatus = 'ACTIVE' | 'EXPIRED' | 'ENDED_EARLY' | 'REVOKED';

export type SanctionLiftReason = 'END_EARLY' | 'REVOKE';

export type MemberReportCreateRequest = Schemas['MemberReportRequest'];

export type MemberReportCreateResponse = Schemas['MemberReportCreatedResponse'];
