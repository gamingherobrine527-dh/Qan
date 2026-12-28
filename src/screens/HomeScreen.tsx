import { ArrowDownLeft, ArrowUpRight } from 'lucide-react';
import { ActivityHeatmap } from '../components/ActivityHeatmap';
import { HalfVinylPlayer } from '../components/HalfVinylPlayer';
import { RingBreakdown } from '../components/RingBreakdown';
import type { AudioTrack, HeatmapDay, TrackedApp } from '../types';
import { formatCurrency } from '../utils/qanLogic';

interface HomeScreenProps {
  heatmapDays: HeatmapDay[];
  usageAccessGranted: boolean;
  selectedApps: TrackedApp[];
  monthlyReceived: number;
  monthlySpent: number;
  currentTrack: AudioTrack;
  isPlaying: boolean;
  currentTime: number;
  duration: number;
  onChooseApps: () => void;
  onOpenScreenTime: () => void;
  onOpenFinance: (focus?: 'received' | 'spent') => void;
  onTogglePlay: () => void;
  onPrevTrack: () => void;
  onNextTrack: () => void;
  onSeekDelta: (deltaSeconds: number) => void;
}

export function HomeScreen({
  heatmapDays,
  usageAccessGranted,
  selectedApps,
  monthlyReceived,
  monthlySpent,
  currentTrack,
  isPlaying,
  currentTime,
  duration,
  onChooseApps,
  onOpenScreenTime,
  onOpenFinance,
  onTogglePlay,
  onPrevTrack,
  onNextTrack,
  onSeekDelta,
}: HomeScreenProps) {
  return (
    <div className="mx-auto flex min-h-screen w-full max-w-xl flex-col justify-between gap-4 px-5 pt-5 pb-24 sm:px-6 sm:pt-6">
      {/* Row 1 — Activity Heatmap */}
      <ActivityHeatmap
        days={heatmapDays}
        hasSelectedApps={selectedApps.length > 0}
        onChooseApps={onChooseApps}
      />

      {/* Row 2 — Screen Time Ring (Left) + Monthly Finance Cards (Right) */}
      <section
        aria-label="Screen time and monthly finance"
        className="grid grid-cols-2 items-center gap-4 sm:gap-6"
      >
        <div className="flex items-center justify-center">
          <RingBreakdown
            apps={selectedApps}
            onChooseApps={onChooseApps}
            onLongPress={onOpenScreenTime}
          />
        </div>

        <div className="flex h-full flex-col justify-center gap-3.5 sm:gap-4">
          <button
            type="button"
            onClick={() => onOpenFinance('received')}
            data-testid="home-received-card"
            className="flex min-h-[92px] sm:min-h-[104px] w-full flex-col justify-between rounded-2xl border border-neutral-200/90 bg-neutral-100/85 p-4 text-left transition-all duration-150 hover:border-neutral-300 hover:bg-neutral-100 active:scale-[0.985] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-medium text-neutral-600">
                Money Received
              </span>
              <ArrowDownLeft className="h-4 w-4 shrink-0 text-emerald-600" strokeWidth={2} />
            </div>
            <span className="tabular-nums font-display text-xl sm:text-2xl font-bold tracking-tight text-neutral-900">
              {formatCurrency(monthlyReceived)}
            </span>
          </button>

          <button
            type="button"
            onClick={() => onOpenFinance('spent')}
            data-testid="home-spent-card"
            className="flex min-h-[92px] sm:min-h-[104px] w-full flex-col justify-between rounded-2xl border border-neutral-200/90 bg-neutral-100/85 p-4 text-left transition-all duration-150 hover:border-neutral-300 hover:bg-neutral-100 active:scale-[0.985] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-medium text-neutral-600">
                Money Spent
              </span>
              <ArrowUpRight className="h-4 w-4 shrink-0 text-red-500" strokeWidth={2} />
            </div>
            <span className="tabular-nums font-display text-xl sm:text-2xl font-bold tracking-tight text-neutral-900">
              {formatCurrency(monthlySpent)}
            </span>
          </button>
        </div>
      </section>

      {/* Row 3 — Half-Circle Interactive Vinyl Disc Music Player */}
      <HalfVinylPlayer
        track={currentTrack}
        isPlaying={isPlaying}
        currentTime={currentTime}
        duration={duration}
        onTogglePlay={onTogglePlay}
        onPrev={onPrevTrack}
        onNext={onNextTrack}
        onSeekDelta={onSeekDelta}
      />
    </div>
  );
}
