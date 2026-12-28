import test from 'node:test';
import assert from 'node:assert/strict';
import {
  HEATMAP_COLORS,
  aggregateDailyUsageMinutes,
  clampPlaybackTime,
  computeHeatmapStreaks,
  computeMonthlyTotals,
  computeRingSegments,
  formatDuration,
  formatHeatmapDuration,
  formatMinutes,
  getHeatmapColor,
  getHeatmapLevel,
  hitTestRingSegment,
  parseBankSms,
  shortestAngleDelta,
  shouldIncludeAudioTrack,
  vinylAngleToSeekDelta,
} from './qanLogic';
import type { FinanceTransaction, TrackedApp } from '../types';

test('heatmap color scale follows starred-app daily usage thresholds', () => {
  // Not opened (0 min): Sky Blue
  assert.equal(getHeatmapLevel(0), 'not_opened');
  assert.equal(getHeatmapColor(0), HEATMAP_COLORS.notOpened);
  assert.equal(formatHeatmapDuration(0), 'No activity');

  // Normal usage (up to ~1 hour): light neutral-pale
  assert.equal(getHeatmapLevel(45), 'normal');
  assert.equal(getHeatmapColor(60), HEATMAP_COLORS.normal);
  assert.equal(formatHeatmapDuration(70), '70 min');

  // Over 1h -> <6h: progressive red shades
  assert.equal(getHeatmapLevel(90), 'moderate');
  assert.equal(getHeatmapColor(90), HEATMAP_COLORS.over1h);
  assert.equal(getHeatmapColor(180), HEATMAP_COLORS.over2h);
  assert.equal(getHeatmapColor(280), HEATMAP_COLORS.over3h);

  // Heavy usage (>= 6h / 360 min): deep dark red
  assert.equal(getHeatmapLevel(360), 'heavy');
  assert.equal(getHeatmapColor(360), HEATMAP_COLORS.heavy6h);
  assert.equal(getHeatmapColor(540), HEATMAP_COLORS.heavy8h);
});

test('computeHeatmapStreaks calculates current, longest, and active days', () => {
  const days = [
    { minutes: 0 },
    { minutes: 35 },
    { minutes: 50 },
    { minutes: 120 }, // breaks streak
    { minutes: 20 },
    { minutes: 0 },
  ];
  const streaks = computeHeatmapStreaks(days);
  assert.equal(streaks.currentStreak, 2);
  assert.equal(streaks.longestStreak, 3);
  assert.equal(streaks.activeDays, 4);
});

test('aggregateDailyUsageMinutes sums starred apps first', () => {
  const apps: TrackedApp[] = [
    { id: 'a', name: 'A', packageName: 'p.a', minutesToday: 30, color: '#EF4444', category: 'Social', dailyMinutes: [10, 40] },
    { id: 'b', name: 'B', packageName: 'p.b', minutesToday: 20, color: '#0EA5E9', category: 'Video', dailyMinutes: [50, 60] },
  ];
  // Only app 'a' is starred -> only app 'a' counts
  assert.deepEqual(aggregateDailyUsageMinutes(apps, ['a', 'b'], { a: 3 }, 2), [10, 40]);
  // No stars -> falls back to selected apps sum
  assert.deepEqual(aggregateDailyUsageMinutes(apps, ['a', 'b'], {}, 2), [60, 100]);
});

test('vinyl turntable scrubbing calibrates strictly to 360 deg = 10 seconds', () => {
  assert.equal(vinylAngleToSeekDelta(360), 10);
  assert.equal(vinylAngleToSeekDelta(180), 5);
  assert.equal(vinylAngleToSeekDelta(-180), -5);
  assert.equal(vinylAngleToSeekDelta(-360), -10);
  assert.equal(vinylAngleToSeekDelta(90), 2.5);
  assert.equal(vinylAngleToSeekDelta(-36), -1);
});

test('shortestAngleDelta wraps cleanly across 0/360 degree boundary', () => {
  assert.equal(shortestAngleDelta(350, 10), 20);
  assert.equal(shortestAngleDelta(10, 350), -20);
  assert.equal(shortestAngleDelta(90, 180), 90);
  assert.equal(shortestAngleDelta(180, 90), -90);
});

test('clampPlaybackTime stays within track duration', () => {
  assert.equal(clampPlaybackTime(-4, 180), 0);
  assert.equal(clampPlaybackTime(200, 180), 180);
  assert.equal(clampPlaybackTime(42.5, 180), 42.5);
});

test('shouldIncludeAudioTrack rejects short clips, system folders, and flags', () => {
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 210, folderPath: '/Music/Indie' }), true);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 30, folderPath: '/Music' }), true);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 29, folderPath: '/Music' }), false);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 120, folderPath: '/Ringtones/Custom' }), false);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 120, folderPath: '/Notifications' }), false);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 120, folderPath: '/Alarms/Morning' }), false);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 120, folderPath: '/Call/Rec' }), false);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 120, folderPath: '/Music', isRingtone: true }), false);
  assert.equal(shouldIncludeAudioTrack({ durationSeconds: 120, folderPath: '/Music', isAlarm: true }), false);
});

test('parseBankSms extracts debits/credits and ignores OTPs, promos, and duplicates', () => {
  const seen = new Set<string>();

  const otp = parseBankSms('Your OTP is 482910 for Rs. 500 transaction. Do not share.', 'HDFCBK', '2026-12-28', seen);
  assert.equal(otp, null);

  const promo = parseBankSms('Pre-approved loan offer of Rs. 2,50,000! Apply now.', 'ICICIB', '2026-12-28', seen);
  assert.equal(promo, null);

  const debit = parseBankSms('Rs. 450.50 debited from A/c XX1234 to Blue Tokai Coffee on 28-12 via UPI.', 'HDFCBK', '2026-12-28', seen);
  assert.ok(debit);
  assert.equal(debit.type, 'spent');
  assert.equal(debit.amount, 450.5);
  assert.equal(debit.category, 'UPI');
  seen.add(debit.dedupeKey);

  // Duplicate rejected
  const dup = parseBankSms('Rs. 450.50 debited from A/c XX1234 to Blue Tokai Coffee on 28-12 via UPI.', 'HDFCBK', '2026-12-28', seen);
  assert.equal(dup, null);

  const credit = parseBankSms('INR 15,000 credited to your A/c XX1234 by Studio Client.', 'SBIINB', '2026-12-28', seen);
  assert.ok(credit);
  assert.equal(credit.type, 'received');
  assert.equal(credit.amount, 15000);
});

test('computeRingSegments and hitTestRingSegment map angles proportionally', () => {
  const apps: TrackedApp[] = [
    { id: '1', name: 'Instagram', packageName: 'com.instagram.android', minutesToday: 60, color: '#EF4444', category: 'Social' },
    { id: '2', name: 'YouTube', packageName: 'com.google.android.youtube', minutesToday: 60, color: '#38BDF8', category: 'Video' },
  ];
  const segments = computeRingSegments(apps, 6);
  assert.equal(segments.length, 2);
  assert.equal(segments[0].percentage, 50);
  assert.equal(segments[1].percentage, 50);

  assert.equal(hitTestRingSegment(segments, 90)?.app.id, '1');
  assert.equal(hitTestRingSegment(segments, 270)?.app.id, '2');
});

test('computeMonthlyTotals sums only matching month entries', () => {
  const txs: FinanceTransaction[] = [
    { id: '1', type: 'received', amount: 12000, title: 'Salary', category: 'Income', date: '2026-12-01', source: 'manual' },
    { id: '2', type: 'spent', amount: 2500, title: 'Groceries', category: 'Food', date: '2026-12-04', source: 'manual' },
    { id: '3', type: 'spent', amount: 9000, title: 'Old rent', category: 'Rent', date: '2026-11-02', source: 'manual' },
  ];
  const totals = computeMonthlyTotals(txs, '2026-12');
  assert.equal(totals.received, 12000);
  assert.equal(totals.spent, 2500);
  assert.equal(totals.net, 9500);
  assert.equal(totals.count, 2);
});

test('formatting helpers return clean compact labels', () => {
  assert.equal(formatMinutes(0), '0m');
  assert.equal(formatMinutes(45), '45m');
  assert.equal(formatMinutes(60), '1h');
  assert.equal(formatMinutes(135), '2h 15m');
  assert.equal(formatDuration(0), '0:00');
  assert.equal(formatDuration(65), '1:05');
  assert.equal(formatDuration(203.9), '3:23');
});
