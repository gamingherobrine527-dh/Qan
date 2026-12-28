import { useEffect, useMemo, useState } from 'react';
import { Check, Search, Star, X } from 'lucide-react';
import type { TrackedApp } from '../types';
import { formatMinutes } from '../utils/qanLogic';

interface AppSelectorModalProps {
  open: boolean;
  apps: TrackedApp[];
  selectedAppIds: string[];
  appStars: Record<string, number>;
  onToggleApp: (appId: string) => void;
  onSetAppStars: (appId: string, stars: number) => void;
  onClose: () => void;
}

export function AppSelectorModal({
  open,
  apps,
  selectedAppIds,
  appStars,
  onToggleApp,
  onSetAppStars,
  onClose,
}: AppSelectorModalProps) {
  const [query, setQuery] = useState('');

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open, onClose]);

  const filteredApps = useMemo(() => {
    const q = query.trim().toLowerCase();
    const list = q
      ? apps.filter(
          (app) =>
            app.name.toLowerCase().includes(q) ||
            app.category.toLowerCase().includes(q) ||
            app.packageName.toLowerCase().includes(q),
        )
      : apps;

    // Show starred apps first, then selected, then alphabetical
    return [...list].sort((a, b) => {
      const sa = appStars[a.id] ?? 0;
      const sb = appStars[b.id] ?? 0;
      if (sb !== sa) return sb - sa;
      const selA = selectedAppIds.includes(a.id) ? 1 : 0;
      const selB = selectedAppIds.includes(b.id) ? 1 : 0;
      if (selB !== selA) return selB - selA;
      return a.name.localeCompare(b.name);
    });
  }, [apps, query, appStars, selectedAppIds]);

  const starredCount = useMemo(
    () => selectedAppIds.filter((id) => (appStars[id] ?? 0) > 0).length,
    [selectedAppIds, appStars],
  );

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/35 p-4"
      role="dialog"
      aria-modal="true"
      aria-label="Choose apps to track"
    >
      <div className="flex max-h-[82vh] w-full max-w-md flex-col rounded-3xl border border-neutral-200 bg-white p-5 sm:p-6 shadow-2xl">
        <div className="mb-3 flex items-center justify-between gap-4">
          <div>
            <h2 className="font-display text-lg font-semibold text-neutral-900">
              Choose apps
            </h2>
            <p className="text-xs text-neutral-500">
              Select apps and assign 1–3 stars to monitor them on the heatmap.
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close app selector"
            className="flex h-10 w-10 items-center justify-center rounded-full text-neutral-500 transition-colors hover:bg-neutral-100 hover:text-neutral-900"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Search input */}
        <div className="relative mb-3">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-neutral-400" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search installed apps..."
            aria-label="Search installed apps"
            data-testid="app-selector-search"
            className="w-full rounded-xl border border-neutral-200 bg-neutral-50 py-2.5 pl-9 pr-3 text-sm text-neutral-900 placeholder:text-neutral-400 focus:border-neutral-900 focus:bg-white focus:outline-none"
          />
        </div>

        <div className="flex-1 space-y-1.5 overflow-y-auto pr-1">
          {filteredApps.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-neutral-200 py-8 text-center text-xs text-neutral-500">
              No apps match &ldquo;{query}&rdquo;.
            </div>
          ) : (
            filteredApps.map((app) => {
              const selected = selectedAppIds.includes(app.id);
              const stars = appStars[app.id] ?? 0;

              return (
                <div
                  key={app.id}
                  className={`flex items-center justify-between gap-2 rounded-2xl border px-3 py-2.5 transition-colors ${
                    selected
                      ? 'border-neutral-900 bg-neutral-50'
                      : 'border-neutral-200/80 bg-white hover:bg-neutral-50/70'
                  }`}
                >
                  <button
                    type="button"
                    onClick={() => onToggleApp(app.id)}
                    aria-pressed={selected}
                    aria-label={`${selected ? 'Deselect' : 'Select'} ${app.name}`}
                    className="flex min-w-0 flex-1 items-center gap-3 text-left"
                  >
                    <span
                      className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-md border transition-colors ${
                        selected
                          ? 'border-neutral-900 bg-neutral-900 text-white'
                          : 'border-neutral-300 bg-white'
                      }`}
                    >
                      {selected && <Check className="h-3.5 w-3.5" strokeWidth={2.6} />}
                    </span>
                    <span
                      className="h-2.5 w-2.5 shrink-0 rounded-full"
                      style={{ backgroundColor: app.color }}
                      aria-hidden="true"
                    />
                    <div className="min-w-0">
                      <div className="truncate text-sm font-medium text-neutral-900">
                        {app.name}
                      </div>
                      <div className="tabular-nums text-[11px] text-neutral-500">
                        {app.category} · {formatMinutes(app.minutesToday)}
                      </div>
                    </div>
                  </button>

                  {/* 1–3 Star rating selector */}
                  <div className="flex shrink-0 items-center gap-0.5" aria-label={`${app.name} star rating`}>
                    {[1, 2, 3].map((level) => {
                      const filled = level <= stars;
                      return (
                        <button
                          key={level}
                          type="button"
                          onClick={() => onSetAppStars(app.id, stars === level ? 0 : level)}
                          aria-label={`Set ${app.name} to ${level} star${level > 1 ? 's' : ''}`}
                          aria-pressed={filled}
                          data-testid={`star-${app.id}-${level}`}
                          className="flex h-7 w-7 items-center justify-center rounded-lg transition-transform hover:scale-110 active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-amber-400"
                        >
                          <Star
                            className={`h-4 w-4 transition-colors ${
                              filled
                                ? 'fill-amber-400 text-amber-400'
                                : 'fill-transparent text-neutral-300 hover:text-amber-300'
                            }`}
                            strokeWidth={1.8}
                          />
                        </button>
                      );
                    })}
                  </div>
                </div>
              );
            })
          )}
        </div>

        <div className="mt-4 flex items-center justify-between gap-3 border-t border-neutral-100 pt-3.5">
          <span className="tabular-nums text-xs text-neutral-500">
            {selectedAppIds.length} selected · {starredCount} starred
          </span>
          <button
            type="button"
            onClick={onClose}
            className="rounded-xl bg-neutral-900 px-5 py-2.5 text-sm font-medium text-white transition-colors hover:bg-neutral-800"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
}
