import { useState } from 'react';
import { Check, Pencil, Plus, SlidersHorizontal, Trash2, Volume2 } from 'lucide-react';
import type { RingtoneItem } from '../types';
import { ACCENT_OPTIONS } from '../utils/storage';
import { formatDuration } from '../utils/qanLogic';
import { synthEngine } from '../utils/audioEngine';

interface SettingsScreenProps {
  selectedAppCount: number;
  smsTrackingEnabled: boolean;
  accentColor: string;
  ringtones: RingtoneItem[];
  onEditApps: () => void;
  onToggleSmsTracking: (enabled: boolean) => void;
  onChangeAccentColor: (hex: string) => void;
  onAddRingtone: (name: string) => void;
  onRenameRingtone: (id: string, name: string) => void;
  onDeleteRingtone: (id: string) => void;
}

export function SettingsScreen({
  selectedAppCount,
  smsTrackingEnabled,
  accentColor,
  ringtones,
  onEditApps,
  onToggleSmsTracking,
  onChangeAccentColor,
  onAddRingtone,
  onRenameRingtone,
  onDeleteRingtone,
}: SettingsScreenProps) {
  const [newToneName, setNewToneName] = useState('');
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editingName, setEditingName] = useState('');

  const handleAddTone = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newToneName.trim()) return;
    onAddRingtone(newToneName.trim());
    setNewToneName('');
  };

  const commitRename = (id: string) => {
    if (editingName.trim()) {
      onRenameRingtone(id, editingName.trim());
    }
    setEditingId(null);
  };

  return (
    <div className="mx-auto min-h-screen w-full max-w-2xl px-5 pt-7 pb-28 sm:px-8">
      <div className="mb-6 flex items-center gap-3.5">
        <img
          src="/assets/qan-icon.png"
          alt="Qan"
          className="h-11 w-11 rounded-2xl border border-neutral-200 object-cover"
        />
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-neutral-900">
            Settings
          </h1>
          <p className="text-xs text-neutral-500">Hold for Shortcuts</p>
        </div>
      </div>

      {/* Touch Grid Accent Palette */}
      <section aria-label="Background accent color" className="mb-5 rounded-2xl border border-neutral-200 bg-white/95 p-4">
        <h2 className="font-display text-sm font-semibold text-neutral-900">
          Touch Grid Accent
        </h2>
        <p className="mt-0.5 text-xs text-neutral-500">
          Customize the interactive white-mode grid ripple color.
        </p>

        <div className="mt-4 grid grid-cols-3 gap-2.5 sm:grid-cols-6">
          {ACCENT_OPTIONS.map((opt) => {
            const active = accentColor.toLowerCase() === opt.hex.toLowerCase();
            return (
              <button
                key={opt.id}
                type="button"
                onClick={() => onChangeAccentColor(opt.hex)}
                aria-label={`Select ${opt.name} accent`}
                aria-pressed={active}
                data-testid={`accent-${opt.id}`}
                className={`flex flex-col items-center gap-1.5 rounded-xl border p-2.5 transition-colors ${
                  active ? 'border-neutral-900 bg-neutral-50' : 'border-neutral-200 hover:bg-neutral-50'
                }`}
              >
                <span
                  className="flex h-7 w-7 items-center justify-center rounded-full text-white"
                  style={{ backgroundColor: opt.hex }}
                >
                  {active && <Check className="h-4 w-4" strokeWidth={2.5} />}
                </span>
                <span className="text-[11px] font-medium text-neutral-700">{opt.name}</span>
              </button>
            );
          })}
        </div>
      </section>

      {/* Tracked Screen Time Apps */}
      <section className="mb-5 flex items-center justify-between gap-4 rounded-2xl border border-neutral-200 bg-white/95 p-4">
        <div>
          <h2 className="font-display text-sm font-semibold text-neutral-900">
            Screen Time Apps
          </h2>
          <p className="mt-0.5 tabular-nums text-xs text-neutral-500">
            {selectedAppCount} apps shown in the Ring Breakdown
          </p>
        </div>
        <button
          type="button"
          onClick={onEditApps}
          className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-neutral-900 px-3.5 py-2 text-xs font-medium text-white hover:bg-neutral-800"
        >
          <SlidersHorizontal className="h-3.5 w-3.5" />
          Edit apps
        </button>
      </section>

      {/* Optional SMS Tracking */}
      <section className="mb-5 flex items-center justify-between gap-4 rounded-2xl border border-neutral-200 bg-white/95 p-4">
        <div>
          <h2 className="font-display text-sm font-semibold text-neutral-900">
            Local SMS Finance Tracking
          </h2>
          <p className="mt-0.5 text-xs text-neutral-500">
            Only parses bank and UPI messages on-device when enabled.
          </p>
        </div>
        <button
          type="button"
          role="switch"
          aria-checked={smsTrackingEnabled}
          aria-label="Toggle local SMS finance tracking"
          onClick={() => onToggleSmsTracking(!smsTrackingEnabled)}
          className={`relative h-7 w-12 shrink-0 rounded-full transition-colors ${
            smsTrackingEnabled ? 'bg-neutral-900' : 'bg-neutral-200'
          }`}
        >
          <span
            className={`block h-5 w-5 rounded-full bg-white shadow transition-transform ${
              smsTrackingEnabled ? 'translate-x-6' : 'translate-x-1'
            }`}
          />
        </button>
      </section>

      {/* Manage Saved Alarm Ringtones */}
      <section aria-label="Saved alarm ringtones" className="rounded-2xl border border-neutral-200 bg-white/95 p-4">
        <h2 className="font-display text-sm font-semibold text-neutral-900">
          Alarm Ringtones
        </h2>
        <p className="mt-0.5 text-xs text-neutral-500">
          Add, rename, or remove saved alarm tones. Trim tracks from the Music screen.
        </p>

        <form onSubmit={handleAddTone} className="mt-3 flex gap-2">
          <input
            type="text"
            value={newToneName}
            onChange={(e) => setNewToneName(e.target.value)}
            placeholder="New ringtone name"
            aria-label="New ringtone name"
            className="min-w-0 flex-1 rounded-xl border border-neutral-200 bg-neutral-50 px-3 py-2 text-sm focus:border-neutral-900 focus:outline-none"
          />
          <button
            type="submit"
            className="inline-flex items-center gap-1 whitespace-nowrap shrink-0 rounded-xl bg-neutral-900 px-3.5 py-2 text-xs font-medium text-white hover:bg-neutral-800"
          >
            <Plus className="h-3.5 w-3.5" />
            Add
          </button>
        </form>

        <ul className="mt-3 divide-y divide-neutral-100">
          {ringtones.map((rt) => (
            <li key={rt.id} className="flex items-center justify-between gap-2 py-2.5">
              <div className="flex min-w-0 flex-1 items-center gap-2.5">
                <button
                  type="button"
                  onClick={() => synthEngine.playPreviewChime()}
                  aria-label={`Preview ${rt.name}`}
                  className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-neutral-100 text-neutral-700 hover:bg-neutral-200"
                >
                  <Volume2 className="h-3.5 w-3.5" />
                </button>
                {editingId === rt.id ? (
                  <input
                    type="text"
                    value={editingName}
                    onChange={(e) => setEditingName(e.target.value)}
                    onBlur={() => commitRename(rt.id)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter') commitRename(rt.id);
                    }}
                    autoFocus
                    className="min-w-0 flex-1 rounded-lg border border-neutral-900 px-2 py-1 text-sm focus:outline-none"
                  />
                ) : (
                  <div className="min-w-0">
                    <div className="truncate text-sm font-medium text-neutral-900">{rt.name}</div>
                    <div className="tabular-nums text-xs text-neutral-500">
                      {rt.sourceTrackTitle} · {formatDuration(rt.startSeconds)}–{formatDuration(rt.endSeconds)}
                    </div>
                  </div>
                )}
              </div>

              <div className="flex items-center gap-1 shrink-0">
                <button
                  type="button"
                  onClick={() => {
                    setEditingId(rt.id);
                    setEditingName(rt.name);
                  }}
                  aria-label={`Rename ${rt.name}`}
                  className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-500 hover:bg-neutral-100 hover:text-neutral-900"
                >
                  <Pencil className="h-3.5 w-3.5" />
                </button>
                {!rt.isDefault && (
                  <button
                    type="button"
                    onClick={() => onDeleteRingtone(rt.id)}
                    aria-label={`Delete ${rt.name}`}
                    className="flex h-8 w-8 items-center justify-center rounded-lg text-neutral-500 hover:bg-red-50 hover:text-red-600"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
