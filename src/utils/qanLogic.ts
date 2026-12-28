import type { AudioTrack, FinanceTransaction, RingSegment, TrackedApp } from '../types';

export const HEATMAP_COLORS = {
  notOpened: '#38BDF8', // 0 min — Sky Blue
  notOpenedSoft: '#7DD3FC',
  normal: '#F1F5F9', // up to ~1 hour (1-60m) — Light/normal neutral-pale tile
  over1h: '#FCA5A5', // 61-120m (1-2h)
  over2h: '#F87171', // 121-210m (2-3.5h)
  over3h: '#EF4444', // 211-359m (3.5-6h)
  heavy6h: '#991B1B', // 360-479m (6-8h)
  heavy8h: '#7F1D1D', // >= 480m (8h+)
} as const;

export const HEATMAP_LEGEND_SWATCHES = [
  HEATMAP_COLORS.notOpened,
  HEATMAP_COLORS.normal,
  HEATMAP_COLORS.over1h,
  HEATMAP_COLORS.over3h,
  HEATMAP_COLORS.heavy8h,
] as const;

export type HeatmapLevel = 'not_opened' | 'normal' | 'moderate' | 'heavy';

/**
 * Daily screen-time heatmap color scale for Starred Apps:
 * - Not opened (0 min): Sky Blue (#38BDF8)
 * - Normal usage (1 - 60 min): Light neutral-pale tile (#F1F5F9)
 * - Over 1h -> <6h (61 - 359 min): Progressive red (#FCA5A5 -> #F87171 -> #EF4444)
 * - Heavy usage (>= 6h / 360+ min): Deep dark red (#991B1B / #7F1D1D)
 */
export function getHeatmapLevel(minutes: number): HeatmapLevel {
  if (!Number.isFinite(minutes) || minutes <= 0) return 'not_opened';
  if (minutes <= 60) return 'normal';
  if (minutes < 360) return 'moderate';
  return 'heavy';
}

export function getHeatmapColor(minutes: number): string {
  if (!Number.isFinite(minutes) || minutes <= 0) return HEATMAP_COLORS.notOpened;
  if (minutes <= 60) return HEATMAP_COLORS.normal;
  if (minutes <= 120) return HEATMAP_COLORS.over1h;
  if (minutes <= 210) return HEATMAP_COLORS.over2h;
  if (minutes < 360) return HEATMAP_COLORS.over3h;
  if (minutes < 480) return HEATMAP_COLORS.heavy6h;
  return HEATMAP_COLORS.heavy8h;
}

export function getHeatmapLevelLabel(minutes: number): string {
  const level = getHeatmapLevel(minutes);
  if (level === 'not_opened') return 'No activity';
  if (level === 'normal') return 'Normal';
  if (level === 'moderate') return 'Elevated';
  return 'Heavy';
}

export function formatHeatmapDuration(minutes: number): string {
  if (!Number.isFinite(minutes) || minutes <= 0) return 'No activity';
  if (minutes < 120) return `${Math.round(minutes)} min`;
  const h = Math.floor(minutes / 60);
  const m = Math.round(minutes % 60);
  return m === 0 ? `${h}h` : `${h}h ${m}m`;
}

export interface HeatmapStreaks {
  currentStreak: number;
  longestStreak: number;
  activeDays: number;
}

/**
 * Computes healthy-usage streaks (days <= 60 min: not opened or normal)
 * and total active days (days > 0 min) from chronological heatmap days.
 */
export function computeHeatmapStreaks(days: { minutes: number }[]): HeatmapStreaks {
  let longestStreak = 0;
  let running = 0;
  let activeDays = 0;

  for (const day of days) {
    if (day.minutes > 0) activeDays += 1;
    if (day.minutes <= 60) {
      running += 1;
      if (running > longestStreak) longestStreak = running;
    } else {
      running = 0;
    }
  }

  let currentStreak = 0;
  for (let i = days.length - 1; i >= 0; i -= 1) {
    if (days[i].minutes <= 60) {
      currentStreak += 1;
    } else {
      break;
    }
  }

  return { currentStreak, longestStreak, activeDays };
}

/**
 * Aggregates daily minutes across starred apps (or all selected apps if none are starred yet).
 */
export function aggregateDailyUsageMinutes(
  apps: TrackedApp[],
  selectedAppIds: string[],
  appStars: Record<string, number>,
  totalDays: number,
): number[] {
  const starred = apps.filter((a) => selectedAppIds.includes(a.id) && (appStars[a.id] ?? 0) > 0);
  const sourceApps = starred.length > 0 ? starred : apps.filter((a) => selectedAppIds.includes(a.id));
  if (sourceApps.length === 0) return Array.from({ length: totalDays }, () => 0);

  return Array.from({ length: totalDays }, (_, idx) => {
    let sum = 0;
    for (const app of sourceApps) {
      if (app.dailyMinutes && idx < app.dailyMinutes.length) {
        sum += app.dailyMinutes[idx];
      }
    }
    return sum;
  });
}

/**
 * Computes shortest signed angular delta in degrees between prevDeg and nextDeg.
 * Result is always in (-180, 180].
 * Clockwise movement returns positive degrees; anti-clockwise returns negative degrees.
 */
export function shortestAngleDelta(prevDeg: number, nextDeg: number): number {
  let delta = (nextDeg - prevDeg) % 360;
  if (delta > 180) delta -= 360;
  if (delta <= -180) delta += 360;
  return delta;
}

/**
 * Exact turntable scrubbing calibration:
 * 1 full rotation (360 deg) = 10 seconds of audio.
 * 180 deg clockwise = +5.0 seconds.
 * 180 deg anti-clockwise = -5.0 seconds.
 */
export const VINYL_SECONDS_PER_ROTATION = 10;

export function vinylAngleToSeekDelta(deltaDegrees: number): number {
  if (!Number.isFinite(deltaDegrees)) return 0;
  return (deltaDegrees / 360) * VINYL_SECONDS_PER_ROTATION;
}

export function clampPlaybackTime(timeSeconds: number, durationSeconds: number): number {
  if (!Number.isFinite(durationSeconds) || durationSeconds <= 0) return 0;
  if (!Number.isFinite(timeSeconds)) return 0;
  return Math.max(0, Math.min(durationSeconds, timeSeconds));
}

/**
 * Computes Ring Breakdown arc segments (0 deg at 12 o'clock, sweeping clockwise).
 */
export function computeRingSegments(apps: TrackedApp[], gapDeg = 5): RingSegment[] {
  const activeApps = apps.filter((a) => a.minutesToday > 0);
  const total = activeApps.reduce((sum, a) => sum + a.minutesToday, 0);
  if (activeApps.length === 0 || total <= 0) return [];

  const effectiveGap = activeApps.length === 1 ? 0 : Math.min(gapDeg, 360 / activeApps.length / 2.2);
  let cursor = 0;

  return activeApps.map((app) => {
    const fraction = app.minutesToday / total;
    const rawSweep = fraction * 360;
    const sweepDeg = Math.max(0.5, rawSweep - effectiveGap);
    const startAngleDeg = cursor + effectiveGap / 2;
    const endAngleDeg = startAngleDeg + sweepDeg;
    cursor += rawSweep;

    return {
      app,
      startAngleDeg,
      endAngleDeg,
      sweepDeg,
      percentage: fraction * 100,
    };
  });
}

/**
 * Maps an angle (0 deg = 12 o'clock, clockwise [0, 360)) to a ring segment.
 */
export function hitTestRingSegment(segments: RingSegment[], angleDeg: number): RingSegment | null {
  if (segments.length === 0) return null;
  const normalized = ((angleDeg % 360) + 360) % 360;

  for (const seg of segments) {
    if (normalized >= seg.startAngleDeg && normalized <= seg.endAngleDeg) {
      return seg;
    }
  }

  // Snap to closest segment if pointer is over a crisp white seam
  let closest = segments[0];
  let bestDist = Infinity;
  for (const seg of segments) {
    const center = seg.startAngleDeg + seg.sweepDeg / 2;
    const dist = Math.abs(shortestAngleDelta(center, normalized));
    if (dist < bestDist) {
      bestDist = dist;
      closest = seg;
    }
  }
  return closest;
}

const EXCLUDED_FOLDER_REGEX = /(^|\/)(ringtones|notifications|alarms|call|call_rec|call recordings)(\/|$)/i;

/**
 * Audio library filter mirroring Android MediaStore filtering rules:
 * Excludes clips < 30s, system folders (Ringtones/Notifications/Alarms/Call),
 * and system ringtone/alarm/notification flags.
 */
export function shouldIncludeAudioTrack(
  track: Pick<AudioTrack, 'durationSeconds' | 'folderPath' | 'isRingtone' | 'isAlarm' | 'isNotification'>,
): boolean {
  if (!Number.isFinite(track.durationSeconds) || track.durationSeconds < 30) return false;
  if (track.isRingtone || track.isAlarm || track.isNotification) return false;
  if (EXCLUDED_FOLDER_REGEX.test(track.folderPath || '')) return false;
  return true;
}

export interface ParsedSmsResult {
  type: 'received' | 'spent';
  amount: number;
  title: string;
  category: string;
  date: string;
  dedupeKey: string;
}

const OTP_OR_PROMO_REGEX =
  /\b(otp|one[\s-]?time[\s-]?password|verification code|verify|login code|do not share|security code|pre-approved|cashback offer|flat \d+% off|apply now|discount|voucher|win\s+up|sale\s+ends|limited time offer|click here|loan offer|reward points expiring)\b/i;

const AMOUNT_REGEX =
  /(?:inr|rs\.?|₹|\$|usd)\s*([0-9][0-9,]*(?:\.\d{1,2})?)|([0-9][0-9,]*(?:\.\d{1,2})?)\s*(?:inr|rs\.?|usd)/i;

const CREDIT_REGEX = /\b(credited|received|deposited|refund(?:ed)?|added to|cr\.?\b|salary)\b/i;
const DEBIT_REGEX = /\b(debited|spent|paid|sent|withdrawn|purchase|transferred|charged|dr\.?\b|upi(?:\s+txn)?\s+to)\b/i;

/**
 * Local on-device bank/UPI SMS parser.
 * Ignores OTPs, promos, and messages without valid transaction verb + amount.
 */
export function parseBankSms(
  body: string,
  sender = 'BANK',
  date = new Date().toISOString().slice(0, 10),
  existingDedupeKeys: Set<string> = new Set(),
): ParsedSmsResult | null {
  const cleaned = body.trim().replace(/\s+/g, ' ');
  if (!cleaned) return null;
  if (OTP_OR_PROMO_REGEX.test(cleaned)) return null;

  const isCredit = CREDIT_REGEX.test(cleaned);
  const isDebit = DEBIT_REGEX.test(cleaned);
  if (!isCredit && !isDebit) return null;

  const amountMatch = cleaned.match(AMOUNT_REGEX);
  if (!amountMatch) return null;

  const rawNum = (amountMatch[1] || amountMatch[2] || '').replace(/,/g, '');
  const amount = Number.parseFloat(rawNum);
  if (!Number.isFinite(amount) || amount <= 0) return null;

  // Prefer the verb occurring first if both appear
  let type: 'received' | 'spent';
  if (isCredit && !isDebit) {
    type = 'received';
  } else if (isDebit && !isCredit) {
    type = 'spent';
  } else {
    const cIdx = cleaned.search(CREDIT_REGEX);
    const dIdx = cleaned.search(DEBIT_REGEX);
    type = cIdx < dIdx ? 'received' : 'spent';
  }

  const dedupeKey = `${sender.toUpperCase().replace(/[^A-Z0-9]/g, '')}|${date}|${type}|${amount.toFixed(2)}|${cleaned.toLowerCase().slice(0, 40)}`;
  if (existingDedupeKeys.has(dedupeKey)) return null;

  // Extract merchant/party when present
  const merchantMatch = cleaned.match(/\b(?:at|to|from|via|by)\s+([A-Za-z0-9&._\-\s]{2,28})(?:\s+on|\s+ref|\s+upi|\s+avl|\.|,|$)/i);
  const title = merchantMatch
    ? merchantMatch[1].trim()
    : type === 'received'
      ? `Credit (${sender})`
      : `Debit (${sender})`;

  return {
    type,
    amount,
    title,
    category: /upi/i.test(cleaned) ? 'UPI' : type === 'received' ? 'Income' : 'Bank',
    date,
    dedupeKey,
  };
}

export function computeMonthlyTotals(
  transactions: FinanceTransaction[],
  yearMonth: string, // YYYY-MM
): { received: number; spent: number; net: number; count: number } {
  let received = 0;
  let spent = 0;
  let count = 0;

  for (const tx of transactions) {
    if (!tx.date.startsWith(yearMonth)) continue;
    count += 1;
    if (tx.type === 'received') {
      received += tx.amount;
    } else {
      spent += tx.amount;
    }
  }

  return { received, spent, net: received - spent, count };
}

export function formatCurrency(amount: number): string {
  const safe = Number.isFinite(amount) ? amount : 0;
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: safe % 1 === 0 ? 0 : 2,
  }).format(safe);
}

export function formatMinutes(totalMinutes: number): string {
  if (!Number.isFinite(totalMinutes) || totalMinutes <= 0) return '0m';
  const rounded = Math.round(totalMinutes);
  const h = Math.floor(rounded / 60);
  const m = rounded % 60;
  if (h === 0) return `${m}m`;
  if (m === 0) return `${h}h`;
  return `${h}h ${m}m`;
}

export function formatDuration(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return '0:00';
  const whole = Math.floor(seconds);
  const m = Math.floor(whole / 60);
  const s = whole % 60;
  return `${m}:${String(s).padStart(2, '0')}`;
}
