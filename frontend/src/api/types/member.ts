import type { Merged, Schemas, With } from './helpers';

export type MemberStatus = Schemas['LoginResponse']['status'];

export type MemberRole = Schemas['LoginResponse']['role'];

export type SelfAgeGroup = NonNullable<Schemas['MeResponse']['selfAgeGroup']>;

export type SelfGender = NonNullable<Schemas['MeResponse']['selfGender']>;

export type SignupRequest = Schemas['SignupRequest'];

export type SignupResponse = Schemas['SignupResponse'];

export type LoginRequest = Schemas['LoginRequest'];

export type LoginResponse = Schemas['LoginResponse'];

export type Me = With<Schemas['MeResponse'], { status: MemberStatus; role: MemberRole }>;

export type IdentityVerificationRequest = Schemas['IdentityVerificationRequest'];

export type IdentityVerificationResponse = Schemas['IdentityVerificationResponse'];

export type MeUpdateRequest = Schemas['MeUpdateRequest'];

export type PasswordChangeRequest = Schemas['PasswordChangeRequest'];

export type PasswordResetConfirmRequest = Schemas['PasswordResetConfirmRequest'];

export type TrustProgress = Schemas['MyTrustResponse.RateProgress'];

export type TrustLimit = Schemas['MyTrustResponse.Limit'];

export type NextTrustLevel = Schemas['MyTrustResponse.NextLevel'];

export type MyTrust = Schemas['MyTrustResponse'];

export type CompanionReviewSummary = Schemas['MemberProfileResponse.CompanionReviewSummary'];

export type MemberProfile = Merged<Schemas['MemberProfileResponse.Member'], Schemas['MemberProfileResponse.Anonymous']>;
