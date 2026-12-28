import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { AppSelectorModal } from './components/AppSelectorModal';
import { FanStackNav } from './components/FanStackNav';
import { TouchGridCanvas } from './components/TouchGridCanvas';
import { CalendarScreen } from './screens/CalendarScreen';
import { FinanceScreen } from './screens/FinanceScreen';
import { HomeScreen } from './screens/HomeScreen';
import { MusicScreen } from './screens/MusicScreen';
import { ScreenTimeScreen } from './screens/ScreenTimeScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import type { AudioTrack, CalendarEvent, FinanceTransaction, NavRoute, QanState } from './types';
import { synthEngine } from './utils/audioEngine';
import {
  aggregateDailyUsageMinutes,
  clampPlaybackTime,
  computeMonthlyTotals,
  shouldIncludeAudioTrack,
} from './utils/qanLogic';
import { loadState, saveState } from './utils/storage';

const CURRENT_MONTH = '2026-12';

export default function App() {
  const [state, setState] = useState<QanState>(() => loadState());
  const [route, setRoute] = useState<NavRoute>('home');
  const [financeInitialFilter, setFinanceInitialFilter] = useState<'all' | 'received' | 'spent'>('all');
  const [appSelectorOpen, setAppSelectorOpen] = useState(false);

  // Playback state shared between Home HalfVinylPlayer and MusicScreen
  const playableTracks = useMemo(
    () => state.tracks.filter(shouldIncludeAudioTrack),
    [state.tracks],
  );
  const [currentTrackId, setCurrentTrackId] = useState<string>(
    () => state.tracks[0]?.id ?? 'tr-1',
  );
  const [playNextQueue, setPlayNextQueue] = useState<string[]>([]);
  const [isPlaying, setIsPlaying] = useState(false);
  const [currentTime, setCurrentTime] = useState(0);
  const audioElRef = useRef<HTMLAudioElement | null>(null);

  const currentTrack = useMemo(
    () => playableTracks.find((t) => t.id === currentTrackId) ?? playableTracks[0] ?? state.tracks[0],
    [playableTracks, currentTrackId, state.tracks],
  );

  // Persist state in localStorage
  useEffect(() => {
    saveState(state);
  }, [state]);

  // Keep HTMLAudioElement in sync for uploaded local audio files
  useEffect(() => {
    const audio = audioElRef.current;
    if (!audio || !currentTrack) return;

    if (currentTrack.audioUrl) {
      synthEngine.stop();
      if (audio.src !== currentTrack.audioUrl) {
        audio.src = currentTrack.audioUrl;
        audio.currentTime = 0;
      }
      if (isPlaying) {
        void audio.play().catch(() => {
          setIsPlaying(false);
        });
      } else {
        audio.pause();
      }
    } else {
      audio.pause();
      if (isPlaying) {
        synthEngine.start(currentTrack.synthPreset ?? 0);
      } else {
        synthEngine.stop();
      }
    }
  }, [currentTrack, isPlaying]);

  // Advance playback timer smoothly for built-in synth tracks
  useEffect(() => {
    if (!isPlaying || !currentTrack || currentTrack.audioUrl) return;
    const id = window.setInterval(() => {
      setCurrentTime((prev) => {
        if (prev + 0.25 >= currentTrack.durationSeconds) {
          return 0;
        }
        return prev + 0.25;
      });
    }, 250);
    return () => window.clearInterval(id);
  }, [isPlaying, currentTrack]);

  // Stop synth engine on unmount
  useEffect(() => {
    return () => {
      synthEngine.stop();
    };
  }, []);

  const selectedApps = useMemo(
    () => state.apps.filter((a) => state.selectedAppIds.includes(a.id)),
    [state.apps, state.selectedAppIds],
  );

  const aggregatedHeatmapDays = useMemo(() => {
    const minutesList = aggregateDailyUsageMinutes(
      state.apps,
      state.selectedAppIds,
      state.appStars,
      state.heatmapDays.length,
    );
    return state.heatmapDays.map((day, idx) => ({
      ...day,
      minutes: minutesList[idx] ?? 0,
    }));
  }, [state.apps, state.selectedAppIds, state.appStars, state.heatmapDays]);

  const monthlyTotals = useMemo(
    () => computeMonthlyTotals(state.transactions, CURRENT_MONTH),
    [state.transactions],
  );

  const handleToggleApp = useCallback((appId: string) => {
    setState((prev) => {
      const exists = prev.selectedAppIds.includes(appId);
      const nextStars = { ...prev.appStars };
      if (exists) {
        delete nextStars[appId];
      }
      return {
        ...prev,
        selectedAppIds: exists
          ? prev.selectedAppIds.filter((id) => id !== appId)
          : [...prev.selectedAppIds, appId],
        appStars: nextStars,
      };
    });
  }, []);

  const handleSetAppStars = useCallback((appId: string, stars: number) => {
    setState((prev) => {
      const nextStars = { ...prev.appStars };
      if (stars <= 0) {
        delete nextStars[appId];
      } else {
        nextStars[appId] = Math.min(3, stars);
      }
      const nextSelected =
        stars > 0 && !prev.selectedAppIds.includes(appId)
          ? [...prev.selectedAppIds, appId]
          : prev.selectedAppIds;
      return {
        ...prev,
        selectedAppIds: nextSelected,
        appStars: nextStars,
      };
    });
  }, []);

  const handleSelectTrack = useCallback((trackId: string) => {
    setCurrentTrackId(trackId);
    setCurrentTime(0);
    setIsPlaying(true);
  }, []);

  const handleNextTrack = useCallback(() => {
    if (playNextQueue.length > 0) {
      const [nextId, ...rest] = playNextQueue;
      setPlayNextQueue(rest);
      setCurrentTrackId(nextId);
      setCurrentTime(0);
      return;
    }
    const idx = playableTracks.findIndex((t) => t.id === currentTrack?.id);
    const next = playableTracks[(idx + 1) % Math.max(1, playableTracks.length)];
    if (next) {
      setCurrentTrackId(next.id);
      setCurrentTime(0);
    }
  }, [playableTracks, currentTrack, playNextQueue]);

  const handlePrevTrack = useCallback(() => {
    const idx = playableTracks.findIndex((t) => t.id === currentTrack?.id);
    const prevIdx = (idx - 1 + playableTracks.length) % Math.max(1, playableTracks.length);
    const prev = playableTracks[prevIdx];
    if (prev) {
      setCurrentTrackId(prev.id);
      setCurrentTime(0);
    }
  }, [playableTracks, currentTrack]);

  const handleSeekTo = useCallback(
    (timeSeconds: number) => {
      const dur = currentTrack?.durationSeconds ?? 1;
      const clamped = clampPlaybackTime(timeSeconds, dur);
      setCurrentTime(clamped);
      if (currentTrack?.audioUrl && audioElRef.current) {
        audioElRef.current.currentTime = clamped;
      }
    },
    [currentTrack],
  );

  const handleSeekDelta = useCallback(
    (deltaSeconds: number) => {
      setCurrentTime((prev) => {
        const dur = currentTrack?.durationSeconds ?? 1;
        const clamped = clampPlaybackTime(prev + deltaSeconds, dur);
        if (currentTrack?.audioUrl && audioElRef.current) {
          audioElRef.current.currentTime = clamped;
        }
        return clamped;
      });
    },
    [currentTrack],
  );

  const handleAddTransaction = useCallback((tx: Omit<FinanceTransaction, 'id'>) => {
    setState((prev) => ({
      ...prev,
      transactions: [{ ...tx, id: `tx-${Date.now()}` }, ...prev.transactions],
    }));
  }, []);

  const handleUpdateTransaction = useCallback((updated: FinanceTransaction) => {
    setState((prev) => ({
      ...prev,
      transactions: prev.transactions.map((t) => (t.id === updated.id ? updated : t)),
    }));
  }, []);

  const handleDeleteTransaction = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      transactions: prev.transactions.filter((t) => t.id !== id),
    }));
  }, []);

  const handleAddEvent = useCallback((ev: Omit<CalendarEvent, 'id'>) => {
    setState((prev) => ({
      ...prev,
      events: [...prev.events, { ...ev, id: `ev-${Date.now()}` }],
    }));
  }, []);

  const handleDeleteEvent = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      events: prev.events.filter((e) => e.id !== id),
    }));
  }, []);

  const handleRescheduleEvent = useCallback((id: string, newDate: string) => {
    setState((prev) => ({
      ...prev,
      events: prev.events.map((e) => (e.id === id ? { ...e, date: newDate } : e)),
    }));
  }, []);

  const handleImportLocalTrack = useCallback((track: AudioTrack) => {
    setState((prev) => ({
      ...prev,
      tracks: [track, ...prev.tracks],
    }));
    setCurrentTrackId(track.id);
    setCurrentTime(0);
    setIsPlaying(true);
  }, []);

  return (
    <div className="relative min-h-screen bg-white text-neutral-900">
      {/* Interactive Touch Grid canvas background (default accent #EF4444 red) */}
      <TouchGridCanvas accentColor={state.accentColor} />

      {/* Hidden HTML audio element for user-picked local audio files */}
      <audio
        ref={audioElRef}
        onTimeUpdate={(e) => {
          if (currentTrack?.audioUrl) {
            setCurrentTime(e.currentTarget.currentTime);
          }
        }}
        onEnded={handleNextTrack}
      />

      {/* Main content layer */}
      <main className="relative z-10 min-h-screen">
        {route === 'home' && currentTrack && (
          <HomeScreen
            heatmapDays={aggregatedHeatmapDays}
            usageAccessGranted={state.usageAccessGranted}
            selectedApps={selectedApps}
            monthlyReceived={monthlyTotals.received}
            monthlySpent={monthlyTotals.spent}
            currentTrack={currentTrack}
            isPlaying={isPlaying}
            currentTime={currentTime}
            duration={currentTrack.durationSeconds}
            onChooseApps={() => setAppSelectorOpen(true)}
            onOpenScreenTime={() => setRoute('screentime')}
            onOpenFinance={(focus) => {
              setFinanceInitialFilter(focus ?? 'all');
              setRoute('finance');
            }}
            onTogglePlay={() => setIsPlaying((p) => !p)}
            onPrevTrack={handlePrevTrack}
            onNextTrack={handleNextTrack}
            onSeekDelta={handleSeekDelta}
          />
        )}

        {route === 'screentime' && (
          <ScreenTimeScreen
            selectedApps={selectedApps}
            usageAccessGranted={state.usageAccessGranted}
            onGrantUsageAccess={() =>
              setState((prev) => ({ ...prev, usageAccessGranted: true }))
            }
            onChooseApps={() => setAppSelectorOpen(true)}
          />
        )}

        {route === 'finance' && (
          <FinanceScreen
            transactions={state.transactions}
            smsTrackingEnabled={state.smsTrackingEnabled}
            initialFilter={financeInitialFilter}
            onBack={() => setRoute('home')}
            onToggleSmsTracking={(enabled) =>
              setState((prev) => ({ ...prev, smsTrackingEnabled: enabled }))
            }
            onAddTransaction={handleAddTransaction}
            onUpdateTransaction={handleUpdateTransaction}
            onDeleteTransaction={handleDeleteTransaction}
          />
        )}

        {route === 'calendar' && (
          <CalendarScreen
            events={state.events}
            alarms={state.alarms}
            ringtones={state.ringtones}
            accentColor={state.accentColor}
            onAddEvent={handleAddEvent}
            onDeleteEvent={handleDeleteEvent}
            onReorderEvents={(events) => setState((prev) => ({ ...prev, events }))}
            onRescheduleEvent={handleRescheduleEvent}
            onAddAlarm={(alarm) =>
              setState((prev) => ({
                ...prev,
                alarms: [...prev.alarms, { ...alarm, id: `al-${Date.now()}` }],
              }))
            }
            onToggleAlarm={(id) =>
              setState((prev) => ({
                ...prev,
                alarms: prev.alarms.map((a) => (a.id === id ? { ...a, enabled: !a.enabled } : a)),
              }))
            }
            onUpdateAlarmRingtone={(id, ringtoneId) =>
              setState((prev) => ({
                ...prev,
                alarms: prev.alarms.map((a) => (a.id === id ? { ...a, ringtoneId } : a)),
              }))
            }
            onDeleteAlarm={(id) =>
              setState((prev) => ({
                ...prev,
                alarms: prev.alarms.filter((a) => a.id !== id),
              }))
            }
          />
        )}

        {route === 'music' && (
          <MusicScreen
            tracks={state.tracks}
            playlists={state.playlists}
            currentTrackId={currentTrack?.id ?? ''}
            isPlaying={isPlaying}
            currentTime={currentTime}
            duration={currentTrack?.durationSeconds ?? 1}
            onSelectTrack={handleSelectTrack}
            onTogglePlay={() => setIsPlaying((p) => !p)}
            onPrev={handlePrevTrack}
            onNext={handleNextTrack}
            onSeekTo={handleSeekTo}
            onPlayNext={(trackId) =>
              setPlayNextQueue((prev) => [trackId, ...prev.filter((id) => id !== trackId)])
            }
            onAddTrackToPlaylist={(trackId, playlistId) =>
              setState((prev) => ({
                ...prev,
                playlists: prev.playlists.map((pl) =>
                  pl.id === playlistId && !pl.trackIds.includes(trackId)
                    ? { ...pl, trackIds: [...pl.trackIds, trackId] }
                    : pl,
                ),
              }))
            }
            onCreatePlaylistAndAdd={(name, trackId) =>
              setState((prev) => ({
                ...prev,
                playlists: [
                  ...prev.playlists,
                  { id: `pl-${Date.now()}`, name, trackIds: [trackId] },
                ],
              }))
            }
            onSaveRingtone={(item) =>
              setState((prev) => ({
                ...prev,
                ringtones: [...prev.ringtones, { ...item, id: `rt-${Date.now()}` }],
              }))
            }
            onImportLocalTrack={handleImportLocalTrack}
          />
        )}

        {route === 'settings' && (
          <SettingsScreen
            selectedAppCount={state.selectedAppIds.length}
            smsTrackingEnabled={state.smsTrackingEnabled}
            accentColor={state.accentColor}
            ringtones={state.ringtones}
            onEditApps={() => setAppSelectorOpen(true)}
            onToggleSmsTracking={(enabled) =>
              setState((prev) => ({ ...prev, smsTrackingEnabled: enabled }))
            }
            onChangeAccentColor={(accentColor) =>
              setState((prev) => ({ ...prev, accentColor }))
            }
            onAddRingtone={(name) =>
              setState((prev) => ({
                ...prev,
                ringtones: [
                  ...prev.ringtones,
                  {
                    id: `rt-${Date.now()}`,
                    name,
                    sourceTrackTitle: 'Custom Tone',
                    startSeconds: 0,
                    endSeconds: 15,
                  },
                ],
              }))
            }
            onRenameRingtone={(id, name) =>
              setState((prev) => ({
                ...prev,
                ringtones: prev.ringtones.map((r) => (r.id === id ? { ...r, name } : r)),
              }))
            }
            onDeleteRingtone={(id) =>
              setState((prev) => ({
                ...prev,
                ringtones: prev.ringtones.filter((r) => r.id !== id),
              }))
            }
          />
        )}
      </main>

      {/* Completely transparent floating Fan Stack bottom navigation bar */}
      <FanStackNav
        activeRoute={route}
        accentColor={state.accentColor}
        onNavigate={setRoute}
      />

      {/* App selector modal — ONLY opened when user taps "Choose apps" or "Edit apps" */}
      <AppSelectorModal
        open={appSelectorOpen}
        apps={state.apps}
        selectedAppIds={state.selectedAppIds}
        appStars={state.appStars}
        onToggleApp={handleToggleApp}
        onSetAppStars={handleSetAppStars}
        onClose={() => setAppSelectorOpen(false)}
      />
    </div>
  );
}
