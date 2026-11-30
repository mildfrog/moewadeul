import type { Schemas } from './helpers';

export type ImageUploadRequest = Schemas['CommunityImageUploadRequest'];

export type ImageUploadTarget = Schemas['CommunityImageUploadResponse.ThumbnailUpload'];

export type ImageUpload = Schemas['CommunityImageUploadResponse'];

export type CommunityImageUploadRequest = ImageUploadRequest;
export type CommunityImageUpload = ImageUpload;
