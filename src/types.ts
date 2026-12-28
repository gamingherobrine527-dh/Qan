export type NavRoute = 'home' | 'screentime' | 'calendar' | 'music' | 'settings' | 'finance';

export interface HeatmapDay {
  dateKey: string; // YYYY-MM-DD
  label: string;
  minutes: number;
}

export interface TrackedApp {
  id: string;
  name: string;
  packageName: string;
  minutesToday: number;
  color: string;
  category: string;
  dailyMinutes?: number[]; // 140-day usage history for starred heatmap aggregation
}

export interface RingSegment {
  app: TrackedApp;
  startAngleDeg: number;
  endAngleDeg: number;
  sweepDeg: number;
  percentage: number;
}

export type TransactionType = 'received' | 'spent';

export interface FinanceTransaction {
  id: string;
  type: TransactionType;
  amount: number;
  title: string;
  category: string;
  date: string; // YYYY-MM-DD
  source: 'manual' | 'sms';
  dedupeKey?: string;
  note?: string;
}

export interface CalendarEvent {
  id: string;
  title: string;
  date: string; // YYYY-MM-DD
  time: string; // HH:mm
  color: string;
  notes?: string;
}

export interface AlarmItem {
  id: string;
  time: string; // HH:mm
  label: string;
  enabled: boolean;
  ringtoneId: string;
  repeatDays: string[];
}

export interface RingtoneItem {
  id: string;
  name: string;
  sourceTrackTitle: string;
  startSeconds: number;
  endSeconds: number;
  audioUrl?: string;
  isDefault?: boolean;
}

export interface AudioTrack {
  id: string;
  title: string;
  artist: string;
  album: string;
  durationSeconds: number;
  folderPath: string;
  artworkUrl?: string;
  audioUrl?: string; // Blob URL for uploaded local files
  synthPreset?: number; // Built-in Web Audio synthesis preset
  isRingtone?: boolean;
  isAlarm?: boolean;
  isNotification?: boolean;
}

export interface Playlist {
  id: string;
  name: string;
  trackIds: string[];
}

export interface QanAccentOption {
  id: string;
  name: string;
  hex: string;
}

export interface QanState {
  selectedAppIds: string[];
  appStars: Record<string, number>; // appId -> 1, 2, or 3 stars
  usageAccessGranted: boolean;
  smsTrackingEnabled: boolean;
  accentColor: string;
  apps: TrackedApp[];
  heatmapDays: HeatmapDay[];
  transactions: FinanceTransaction[];
  events: CalendarEvent[];
  alarms: AlarmItem[];
  ringtones: RingtoneItem[];
  tracks: AudioTrack[];
  playlists: Playlist[];
}
