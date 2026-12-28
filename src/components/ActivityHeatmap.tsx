import { useMemo, useRef, useState } from 'react';
import { LayoutGrid } from 'lucide-react';
import type { HeatmapDay } from '../types';
import {
  HEATMAP_LEGEND_SWATCHES,
  computeHeatmapStreaks,
  formatHeatmapDuration,
  getHeatmapColor,
} from '../utils/qanLogic';

interface ActivityHeatmapProps {
  days: HeatmapDay[];
  hasSelectedApps: boolean;
  onChooseApps: () => void;
}

const MONTHS_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

/** Converts JS UTC weekday (0=Sun..6=Sat) to Mon-start index (0=Mon..6=Sun). */
function toMonRowIndex(dateKey: string): number {
  const dow = new Date(`${dateKey}T12:00:00Z`).getUTCDay();
  return (dow + 6) % 7;
}

function triggerHaptic(): void {
  if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
    navigator.vibrate(8);
  }
}

export function ActivityHeatmap({
  days,
  hasSelectedApps,
  onChooseApps,
}: ActivityHeatmapProps) {
  const gridContainerRef = useRef<HTMLDivElement | null>(null);
  const [activeIndex, setActiveIndex] = useState<number | null>(null);
  const [isScrubbing, setIsScrubbing] = useState(false);

  // Organize days into Mon-Sun columns (7 rows per column)
  const { columns, monthLabels, streaks } = useMemo(() => {
    if (days.length === 0) {
      return {
        columns: [] as (HeatmapDay & { flatIndex: number })[][],
        monthLabels: [] as { colIndex: number; label: string }[],
        streaks: { currentStreak: 0, longestStreak: 0, activeDays: 0 },
      };
    }

    const leadingEmpty = toMonRowIndex(days[0].dateKey);
    const padded: ((HeatmapDay & { flatIndex: number }) | null)[] = [
      ...Array.from({ length: leadingEmpty }, () => null),
      ...days.map((d, flatIndex) => ({ ...d, flatIndex })),
    ];

    const cols: ((HeatmapDay & { flatIndex: number }) | null)[][] = [];
    for (let i = 0; i < padded.length; i += 7) {
      const slice = padded.slice(i, i + 7);
      while (slice.length < 7) slice.push(null);
      cols.push(slice);
    }

    const labels: { colIndex: number; label: string }[] = [];
    let lastMonth = -1;
    cols.forEach((col, colIndex) => {
      const firstReal = col.find((c) => c !== null);
      if (!firstReal) return;
      const month = Number.parseInt(firstReal.dateKey.slice(5, 7), 10) - 1;
      if (month !== lastMonth) {
        // Avoid crowding adjacent labels within 2 columns
        if (labels.length === 0 || colIndex - labels[labels.length - 1].colIndex >= 2) {
          labels.push({ colIndex, label: MONTHS_SHORT[month] });
          lastMonth = month;
        }
      }
    });

    return {
      columns: cols as (HeatmapDay & { flatIndex: number })[][],
      monthLabels: labels,
      streaks: computeHeatmapStreaks(days),
    };
  }, [days]);

  const activeDay = activeIndex !== null ? days[activeIndex] ?? null : null;

  // Compute tooltip column position % so it floats directly above the active tile without overflowing
  const activePos = useMemo(() => {
    if (activeIndex === null) return null;
    for (let c = 0; c < columns.length; c += 1) {
      for (let r = 0; r < 7; r += 1) {
        const cell = columns[c][r];
        if (cell && cell.flatIndex === activeIndex) {
          return { col: c, row: r, totalCols: columns.length };
        }
      }
    }
    return null;
  }, [activeIndex, columns]);

  // Strict Initial Empty State when no apps are selected yet
  if (!hasSelectedApps) {
    return (
      <section
        aria-label="Activity heatmap empty state"
        data-testid="heatmap-empty-state"
        className="w-full rounded-3xl border border-neutral-200/90 bg-white/95 px-6 py-9 text-center shadow-[0_1px_3px_rgba(0,0,0,0.03)]"
      >
        <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-2xl bg-neutral-100 text-neutral-600">
          <LayoutGrid className="h-5 w-5" strokeWidth={1.9} />
        </div>
        <h2 className="mt-3 font-display text-base font-semibold text-neutral-900">
          Apps not selected
        </h2>
        <button
          type="button"
          onClick={onChooseApps}
          data-testid="heatmap-choose-apps-btn"
          className="mt-4 inline-flex items-center justify-center rounded-xl bg-neutral-900 px-5 py-2.5 text-xs font-semibold text-white transition-colors hover:bg-neutral-800 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900 focus-visible:ring-offset-2"
        >
          Choose apps
        </button>
      </section>
    );
  }

  const selectTileFromPoint = (clientX: number, clientY: number) => {
    const el = document.elementFromPoint(clientX, clientY) as HTMLElement | null;
    const tile = el?.closest('[data-day-index]') as HTMLElement | null;
    if (!tile) return;
    const raw = tile.dataset.dayIndex;
    if (raw === undefined) return;
    const idx = Number.parseInt(raw, 10);
    if (!Number.isFinite(idx)) return;
    setActiveIndex((prev) => {
      if (prev !== idx) triggerHaptic();
      return idx;
    });
  };

  return (
    <section
      aria-label="Activity heatmap"
      data-testid="heatmap-card"
      className="w-full rounded-3xl border border-neutral-200/90 bg-white/95 p-4 sm:p-5 shadow-[0_1px_4px_rgba(0,0,0,0.03)] select-none"
    >
      {/* Top Header — soft streak pill + big day count left, Longest & Active right */}
      <div className="mb-6 flex items-end justify-between gap-4">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-neutral-100 px-2.5 py-1 text-[11px] font-medium text-neutral-600">
            <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" aria-hidden="true" />
            Current streak
          </span>
          <div className="mt-1.5 font-display text-3xl sm:text-[34px] font-bold leading-none tracking-tight text-neutral-900 tabular-nums">
            {streaks.currentStreak} days
          </div>
        </div>

        <div className="flex items-center gap-5 pb-0.5 text-right">
          <div>
            <div className="text-[11px] font-medium text-neutral-500">Longest</div>
            <div className="font-display text-lg font-bold leading-tight text-neutral-900 tabular-nums">
              {streaks.longestStreak}d
            </div>
          </div>
          <div>
            <div className="text-[11px] font-medium text-neutral-500">Active</div>
            <div className="font-display text-lg font-bold leading-tight text-neutral-900 tabular-nums">
              {streaks.activeDays}d
            </div>
          </div>
        </div>
      </div>

      {/* 7-Row SwiftPieces Heatmap with month header + Mon/Wed/Fri labels + interactive scrub */}
      <div className="relative pt-1">
        {/* Month labels row */}
        <div className="mb-1.5 flex pl-[30px]">
          <div
            className="relative grid flex-1"
            style={{ gridTemplateColumns: `repeat(${columns.length}, minmax(0, 1fr))` }}
          >
            {monthLabels.map((m) => (
              <span
                key={`${m.label}-${m.colIndex}`}
                className="text-[11px] font-medium text-neutral-400"
                style={{ gridColumnStart: m.colIndex + 1, gridColumnEnd: m.colIndex + 3 }}
              >
                {m.label}
              </span>
            ))}
          </div>
        </div>

        <div className="flex items-stretch gap-1.5">
          {/* Day labels on the left: Mon, Wed, Fri */}
          <div className="grid w-[24px] shrink-0 grid-rows-7 gap-[3px] text-[10px] font-medium text-neutral-400 leading-none">
            <span className="flex items-center">Mon</span>
            <span />
            <span className="flex items-center">Wed</span>
            <span />
            <span className="flex items-center">Fri</span>
            <span />
            <span />
          </div>

          {/* Interactive 7-row tile grid */}
          <div
            ref={gridContainerRef}
            data-testid="activity-heatmap-grid"
            className="relative grid flex-1 gap-[3px] touch-none"
            style={{ gridTemplateColumns: `repeat(${columns.length}, minmax(0, 1fr))` }}
            onPointerDown={(e) => {
              e.currentTarget.setPointerCapture(e.pointerId);
              setIsScrubbing(true);
              selectTileFromPoint(e.clientX, e.clientY);
            }}
            onPointerMove={(e) => {
              if (!isScrubbing) return;
              selectTileFromPoint(e.clientX, e.clientY);
            }}
            onPointerUp={() => setIsScrubbing(false)}
            onPointerCancel={() => setIsScrubbing(false)}
            onPointerLeave={() => {
              if (!isScrubbing) setActiveIndex(null);
            }}
          >
            {/* Floating white pill tooltip anchored directly above the active tile */}
            {activeDay && activePos && (
              <div
                role="status"
                aria-live="polite"
                data-testid="heatmap-callout"
                className="pointer-events-none absolute z-30 flex items-center gap-2 whitespace-nowrap rounded-full border border-neutral-200/90 bg-white px-3 py-1 text-[11px] shadow-[0_8px_22px_rgba(0,0,0,0.14)]"
                style={{
                  left: `clamp(80px, ${((activePos.col + 0.5) / Math.max(1, activePos.totalCols)) * 100}%, calc(100% - 80px))`,
                  top:
                    activePos.row === 0
                      ? '-20px'
                      : `calc(${(activePos.row / 7) * 100}% - 10px)`,
                  transform: 'translate(-50%, -100%)',
                }}
              >
                <span className="font-semibold text-neutral-900">{activeDay.label}</span>
                <span className="text-neutral-300" aria-hidden="true">·</span>
                <span className="tabular-nums font-medium text-neutral-600">
                  {formatHeatmapDuration(activeDay.minutes)}
                </span>
              </div>
            )}

            {columns.map((col, colIndex) => (
              <div key={colIndex} className="grid grid-rows-7 gap-[3px]">
                {col.map((cell, rowIndex) => {
                  if (!cell) {
                    return <div key={`empty-${colIndex}-${rowIndex}`} className="aspect-square w-full" />;
                  }
                  const isActive = activeIndex === cell.flatIndex;
                  const bg = getHeatmapColor(cell.minutes);
                  const isNormalPale = cell.minutes > 0 && cell.minutes <= 60;

                  return (
                    <button
                      key={cell.dateKey}
                      type="button"
                      data-day-index={cell.flatIndex}
                      onClick={() => {
                        setActiveIndex(cell.flatIndex);
                        triggerHaptic();
                      }}
                      onFocus={() => setActiveIndex(cell.flatIndex)}
                      aria-label={`${cell.label}: ${formatHeatmapDuration(cell.minutes)}`}
                      className={`aspect-square w-full rounded-[3.5px] sm:rounded-[4px] transition-transform duration-100 focus-visible:outline-none ${
                        isActive
                          ? 'relative z-20 scale-[1.22] ring-[1.75px] ring-neutral-900 ring-offset-1 shadow-sm'
                          : 'hover:scale-[1.1]'
                      } ${isNormalPale ? 'border border-neutral-200/80' : ''}`}
                      style={{ backgroundColor: bg }}
                    />
                  );
                })}
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Bottom-right Legend: Less -> 5 tiny swatches -> More */}
      <div className="mt-3 flex items-center justify-end gap-1.5" aria-label="Usage intensity legend">
        <span className="text-[11px] font-medium text-neutral-400">Less</span>
        {HEATMAP_LEGEND_SWATCHES.map((swatch) => (
          <span
            key={swatch}
            className="h-2.5 w-2.5 rounded-[3px] border border-black/5"
            style={{ backgroundColor: swatch }}
            aria-hidden="true"
          />
        ))}
        <span className="text-[11px] font-medium text-neutral-400">More</span>
      </div>
    </section>
  );
}
