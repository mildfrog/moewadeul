import type { paths } from '../generated/schema';
import type { Schemas } from './helpers';

export type CommunitySearchType = NonNullable<
  NonNullable<paths['/api/community/posts']['get']['parameters']['query']>['searchType']
>;

export type CommunityReportReason = Schemas['CommunityReportRequest']['reason'];

export type CommunityAuthor = Schemas['CommunityPostItemResponse.Author'];

export type CommunityPostSpot = Schemas['CommunityPostItemResponse.LinkedSpot'];

export type CommunityPostSummary = Schemas['CommunityPostItemResponse'];

export type CommunityPostImage = Schemas['CommunityPostDetailResponse.Image'];

export type CommunityPostDetail = Schemas['CommunityPostDetailResponse'];

export type CommunityPostCreateRequest = Schemas['CommunityPostCreateRequest'];

export type CommunityPostUpdateRequest = Schemas['CommunityPostUpdateRequest'];

export type CommunityComment = Schemas['CommunityCommentItemResponse'];

export type CommunityCommentCreateRequest = Schemas['CommunityCommentCreateRequest'];

export type CommunityLikeResponse = Schemas['CommunityPostLikeResponse'];

export type CommunityReportRequest = Schemas['CommunityReportRequest'];
