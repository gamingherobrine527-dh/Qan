import type { HeatmapDay, QanAccentOption, QanState } from '../types';

export const STORAGE_KEY = 'qan_app_state_v1';

export const ACCENT_OPTIONS: QanAccentOption[] = [
  { id: 'red', name: 'Crimson', hex: '#EF4444' },
  { id: 'sky', name: 'Sky', hex: '#0EA5E9' },
  { id: 'violet', name: 'Iris', hex: '#7C3AED' },
  { id: 'emerald', name: 'Mint', hex: '#10B981' },
  { id: 'amber', name: 'Amber', hex: '#F59E0B' },
  { id: 'slate', name: 'Graphite', hex: '#334155' },
];

function makeArtworkSvg(bg1: string, bg2: string, ringColor: string, accent: string): string {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 240 240">
    <defs>
      <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="${bg1}"/>
        <stop offset="100%" stop-color="${bg2}"/>
      </linearGradient>
    </defs>
    <rect width="240" height="240" fill="url(#g)"/>
    <circle cx="120" cy="120" r="82" fill="none" stroke="${ringColor}" stroke-width="18" opacity="0.28"/>
    <circle cx="120" cy="120" r="48" fill="${accent}" opacity="0.9"/>
    <circle cx="120" cy="120" r="14" fill="#ffffff"/>
  </svg>`;
  return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;
}

export const HEATMAP_TOTAL_DAYS = 140; // 20 weeks x 7 rows

const WEEKDAYS_SHORT = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
const MONTHS_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

function buildAppDailyMinutes(seed: number, avg: number, spikeChance: number): number[] {
  const days: number[] = [];
  for (let i = 0; i < HEATMAP_TOTAL_DAYS; i += 1) {
    const x = Math.sin((seed + 1) * 9301 + i * 49297 + 233280) * 10000;
    const r = x - Math.floor(x);
    // Keep last 12 days calm so combining 2-3 starred apps shows a realistic healthy streak
    if (i >= HEATMAP_TOTAL_DAYS - 12) {
      days.push(r < 0.45 ? 0 : Math.round(6 + r * 16));
    } else if (r < 0.28) {
      days.push(0); // Not opened -> Sky Blue
    } else if (r < 0.58) {
      days.push(Math.round(8 + r * 26)); // Normal <= 60 min even when combined
    } else if (r > 1 - spikeChance) {
      days.push(Math.round(180 + (r - (1 - spikeChance)) * 1200)); // Heavy 6h+ dark red spike
    } else {
      days.push(Math.round(avg * (0.45 + r * 1.1)));
    }
  }
  return days;
}

function buildHeatmapDays(): HeatmapDay[] {
  const end = new Date('2026-12-28T12:00:00Z');
  const days: HeatmapDay[] = [];

  for (let i = HEATMAP_TOTAL_DAYS - 1; i >= 0; i -= 1) {
    const d = new Date(end);
    d.setUTCDate(end.getUTCDate() - i);
    const dateKey = d.toISOString().slice(0, 10);
    const isToday = i === 0;
    const label = isToday
      ? 'Today'
      : `${WEEKDAYS_SHORT[d.getUTCDay()]}, ${MONTHS_SHORT[d.getUTCMonth()]} ${d.getUTCDate()}`;
    days.push({ dateKey, label, minutes: 0 });
  }
  return days;
}

export function createDefaultState(): QanState {
  return {
    // STRICT initial empty states: no auto-modal, no auto-permission dialog on first launch
    selectedAppIds: [],
    appStars: {},
    usageAccessGranted: false,
    smsTrackingEnabled: false,
    accentColor: '#EF4444',
    apps: [
      { id: 'ig', name: 'Instagram', packageName: 'com.instagram.android', minutesToday: 84, color: '#EF4444', category: 'Social', dailyMinutes: buildAppDailyMinutes(1, 95, 0.16) },
      { id: 'yt', name: 'YouTube', packageName: 'com.google.android.youtube', minutesToday: 62, color: '#38BDF8', category: 'Video', dailyMinutes: buildAppDailyMinutes(2, 110, 0.18) },
      { id: 'wa', name: 'WhatsApp', packageName: 'com.whatsapp', minutesToday: 41, color: '#10B981', category: 'Messaging', dailyMinutes: buildAppDailyMinutes(3, 45, 0.05) },
      { id: 'sp', name: 'Spotify', packageName: 'com.spotify.music', minutesToday: 36, color: '#F59E0B', category: 'Music', dailyMinutes: buildAppDailyMinutes(4, 52, 0.08) },
      { id: 'ch', name: 'Chrome', packageName: 'com.android.chrome', minutesToday: 29, color: '#6366F1', category: 'Browser', dailyMinutes: buildAppDailyMinutes(5, 48, 0.06) },
      { id: 'rd', name: 'Reddit', packageName: 'com.reddit.frontpage', minutesToday: 23, color: '#F97316', category: 'Social', dailyMinutes: buildAppDailyMinutes(6, 70, 0.12) },
      { id: 'nt', name: 'Notion', packageName: 'notion.id', minutesToday: 18, color: '#334155', category: 'Productivity', dailyMinutes: buildAppDailyMinutes(7, 30, 0.02) },
      { id: 'xx', name: 'X', packageName: 'com.twitter.android', minutesToday: 34, color: '#171717', category: 'Social', dailyMinutes: buildAppDailyMinutes(8, 64, 0.11) },
      { id: 'dc', name: 'Discord', packageName: 'com.discord', minutesToday: 27, color: '#5865F2', category: 'Messaging', dailyMinutes: buildAppDailyMinutes(9, 55, 0.1) },
      { id: 'nf', name: 'Netflix', packageName: 'com.netflix.mediaclient', minutesToday: 54, color: '#DC2626', category: 'Video', dailyMinutes: buildAppDailyMinutes(10, 88, 0.15) },
      { id: 'tg', name: 'Telegram', packageName: 'org.telegram.messenger', minutesToday: 19, color: '#0EA5E9', category: 'Messaging', dailyMinutes: buildAppDailyMinutes(11, 28, 0.04) },
      { id: 'sc', name: 'Snapchat', packageName: 'com.snapchat.android', minutesToday: 22, color: '#EAB308', category: 'Social', dailyMinutes: buildAppDailyMinutes(12, 42, 0.07) },
      { id: 'gm', name: 'Gmail', packageName: 'com.google.android.gm', minutesToday: 15, color: '#EA4335', category: 'Productivity', dailyMinutes: buildAppDailyMinutes(13, 20, 0.01) },
      { id: 'sl', name: 'Slack', packageName: 'com.Slack', minutesToday: 31, color: '#7C3AED', category: 'Work', dailyMinutes: buildAppDailyMinutes(14, 38, 0.03) },
      { id: 'mp', name: 'Maps', packageName: 'com.google.android.apps.maps', minutesToday: 12, color: '#16A34A', category: 'Travel', dailyMinutes: buildAppDailyMinutes(15, 18, 0.02) },
      { id: 'ph', name: 'Photos', packageName: 'com.google.android.apps.photos', minutesToday: 9, color: '#0284C7', category: 'Media', dailyMinutes: buildAppDailyMinutes(16, 15, 0.01) },
      { id: 'kn', name: 'Kindle', packageName: 'com.amazon.kindle', minutesToday: 24, color: '#D97706', category: 'Reading', dailyMinutes: buildAppDailyMinutes(17, 36, 0.03) },
      { id: 'cm', name: 'Camera', packageName: 'com.android.camera2', minutesToday: 8, color: '#64748B', category: 'Media', dailyMinutes: buildAppDailyMinutes(18, 12, 0.01) },
    ],
    heatmapDays: buildHeatmapDays(),
    transactions: [
      {
        id: 'tx-1',
        type: 'received',
        amount: 42000,
        title: 'Monthly Retainer',
        category: 'Income',
        date: '2026-12-02',
        source: 'manual',
      },
      {
        id: 'tx-2',
        type: 'received',
        amount: 8500,
        title: 'Design Sprint Bonus',
        category: 'Freelance',
        date: '2026-12-14',
        source: 'manual',
      },
      {
        id: 'tx-3',
        type: 'spent',
        amount: 11200,
        title: 'Apartment Rent',
        category: 'Housing',
        date: '2026-12-03',
        source: 'manual',
      },
      {
        id: 'tx-4',
        type: 'spent',
        amount: 1840,
        title: 'Weekly Groceries',
        category: 'Food',
        date: '2026-12-11',
        source: 'manual',
      },
      {
        id: 'tx-5',
        type: 'spent',
        amount: 620,
        title: 'Metro Pass',
        category: 'Transit',
        date: '2026-12-19',
        source: 'manual',
      },
      {
        id: 'tx-6',
        type: 'spent',
        amount: 499,
        title: 'Cloud Storage',
        category: 'Subscriptions',
        date: '2026-12-22',
        source: 'manual',
      },
    ],
    events: [
      { id: 'ev-1', title: 'Sprint Review', date: '2026-12-28', time: '10:30', color: '#EF4444', notes: 'Walk through Q4 goals' },
      { id: 'ev-2', title: 'Gym Session', date: '2026-12-28', time: '18:00', color: '#0EA5E9', notes: 'Upper body focus' },
      { id: 'ev-3', title: 'Lunch with Maya', date: '2026-12-29', time: '13:00', color: '#10B981', notes: 'Corner bakery' },
      { id: 'ev-4', title: 'Budget Check-in', date: '2026-12-30', time: '20:00', color: '#7C3AED', notes: 'Close December ledger' },
    ],
    alarms: [
      { id: 'al-1', time: '06:45', label: 'Morning Run', enabled: true, ringtoneId: 'rt-1', repeatDays: ['Mon', 'Wed', 'Fri'] },
      { id: 'al-2', time: '07:30', label: 'Weekday Start', enabled: true, ringtoneId: 'rt-2', repeatDays: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri'] },
      { id: 'al-3', time: '22:30', label: 'Wind Down', enabled: false, ringtoneId: 'rt-1', repeatDays: ['Daily'] },
    ],
    ringtones: [
      { id: 'rt-1', name: 'Soft Chime', sourceTrackTitle: 'Built-in Tone', startSeconds: 0, endSeconds: 15, isDefault: true },
      { id: 'rt-2', name: 'Warm Rise', sourceTrackTitle: 'Built-in Tone', startSeconds: 0, endSeconds: 18, isDefault: false },
    ],
    tracks: [
      {
        id: 'tr-1',
        title: 'Midnight Drift',
        artist: 'Kaito Lane',
        album: 'Quiet Hours',
        durationSeconds: 184,
        folderPath: '/Music/LoFi',
        artworkUrl: makeArtworkSvg('#1E1B4B', '#7C3AED', '#DDD6FE', '#EF4444'),
        synthPreset: 0,
      },
      {
        id: 'tr-2',
        title: 'Paper Planes',
        artist: 'Nora Hayes',
        album: 'Northside Sketches',
        durationSeconds: 212,
        folderPath: '/Music/Indie',
        artworkUrl: makeArtworkSvg('#0C4A6E', '#38BDF8', '#E0F2FE', '#0EA5E9'),
        synthPreset: 1,
      },
      {
        id: 'tr-3',
        title: 'Glass Harbor',
        artist: 'Taro Sato',
        album: 'Tidal Tape',
        durationSeconds: 165,
        folderPath: '/Music/Ambient',
        artworkUrl: makeArtworkSvg('#7F1D1D', '#EF4444', '#FEE2E2', '#F59E0B'),
        synthPreset: 2,
      },
      {
        id: 'tr-4',
        title: 'Raw Demo 04',
        artist: 'Unknown Artist',
        album: 'Voice Notes',
        durationSeconds: 142,
        folderPath: '/Music/Demos',
        // Intentionally no artwork to showcase minimal music-note center fallback
        synthPreset: 3,
      },
    ],
    playlists: [
      { id: 'pl-1', name: 'Focus Rotation', trackIds: ['tr-1', 'tr-3'] },
      { id: 'pl-2', name: 'Evening Walk', trackIds: ['tr-2'] },
    ],
  };
}

export function loadState(): QanState {
  const fallback = createDefaultState();
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return fallback;
    const parsed = JSON.parse(raw) as Partial<QanState>;
    return {
      ...fallback,
      ...parsed,
      appStars: parsed.appStars ?? fallback.appStars,
      apps: fallback.apps,
      heatmapDays: fallback.heatmapDays,
      // Re-attach synth tracks if none persisted or keep persisted tracks minus ephemeral blob URLs
      tracks: Array.isArray(parsed.tracks) && parsed.tracks.length > 0
        ? parsed.tracks.filter((t) => !t.audioUrl?.startsWith('blob:'))
        : fallback.tracks,
    };
  } catch {
    return fallback;
  }
}

export function saveState(state: QanState): void {
  try {
    const serializable: QanState = {
      ...state,
      // Avoid persisting ephemeral object URLs
      tracks: state.tracks.map((t) => (t.audioUrl?.startsWith('blob:') ? { ...t, audioUrl: undefined } : t)),
    };
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(serializable));
  } catch {
    // Ignore storage quota errors gracefully
  }
}
