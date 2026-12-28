import { useEffect, useRef, useState } from 'react';
import { Music, SkipBack, SkipForward } from 'lucide-react';
import type { AudioTrack } from '../types';
import { shortestAngleDelta, vinylAngleToSeekDelta } from '../utils/qanLogic';

interface HalfVinylPlayerProps {
  track: AudioTrack;
  isPlaying: boolean;
  currentTime: number;
  duration: number;
  onTogglePlay: () => void;
  onPrev: () => void;
  onNext: () => void;
  onSeekDelta: (deltaSeconds: number) => void;
}

export function HalfVinylPlayer({
  track,
  isPlaying,
  currentTime,
  duration,
  onTogglePlay,
  onPrev,
  onNext,
  onSeekDelta,
}: HalfVinylPlayerProps) {
  const discRef = useRef<HTMLDivElement | null>(null);
  const [rotationDeg, setRotationDeg] = useState(0);
  const [shimmerKey, setShimmerKey] = useState(0);
  const [isScrubbing, setIsScrubbing] = useState(false);
  const [scrubFeedbackSec, setScrubFeedbackSec] = useState(0);

  const dragStateRef = useRef<{
    active: boolean;
    pointerId: number;
    lastAngleDeg: number;
    totalAbsAngle: number;
    accumulatedSec: number;
  }>({
    active: false,
    pointerId: -1,
    lastAngleDeg: 0,
    totalAbsAngle: 0,
    accumulatedSec: 0,
  });

  // Smooth clockwise playback rotation when playing (and not being dragged)
  useEffect(() => {
    if (!isPlaying || isScrubbing) return;
    let rafId = 0;
    let lastTs = performance.now();

    const tick = (ts: number) => {
      const dt = Math.min(0.08, (ts - lastTs) / 1000);
      lastTs = ts;
      // 36 deg/s = 1 full rotation every 10s (matches exact 360° = 10s calibration!)
      setRotationDeg((prev) => (prev + dt * 36) % 36000);
      rafId = window.requestAnimationFrame(tick);
    };

    rafId = window.requestAnimationFrame(tick);
    return () => window.cancelAnimationFrame(rafId);
  }, [isPlaying, isScrubbing]);

  const computePointerAngle = (clientX: number, clientY: number): number => {
    const el = discRef.current;
    if (!el) return 0;
    const rect = el.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    return (Math.atan2(clientY - cy, clientX - cx) * 180) / Math.PI;
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    const angle = computePointerAngle(e.clientX, e.clientY);
    dragStateRef.current = {
      active: true,
      pointerId: e.pointerId,
      lastAngleDeg: angle,
      totalAbsAngle: 0,
      accumulatedSec: 0,
    };
    setIsScrubbing(true);
    setScrubFeedbackSec(0);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    const drag = dragStateRef.current;
    if (!drag.active || drag.pointerId !== e.pointerId) return;

    const nextAngle = computePointerAngle(e.clientX, e.clientY);
    const deltaDeg = shortestAngleDelta(drag.lastAngleDeg, nextAngle);
    drag.lastAngleDeg = nextAngle;

    if (Math.abs(deltaDeg) < 0.15) return;

    drag.totalAbsAngle += Math.abs(deltaDeg);
    const seekDelta = vinylAngleToSeekDelta(deltaDeg);
    drag.accumulatedSec += seekDelta;

    setRotationDeg((prev) => prev + deltaDeg);
    setScrubFeedbackSec(drag.accumulatedSec);
    onSeekDelta(seekDelta);
  };

  const handlePointerEnd = (e: React.PointerEvent<HTMLDivElement>) => {
    const drag = dragStateRef.current;
    if (!drag.active || drag.pointerId !== e.pointerId) return;

    const wasTap = drag.totalAbsAngle < 6;
    drag.active = false;
    setIsScrubbing(false);
    setScrubFeedbackSec(0);

    if (wasTap) {
      setShimmerKey((k) => k + 1);
      onTogglePlay();
    }
  };

  const progressRatio = duration > 0 ? Math.max(0, Math.min(1, currentTime / duration)) : 0;

  return (
    <section
      aria-label="Vinyl music player"
      className="relative flex w-full flex-col items-center pt-1"
      data-testid="half-vinyl-section"
      data-playing={isPlaying ? 'true' : 'false'}
      data-rotation={Math.round(rotationDeg)}
    >
      {/* Fleeting angular scrub feedback shown only while user rotates the disc */}
      {isScrubbing && Math.abs(scrubFeedbackSec) >= 0.05 && (
        <div
          aria-live="polite"
          className="pointer-events-none absolute -top-7 left-1/2 z-30 -translate-x-1/2 rounded-full bg-neutral-900/90 px-3 py-1 tabular-nums text-xs font-medium text-white shadow-sm"
        >
          {scrubFeedbackSec > 0 ? `+${scrubFeedbackSec.toFixed(1)}s` : `${scrubFeedbackSec.toFixed(1)}s`}
        </div>
      )}

      {/* Stage keeping prev/next icon-only buttons cleanly beside the half-disc */}
      <div className="relative flex w-full max-w-[480px] items-center justify-center px-14">
        {/* Far-left Previous Track button (icon only — NO text label) */}
        <button
          type="button"
          onClick={onPrev}
          aria-label="Previous track"
          data-testid="vinyl-prev-btn"
          className="absolute left-0 sm:left-2 top-[42%] z-20 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-full border border-neutral-200/90 bg-white/90 text-neutral-800 shadow-[0_4px_14px_rgba(0,0,0,0.06)] backdrop-blur-sm transition-all duration-150 hover:bg-neutral-100 active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900"
        >
          <SkipBack className="h-4.5 w-4.5" strokeWidth={2} />
        </button>

        {/* Far-right Next Track button (icon only — NO text label) */}
        <button
          type="button"
          onClick={onNext}
          aria-label="Next track"
          data-testid="vinyl-next-btn"
          className="absolute right-0 sm:right-2 top-[42%] z-20 flex h-11 w-11 -translate-y-1/2 items-center justify-center rounded-full border border-neutral-200/90 bg-white/90 text-neutral-800 shadow-[0_4px_14px_rgba(0,0,0,0.06)] backdrop-blur-sm transition-all duration-150 hover:bg-neutral-100 active:scale-95 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900"
        >
          <SkipForward className="h-4.5 w-4.5" strokeWidth={2} />
        </button>

        <div className="flex flex-col items-center">
          {/* Subtle top-edge progress hairline */}
          <div className="relative z-10 h-[2px] w-[264px] sm:w-[304px] bg-neutral-200/80">
            <div
              className="h-full bg-neutral-900 transition-[width] duration-150"
              style={{ width: `${progressRatio * 100}%` }}
            />
          </div>

          {/* Half-circle crop container matching attached wireframe (bottom half visible, full rim unclipped!) */}
          <div className="relative flex w-[280px] sm:w-[320px] h-[156px] sm:h-[178px] items-start justify-center overflow-hidden">
            {/* Full circular disc shifted up by 50% so only the bottom half is visible */}
            <div
              ref={discRef}
              role="button"
              tabIndex={0}
              aria-label={
                isPlaying
                  ? `Pause ${track.title}. Drag clockwise to fast-forward, anti-clockwise to rewind.`
                  : `Play ${track.title}. Drag clockwise to fast-forward, anti-clockwise to rewind.`
              }
              data-testid="vinyl-disc-control"
              onPointerDown={handlePointerDown}
              onPointerMove={handlePointerMove}
              onPointerUp={handlePointerEnd}
              onPointerCancel={handlePointerEnd}
              onKeyDown={(e) => {
                if (e.key === ' ' || e.key === 'Enter') {
                  e.preventDefault();
                  setShimmerKey((k) => k + 1);
                  onTogglePlay();
                } else if (e.key === 'ArrowRight') {
                  e.preventDefault();
                  onSeekDelta(5);
                } else if (e.key === 'ArrowLeft') {
                  e.preventDefault();
                  onSeekDelta(-5);
                }
              }}
              className="relative -mt-[132px] sm:-mt-[152px] h-[264px] w-[264px] sm:h-[304px] sm:w-[304px] shrink-0 touch-none cursor-grab select-none rounded-full active:cursor-grabbing focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-neutral-900"
            >
              {/* Rotating vinyl layer */}
              <div
                className="relative h-full w-full rounded-full will-change-transform"
                style={{ transform: `rotate(${rotationDeg}deg)` }}
              >
                <img
                  src="/assets/vinyl-disc.png"
                  alt={track.title}
                  draggable={false}
                  className="pointer-events-none h-full w-full rounded-full object-contain drop-shadow-[0_10px_20px_rgba(0,0,0,0.2)]"
                />

                {/* Dynamic circular center album art replacing the golden label precisely */}
                <div
                  className="pointer-events-none absolute -translate-x-1/2 -translate-y-1/2 overflow-hidden rounded-full border-2 border-neutral-900 bg-neutral-900 shadow-inner"
                  style={{
                    left: '49.9%',
                    top: '49.3%',
                    width: '29.8%',
                    height: '29.8%',
                  }}
                >
                  {track.artworkUrl ? (
                    <img
                      src={track.artworkUrl}
                      alt=""
                      draggable={false}
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    <div className="flex h-full w-full items-center justify-center bg-neutral-800 text-white">
                      <Music className="h-[36%] w-[36%]" strokeWidth={1.75} />
                    </div>
                  )}

                  {/* Subtle center spindle hole */}
                  <span className="absolute left-1/2 top-1/2 h-[12%] w-[12%] -translate-x-1/2 -translate-y-1/2 rounded-full border border-neutral-900/40 bg-white shadow-inner" />
                </div>
              </div>

              {/* Linear gradient shimmer feedback triggered on play/pause tap */}
              {shimmerKey > 0 && (
                <div
                  key={shimmerKey}
                  aria-hidden="true"
                  className="pointer-events-none absolute inset-0 overflow-hidden rounded-full"
                >
                  <div
                    className="animate-vinyl-shimmer h-[160%] w-[48%] -mt-[30%]"
                    style={{
                      background:
                        'linear-gradient(90deg, rgba(255,255,255,0) 0%, rgba(255,255,255,0.28) 50%, rgba(255,255,255,0) 100%)',
                    }}
                  />
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
