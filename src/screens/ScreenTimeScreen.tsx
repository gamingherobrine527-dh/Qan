import { ShieldCheck, SlidersHorizontal } from 'lucide-react';
import { RingBreakdown } from '../components/RingBreakdown';
import type { TrackedApp } from '../types';
import { formatMinutes } from '../utils/qanLogic';

interface ScreenTimeScreenProps {
  selectedApps: TrackedApp[];
  usageAccessGranted: boolean;
  onGrantUsageAccess: () => void;
  onChooseApps: () => void;
}

export function ScreenTimeScreen({
  selectedApps,
  usageAccessGranted,
  onGrantUsageAccess,
  onChooseApps,
}: ScreenTimeScreenProps) {
  const sortedApps = [...selectedApps].sort((a, b) => b.minutesToday - a.minutesToday);
  const totalMinutes = sortedApps.reduce((sum, a) => sum + a.minutesToday, 0);

  return (
    <div className="mx-auto min-h-screen w-full max-w-2xl px-5 pt-7 pb-28 sm:px-8">
      <div className="mb-6 flex items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-neutral-900">
            Screen Time
          </h1>
          <p className="mt-0.5 text-sm text-neutral-500">
            Today · <span className="tabular-nums">{formatMinutes(totalMinutes)}</span> tracked
          </p>
        </div>

        <button
          type="button"
          onClick={onChooseApps}
          className="inline-flex items-center gap-2 whitespace-nowrap shrink-0 rounded-xl border border-neutral-200 bg-white px-3.5 py-2 text-xs font-medium text-neutral-800 transition-colors hover:bg-neutral-50"
        >
          <SlidersHorizontal className="h-3.5 w-3.5" />
          Edit apps
        </button>
      </div>

      {/* Direct Grant Usage Access button if permission not yet enabled */}
      {!usageAccessGranted && (
        <div className="mb-6 flex flex-col justify-between gap-3 rounded-2xl border border-sky-200 bg-sky-50/70 p-4 sm:flex-row sm:items-center">
          <div>
            <p className="text-sm font-semibold text-neutral-900">
              Usage Access is off
            </p>
            <p className="mt-0.5 text-xs text-neutral-600">
              Enable access to fill the Instagram heatmap and live app totals.
            </p>
          </div>
          <button
            type="button"
            onClick={onGrantUsageAccess}
            data-testid="grant-usage-access-btn"
            className="inline-flex items-center justify-center gap-2 whitespace-nowrap shrink-0 rounded-xl bg-neutral-900 px-4 py-2.5 text-xs font-medium text-white transition-colors hover:bg-neutral-800"
          >
            <ShieldCheck className="h-4 w-4" />
            Grant Usage Access
          </button>
        </div>
      )}

      {/* Top: Ring Breakdown */}
      <div className="mb-8 flex justify-center py-2">
        <RingBreakdown
          apps={sortedApps}
          size={220}
          strokeWidth={26}
          onChooseApps={onChooseApps}
          showCenterHint={false}
        />
      </div>

      {/* Bottom: Vertical list of selected apps and usage times */}
      <section aria-label="Selected apps usage list">
        <h2 className="mb-3 font-display text-sm font-semibold text-neutral-900">
          Selected apps
        </h2>

        {sortedApps.length === 0 ? (
          <div className="rounded-2xl border border-dashed border-neutral-300 bg-white/80 p-8 text-center">
            <p className="text-sm text-neutral-600">No apps selected yet.</p>
            <button
              type="button"
              onClick={onChooseApps}
              className="mt-3 rounded-xl bg-neutral-900 px-4 py-2 text-xs font-medium text-white hover:bg-neutral-800"
            >
              Choose apps
            </button>
          </div>
        ) : (
          <ul className="divide-y divide-neutral-100 rounded-2xl border border-neutral-200 bg-white/95">
            {sortedApps.map((app) => {
              const pct = totalMinutes > 0 ? Math.round((app.minutesToday / totalMinutes) * 100) : 0;
              return (
                <li key={app.id} className="px-4 py-3.5">
                  <div className="flex items-center justify-between gap-4">
                    <div className="flex items-center gap-3 min-w-0">
                      <span
                        className="h-3 w-3 shrink-0 rounded-full"
                        style={{ backgroundColor: app.color }}
                        aria-hidden="true"
                      />
                      <div className="min-w-0">
                        <div className="truncate text-sm font-medium text-neutral-900">
                          {app.name}
                        </div>
                        <div className="truncate text-xs text-neutral-500">
                          {app.category} · {app.packageName}
                        </div>
                      </div>
                    </div>
                    <div className="text-right shrink-0">
                      <div className="tabular-nums text-sm font-semibold text-neutral-900">
                        {formatMinutes(app.minutesToday)}
                      </div>
                      <div className="tabular-nums text-xs text-neutral-500">{pct}%</div>
                    </div>
                  </div>
                  <div className="mt-2.5 h-1.5 w-full overflow-hidden rounded-full bg-neutral-100">
                    <div
                      className="h-full rounded-full transition-all duration-300"
                      style={{ width: `${pct}%`, backgroundColor: app.color }}
                    />
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </section>
    </div>
  );
}
