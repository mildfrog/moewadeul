import type { Schemas, With } from './helpers';

export type Page<T> = With<Schemas['PageResponseCommunityCommentItemResponse'], { content: T[] }>;

export type CursorPage<T> = With<Schemas['CursorResponseCommunityPostItemResponse'], { content: T[] }>;

export interface PageRequest {
  page: number;
  cursor: number | null;
}
