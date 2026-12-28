import { useMemo, useRef, useState } from 'react';
import { LayoutGrid } from 'lucide-react';
import type { RingSegment, TrackedApp } from '../types';
import { computeRingSegments, formatMinutes, hitTestRingSegment } from '../utils/qanLogic';

interface RingBreakdownProps {
  apps: TrackedApp[];
  size?: number;
  strokeWidth?: number;
  allowEmptyState?: boolean;
  onChooseApps: () => void;
  onLongPress?: () => void;
  showCenterHint?: boolean;
}

function polarToCartesian(cx: number, cy: number, r: number, angleDeg: number) {
  const rad = ((angleDeg - 90) * Math.PI) / 180;
  return {
    x: cx + r * Math.cos(rad),
    y: cy + r * Math.sin(rad),
  };
}

function describeArc(cx: number, cy: number, r: number, startAngle: number, endAngle: number): string {
  const clampedSweep = Math.min(359.99, Math.max(0.5, endAngle - startAngle));
  const actualEnd = startAngle + clampedSweep;
  const start = polarToCartesian(cx, cy, r, actualEnd);
  const end = polarToCartesian(cx, cy, r, startAngle);
  const largeArc = clampedSweep > 180 ? 1 : 0;
  return `M ${start.x} ${start.y} A ${r} ${r} 0 ${largeArc} 0 ${end.x} ${end.y}`;
}

export function RingBreakdown({
  apps,
  size = 188,
  strokeWidth = 24,
  allowEmptyState = true,
  onChooseApps,
  onLongPress,
  showCenterHint = true,
}: RingBreakdownProps) {
  const svgRef = useRef<SVGSVGElement | null>(null);
  const longPressTimerRef = useRef<number | null>(null);
  const longPressedRef = useRef(false);
  const [activeSegment, setActiveSegment] = useState<RingSegment | null>(null);
  const [scrubbing, setScrubbing] = useState(false);

  const segments = useMemo(() => computeRingSegments(apps, 10), [apps]);
  const totalMinutes = useMemo(() => apps.reduce((sum, a) => sum + a.minutesToday, 0), [apps]);

  const clearLongPress = () => {
    if (longPressTimerRef.current !== null) {
      window.clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = null;
    }
  };

  const updateAngleSelection = (clientX: number, clientY: number) => {
    const svg = svgRef.current;
    if (!svg || segments.length === 0) return;
    const rect = svg.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    const dx = clientX - cx;
    const dy = clientY - cy;
    const dist = Math.hypot(dx, dy);
    if (dist < rect.width * 0.14) return;
    const angleDeg = (Math.atan2(dy, dx) * 180) / Math.PI + 90;
    const hit = hitTestRingSegment(segments, angleDeg);
    setActiveSegment(hit);
  };

  // STRICT empty state on first launch: clean square box with blue icon labeled "Choose apps"
  if (allowEmptyState && apps.length === 0) {
    return (
      <button
        type="button"
        onClick={onChooseApps}
        aria-label="Choose apps for Screen Time ring"
        data-testid="choose-apps-empty-btn"
        className="group flex aspect-square w-full max-w-[208px] flex-col items-center justify-center gap-3 rounded-2xl border border-neutral-200 bg-white/90 p-5 shadow-[0_1px_2px_rgba(0,0,0,0.03)] transition-all duration-150 hover:border-sky-300 hover:bg-sky-50/40 active:scale-[0.98] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-sky-500"
      >
        <span className="flex h-12 w-12 items-center justify-center rounded-xl bg-sky-50 text-sky-500 transition-transform duration-150 group-hover:scale-105">
          <LayoutGrid className="h-6 w-6" strokeWidth={1.9} />
        </span>
        <span className="font-display text-sm font-semibold text-neutral-900">
          Choose apps
        </span>
      </button>
    );
  }

  const center = size / 2;
  const radius = (size - strokeWidth) / 2 - 4;
  const displayLabel = activeSegment ? activeSegment.app.name : 'Total';
  const displayValue = activeSegment ? formatMinutes(activeSegment.app.minutesToday) : formatMinutes(totalMinutes);
  const displaySub = activeSegment
    ? `${Math.round(activeSegment.percentage)}%`
    : showCenterHint && onLongPress
      ? 'Hold for details'
      : `${apps.length} apps`;

  return (
    <div className="relative flex aspect-square w-full max-w-[216px] items-center justify-center select-none">
      <svg
        ref={svgRef}
        viewBox={`0 0 ${size} ${size}`}
        className="h-full w-full touch-none cursor-pointer overflow-visible"
        role="img"
        aria-label={`Screen time ring breakdown: ${displayLabel} ${displayValue}`}
        data-testid="ring-breakdown-svg"
        onPointerDown={(e) => {
          e.currentTarget.setPointerCapture(e.pointerId);
          setScrubbing(true);
          longPressedRef.current = false;
          updateAngleSelection(e.clientX, e.clientY);

          if (onLongPress) {
            clearLongPress();
            longPressTimerRef.current = window.setTimeout(() => {
              longPressedRef.current = true;
              setScrubbing(false);
              onLongPress();
            }, 520);
          }
        }}
        onPointerMove={(e) => {
          if (!scrubbing) return;
          // If dragging across arcs, cancel long press so angle scrubbing stays fluid
          if (Math.hypot(e.movementX, e.movementY) > 4) {
            clearLongPress();
          }
          updateAngleSelection(e.clientX, e.clientY);
        }}
        onPointerUp={() => {
          clearLongPress();
          setScrubbing(false);
        }}
        onPointerCancel={() => {
          clearLongPress();
          setScrubbing(false);
        }}
        onPointerLeave={() => {
          if (!scrubbing) {
            setActiveSegment(null);
          }
        }}
        onDoubleClick={() => {
          if (onLongPress) onLongPress();
        }}
      >
        {/* Crisp white track backing */}
        <circle
          cx={center}
          cy={center}
          r={radius}
          fill="none"
          stroke="#F3F4F6"
          strokeWidth={strokeWidth}
        />

        {/* Bold rounded-end arc segments with crisp white seams */}
        {segments.map((seg) => {
          const isActive = activeSegment?.app.id === seg.app.id;
          const isDimmed = activeSegment !== null && !isActive;

          return (
            <g key={seg.app.id}>
              {/* White seam halo for crisp SwiftPieces separation */}
              <path
                d={describeArc(center, center, radius, seg.startAngleDeg, seg.endAngleDeg)}
                fill="none"
                stroke="#FFFFFF"
                strokeWidth={strokeWidth + 4}
                strokeLinecap="round"
              />
              <path
                d={describeArc(center, center, radius, seg.startAngleDeg, seg.endAngleDeg)}
                fill="none"
                stroke={seg.app.color}
                strokeWidth={isActive ? strokeWidth + 3 : strokeWidth}
                strokeLinecap="round"
                opacity={isDimmed ? 0.35 : 1}
                className="transition-all duration-150"
              />
            </g>
          );
        })}
      </svg>

      {/* Centered readout */}
      <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center px-4 text-center">
        <span className="truncate max-w-[100px] text-[11px] font-medium text-neutral-500">
          {displayLabel}
        </span>
        <span className="tabular-nums font-display text-xl font-bold tracking-tight text-neutral-900">
          {displayValue}
        </span>
        <span className="tabular-nums text-[10px] text-neutral-400">
          {displaySub}
        </span>
      </div>
    </div>
  );
}
