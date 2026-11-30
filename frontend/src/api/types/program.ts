import type { Schemas, With } from './helpers';

export type ProgramStatus = Schemas['ProgramPageResponse.ProgramSummaryResponse']['status'];

export type ProgramSummary = Schemas['ProgramPageResponse.ProgramSummaryResponse'];

export type ProgramPage = Schemas['ProgramPageResponse'];

export type ProgramApplicationStatus = Schemas['ProgramApplyResponse']['status'];

export type ProgramMyApplication = With<
  Schemas['ProgramDetailResponse.MyApplicationResponse'],
  { status: ProgramApplicationStatus }
>;

export type ProgramDetail = With<
  Schemas['ProgramDetailResponse'],
  { status: ProgramStatus; myApplication?: ProgramMyApplication }
>;

export type ProgramApplyResponse = Schemas['ProgramApplyResponse'];

export type ProgramPayResponse = Schemas['ProgramPayResponse'];

export type ProgramCancelResponse = Schemas['ProgramApplicationCancelResponse'];

export type ProgramCancelReason = NonNullable<Schemas['MyProgramApplicationResponse']['cancelReason']>;

export type MyProgramApplicationItem = Schemas['MyProgramApplicationResponse'];
