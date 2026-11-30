import type { Schemas, With } from './helpers';

// 백엔드는 알림 종류를 문자열로 내려서 명세에 값 목록이 없다.
export type NotificationType =
  | 'BASECAMP_APPLIED'
  | 'BASECAMP_APPROVED'
  | 'BASECAMP_REJECTED'
  | 'BASECAMP_KICKED'
  | 'BASECAMP_CONFIRMED'
  | 'BASECAMP_CANCELED'
  | 'BASECAMP_COMPLETED'
  | 'BASECAMP_MEMBER_CHANGED'
  | 'MEMBER_REPORT_RESOLVED'
  | 'SANCTION_CONFIRMED'
  | 'PROGRAM_APPLICATION_CONFIRMED'
  | 'PROGRAM_APPLICATION_CANCELED'
  | 'PROGRAM_APPLICATION_EXPIRED'
  | 'PROGRAM_SEAT_RELEASED';

export type NotificationItem = With<Schemas['NotificationResponse'], { type: NotificationType }>;

export type NotificationSetting = With<Schemas['NotificationSettingResponse'], { type: NotificationType }>;
