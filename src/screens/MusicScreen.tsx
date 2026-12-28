import { useRef, useState } from 'react';
import {
  FolderPlus,
  ListMusic,
  MoreVertical,
  Music,
  Pause,
  Play,
  SkipBack,
  SkipForward,
  Volume2,
  X,
} from 'lucide-react';
import type { AudioTrack, Playlist, RingtoneItem } from '../types';
import { formatDuration, shouldIncludeAudioTrack } from '../utils/qanLogic';
import { synthEngine } from '../utils/audioEngine';

interface MusicScreenProps {
  tracks: AudioTrack[];
  playlists: Playlist[];
  currentTrackId: string;
  isPlaying: boolean;
  currentTime: number;
  duration: number;
  onSelectTrack: (trackId: string) => void;
  onTogglePlay: () => void;
  onPrev: () => void;
  onNext: () => void;
  onSeekTo: (timeSeconds: number) => void;
  onPlayNext: (trackId: string) => void;
  onAddTrackToPlaylist: (trackId: string, playlistId: string) => void;
  onCreatePlaylistAndAdd: (name: string, trackId: string) => void;
  onSaveRingtone: (item: Omit<RingtoneItem, 'id'>) => void;
  onImportLocalTrack: (track: AudioTrack) => void;
}

export function MusicScreen({
  tracks,
  playlists,
  currentTrackId,
  isPlaying,
  currentTime,
  duration,
  onSelectTrack,
  onTogglePlay,
  onPrev,
  onNext,
  onSeekTo,
  onPlayNext,
  onAddTrackToPlaylist,
  onCreatePlaylistAndAdd,
  onSaveRingtone,
  onImportLocalTrack,
}: MusicScreenProps) {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [openMenuId, setOpenMenuId] = useState<string | null>(null);
  const [playlistModalTrack, setPlaylistModalTrack] = useState<AudioTrack | null>(null);
  const [newPlaylistName, setNewPlaylistName] = useState('');
  const [trimTrack, setTrimTrack] = useState<AudioTrack | null>(null);
  const [trimStart, setTrimStart] = useState(0);
  const [trimEnd, setTrimEnd] = useState(25);
  const [trimName, setTrimName] = useState('');
  const [importFeedback, setImportFeedback] = useState('');

  const filteredTracks = tracks.filter(shouldIncludeAudioTrack);
  const activeTrack = filteredTracks.find((t) => t.id === currentTrackId) ?? filteredTracks[0];

  const handleOpenTrimmer = (track: AudioTrack) => {
    setOpenMenuId(null);
    setTrimTrack(track);
    setTrimStart(0);
    setTrimEnd(Math.min(25, Math.max(5, Math.floor(track.durationSeconds))));
    setTrimName(track.title);
  };

  const handleSaveTrim = (e: React.FormEvent) => {
    e.preventDefault();
    if (!trimTrack) return;
    const safeStart = Math.max(0, Math.min(trimStart, trimTrack.durationSeconds - 2));
    const safeEnd = Math.max(safeStart + 2, Math.min(trimEnd, trimTrack.durationSeconds));
    onSaveRingtone({
      name: trimName.trim() || trimTrack.title,
      sourceTrackTitle: trimTrack.title,
      startSeconds: safeStart,
      endSeconds: safeEnd,
      audioUrl: trimTrack.audioUrl,
    });
    synthEngine.playPreviewChime();
    setTrimTrack(null);
    setImportFeedback(`Saved "${trimName.trim() || trimTrack.title}" to alarm ringtones.`);
  };

  const handleFilePick = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const url = URL.createObjectURL(file);
    const probe = new Audio();
    probe.src = url;
    probe.onloadedmetadata = () => {
      const dur = Number.isFinite(probe.duration) ? probe.duration : 0;
      const folderPath = (file as File & { webkitRelativePath?: string }).webkitRelativePath || '/Music/Imported';
      const candidate: AudioTrack = {
        id: `local-${Date.now()}`,
        title: file.name.replace(/\.[^.]+$/, ''),
        artist: 'Local Audio',
        album: 'Imported',
        durationSeconds: dur,
        folderPath,
        audioUrl: url,
      };
      if (!shouldIncludeAudioTrack(candidate)) {
        URL.revokeObjectURL(url);
        setImportFeedback(`Skipped "${file.name}" (shorter than 30s or in excluded system folder).`);
        return;
      }
      onImportLocalTrack(candidate);
      setImportFeedback(`Added "${candidate.title}" (${formatDuration(dur)}).`);
    };
    probe.onerror = () => {
      URL.revokeObjectURL(url);
      setImportFeedback(`Could not read audio metadata for "${file.name}".`);
    };
    e.target.value = '';
  };

  return (
    <div className="mx-auto min-h-screen w-full max-w-2xl px-5 pt-7 pb-28 sm:px-8">
      <div className="mb-6 flex items-center justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl font-bold tracking-tight text-neutral-900">
            Music
          </h1>
          <p className="mt-0.5 text-xs text-neutral-500">
            {filteredTracks.length} tracks · Clips under 30s & system folders excluded
          </p>
        </div>

        <div>
          <input
            ref={fileInputRef}
            type="file"
            accept="audio/*"
            onChange={handleFilePick}
            className="hidden"
          />
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-neutral-200 bg-white px-3.5 py-2 text-xs font-medium text-neutral-800 hover:bg-neutral-50"
          >
            <FolderPlus className="h-3.5 w-3.5" />
            Add file
          </button>
        </div>
      </div>

      {importFeedback && (
        <div className="mb-4 flex items-center justify-between gap-2 rounded-xl border border-neutral-200 bg-neutral-50 px-3.5 py-2.5 text-xs text-neutral-700">
          <span>{importFeedback}</span>
          <button type="button" onClick={() => setImportFeedback('')} aria-label="Dismiss notice">
            <X className="h-3.5 w-3.5 text-neutral-500" />
          </button>
        </div>
      )}

      {/* Now playing bar */}
      {activeTrack && (
        <section className="mb-6 rounded-2xl border border-neutral-200 bg-white/95 p-4">
          <div className="flex items-center gap-4">
            <div className="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-xl bg-neutral-900 text-white">
              {activeTrack.artworkUrl ? (
                <img src={activeTrack.artworkUrl} alt="" className="h-full w-full object-cover" />
              ) : (
                <Music className="h-6 w-6" />
              )}
            </div>
            <div className="min-w-0 flex-1">
              <div className="truncate font-display text-base font-semibold text-neutral-900">
                {activeTrack.title}
              </div>
              <div className="truncate text-xs text-neutral-500">
                {activeTrack.artist} · {activeTrack.album}
              </div>
              <div className="mt-2.5 flex items-center gap-2">
                <span className="tabular-nums text-[11px] text-neutral-500">{formatDuration(currentTime)}</span>
                <input
                  type="range"
                  min={0}
                  max={Math.max(1, duration)}
                  step={0.5}
                  value={Math.min(currentTime, duration)}
                  onChange={(e) => onSeekTo(Number(e.target.value))}
                  aria-label="Playback position"
                  className="h-1 flex-1 accent-neutral-900"
                />
                <span className="tabular-nums text-[11px] text-neutral-500">{formatDuration(duration)}</span>
              </div>
            </div>
          </div>

          <div className="mt-4 flex items-center justify-center gap-4">
            <button
              type="button"
              onClick={onPrev}
              aria-label="Previous track"
              className="flex h-10 w-10 items-center justify-center rounded-full border border-neutral-200 text-neutral-800 hover:bg-neutral-50"
            >
              <SkipBack className="h-4 w-4" />
            </button>
            <button
              type="button"
              onClick={onTogglePlay}
              aria-label={isPlaying ? 'Pause' : 'Play'}
              className="flex h-12 w-12 items-center justify-center rounded-full bg-neutral-900 text-white hover:bg-neutral-800"
            >
              {isPlaying ? <Pause className="h-5 w-5" /> : <Play className="h-5 w-5 translate-x-0.5" />}
            </button>
            <button
              type="button"
              onClick={onNext}
              aria-label="Next track"
              className="flex h-10 w-10 items-center justify-center rounded-full border border-neutral-200 text-neutral-800 hover:bg-neutral-50"
            >
              <SkipForward className="h-4 w-4" />
            </button>
          </div>
        </section>
      )}

      {/* Track list with 3-dot menu */}
      <section aria-label="Library tracks">
        <ul className="divide-y divide-neutral-100 rounded-2xl border border-neutral-200 bg-white/95">
          {filteredTracks.map((track) => {
            const isCurrent = track.id === activeTrack?.id;
            const menuOpen = openMenuId === track.id;

            return (
              <li key={track.id} className="relative flex items-center justify-between gap-3 px-4 py-3">
                <button
                  type="button"
                  onClick={() => onSelectTrack(track.id)}
                  className="flex min-w-0 flex-1 items-center gap-3 text-left"
                >
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-lg bg-neutral-100 text-neutral-600">
                    {track.artworkUrl ? (
                      <img src={track.artworkUrl} alt="" className="h-full w-full object-cover" />
                    ) : (
                      <Music className="h-4 w-4" />
                    )}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className={`truncate text-sm font-medium ${isCurrent ? 'text-red-600' : 'text-neutral-900'}`}>
                      {track.title}
                    </div>
                    <div className="truncate text-xs text-neutral-500">
                      {track.artist} · <span className="tabular-nums">{formatDuration(track.durationSeconds)}</span>
                    </div>
                  </div>
                </button>

                <div className="relative shrink-0">
                  <button
                    type="button"
                    onClick={() => setOpenMenuId(menuOpen ? null : track.id)}
                    aria-label={`More options for ${track.title}`}
                    aria-expanded={menuOpen}
                    data-testid={`track-menu-${track.id}`}
                    className="flex h-9 w-9 items-center justify-center rounded-full text-neutral-500 hover:bg-neutral-100 hover:text-neutral-900"
                  >
                    <MoreVertical className="h-4 w-4" />
                  </button>

                  {menuOpen && (
                    <div
                      role="menu"
                      className="absolute right-0 top-10 z-30 w-44 rounded-2xl border border-neutral-200 bg-white p-1.5 shadow-xl"
                    >
                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => {
                          onPlayNext(track.id);
                          setOpenMenuId(null);
                          setImportFeedback(`"${track.title}" queued to play next.`);
                        }}
                        className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-left text-xs font-medium text-neutral-800 hover:bg-neutral-100"
                      >
                        <SkipForward className="h-3.5 w-3.5 text-neutral-500" />
                        Play Next
                      </button>
                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => {
                          setOpenMenuId(null);
                          setPlaylistModalTrack(track);
                        }}
                        className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-left text-xs font-medium text-neutral-800 hover:bg-neutral-100"
                      >
                        <ListMusic className="h-3.5 w-3.5 text-neutral-500" />
                        Add to Playlist
                      </button>
                      <button
                        type="button"
                        role="menuitem"
                        onClick={() => handleOpenTrimmer(track)}
                        className="flex w-full items-center gap-2 rounded-xl px-3 py-2 text-left text-xs font-medium text-neutral-800 hover:bg-neutral-100"
                      >
                        <Volume2 className="h-3.5 w-3.5 text-neutral-500" />
                        Set as Ringtone
                      </button>
                    </div>
                  )}
                </div>
              </li>
            );
          })}
        </ul>
      </section>

      {/* Playlists summary */}
      <section aria-label="Playlists" className="mt-8">
        <h2 className="mb-3 font-display text-sm font-semibold text-neutral-900">Playlists</h2>
        <div className="grid grid-cols-2 gap-3">
          {playlists.map((pl) => (
            <div key={pl.id} className="rounded-2xl border border-neutral-200 bg-white/95 p-4">
              <div className="truncate text-sm font-semibold text-neutral-900">{pl.name}</div>
              <div className="mt-0.5 tabular-nums text-xs text-neutral-500">
                {pl.trackIds.length} tracks
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Add to Playlist Modal */}
      {playlistModalTrack && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Add to Playlist"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4 backdrop-blur-[2px]"
        >
          <div className="w-full max-w-sm rounded-3xl border border-neutral-200 bg-white p-5 shadow-2xl">
            <div className="mb-3 flex items-center justify-between">
              <h3 className="font-display text-base font-semibold text-neutral-900">
                Add to Playlist
              </h3>
              <button type="button" onClick={() => setPlaylistModalTrack(null)} aria-label="Close">
                <X className="h-5 w-5 text-neutral-500" />
              </button>
            </div>
            <p className="mb-3 truncate text-xs text-neutral-500">{playlistModalTrack.title}</p>

            <div className="space-y-1.5">
              {playlists.map((pl) => (
                <button
                  key={pl.id}
                  type="button"
                  onClick={() => {
                    onAddTrackToPlaylist(playlistModalTrack.id, pl.id);
                    setImportFeedback(`Added "${playlistModalTrack.title}" to ${pl.name}.`);
                    setPlaylistModalTrack(null);
                  }}
                  className="flex w-full items-center justify-between rounded-xl border border-neutral-200 px-3.5 py-2.5 text-sm text-neutral-800 hover:bg-neutral-50"
                >
                  <span>{pl.name}</span>
                  <span className="tabular-nums text-xs text-neutral-400">{pl.trackIds.length}</span>
                </button>
              ))}
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newPlaylistName.trim()) return;
                onCreatePlaylistAndAdd(newPlaylistName.trim(), playlistModalTrack.id);
                setNewPlaylistName('');
                setPlaylistModalTrack(null);
              }}
              className="mt-4 flex gap-2 border-t border-neutral-100 pt-3"
            >
              <input
                type="text"
                value={newPlaylistName}
                onChange={(e) => setNewPlaylistName(e.target.value)}
                placeholder="New playlist name"
                className="min-w-0 flex-1 rounded-xl border border-neutral-200 px-3 py-2 text-xs focus:border-neutral-900 focus:outline-none"
              />
              <button
                type="submit"
                className="rounded-xl bg-neutral-900 px-3.5 py-2 text-xs font-medium text-white"
              >
                Create
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Set as Ringtone Trimmer Modal */}
      {trimTrack && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Trim ringtone"
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4 backdrop-blur-[2px]"
        >
          <form
            onSubmit={handleSaveTrim}
            className="w-full max-w-md rounded-3xl border border-neutral-200 bg-white p-6 shadow-2xl"
          >
            <div className="mb-4 flex items-center justify-between">
              <div>
                <h3 className="font-display text-lg font-semibold text-neutral-900">
                  Set as Ringtone
                </h3>
                <p className="text-xs text-neutral-500">Pick start and end timestamps from {trimTrack.title}</p>
              </div>
              <button type="button" onClick={() => setTrimTrack(null)} aria-label="Close trimmer">
                <X className="h-5 w-5 text-neutral-500" />
              </button>
            </div>

            <div className="space-y-4">
              <div>
                <label htmlFor="rt-name" className="text-xs font-medium text-neutral-600">
                  Ringtone name
                </label>
                <input
                  id="rt-name"
                  type="text"
                  value={trimName}
                  onChange={(e) => setTrimName(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-neutral-200 px-3 py-2 text-sm focus:border-neutral-900 focus:outline-none"
                />
              </div>

              <div>
                <div className="flex justify-between text-xs text-neutral-600">
                  <label htmlFor="rt-start">Start</label>
                  <span className="tabular-nums">{formatDuration(trimStart)}</span>
                </div>
                <input
                  id="rt-start"
                  type="range"
                  min={0}
                  max={Math.max(1, trimTrack.durationSeconds - 2)}
                  value={trimStart}
                  onChange={(e) => {
                    const val = Number(e.target.value);
                    setTrimStart(val);
                    if (trimEnd <= val + 2) setTrimEnd(Math.min(trimTrack.durationSeconds, val + 2));
                  }}
                  className="mt-1 w-full accent-neutral-900"
                />
              </div>

              <div>
                <div className="flex justify-between text-xs text-neutral-600">
                  <label htmlFor="rt-end">End</label>
                  <span className="tabular-nums">{formatDuration(trimEnd)}</span>
                </div>
                <input
                  id="rt-end"
                  type="range"
                  min={Math.min(trimTrack.durationSeconds, trimStart + 2)}
                  max={Math.max(2, trimTrack.durationSeconds)}
                  value={trimEnd}
                  onChange={(e) => setTrimEnd(Number(e.target.value))}
                  className="mt-1 w-full accent-neutral-900"
                />
              </div>

              <div className="rounded-xl bg-neutral-50 px-3 py-2 tabular-nums text-xs text-neutral-600">
                Clip length: {formatDuration(Math.max(0, trimEnd - trimStart))}
              </div>
            </div>

            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setTrimTrack(null)}
                className="rounded-xl px-4 py-2 text-xs font-medium text-neutral-600 hover:bg-neutral-100"
              >
                Cancel
              </button>
              <button
                type="submit"
                className="rounded-xl bg-neutral-900 px-4 py-2 text-xs font-medium text-white hover:bg-neutral-800"
              >
                Save ringtone
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
