import type { CommunityReportReason } from './community';
import type { Schemas, With } from './helpers';

export type MemoryVisibility = NonNullable<Schemas['MemoryDetailResponse']['visibility']>;

export type MemoryStatus = Schemas['MemorySummaryResponse']['status'];

export type MemoryReportRequest = Schemas['MemoryReportRequest'];

export type AdminMemoryStatus = Exclude<MemoryStatus, 'ACTIVE'>;

export type AdminMemorySummary = With<
  Schemas['AdminMemoryResponse'],
  {
    status: AdminMemoryStatus;
    reasonCounts: Record<CommunityReportReason, number>;
    recentReports: With<Schemas['AdminModerationReports.RecentReport'], { reason: CommunityReportReason }>[];
  }
>;

export type MemoryAuthor = Schemas['MemoryDetailResponse.Author'];

export type MemoryLinkedSpot = Schemas['MemoryDetailResponse.LinkedSpot'];

export type MemoryImage = Schemas['MemoryDetailResponse.Image'];

export type MemoryDetail = Schemas['MemoryDetailResponse'];

export type MemorySummary = Schemas['MemorySummaryResponse'];

export type MemoryFeedItem = Schemas['MemoryFeedItemResponse'];

export type MemberMemorySummary = Schemas['PublicMemorySummaryResponse'];

export type MemoryLikeResponse = Schemas['MemoryLikeResponse'];

export type MemoryCreateRequest = Schemas['MemoryCreateRequest'];

export type MemoryUpdateRequest = Schemas['MemoryUpdateRequest'];
