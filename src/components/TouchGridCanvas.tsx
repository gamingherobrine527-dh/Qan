import { useEffect, useRef } from 'react';

interface TouchGridCanvasProps {
  accentColor: string;
}

interface RippleWave {
  x: number;
  y: number;
  startedAt: number;
  maxRadius: number;
}

interface DotState {
  scale: number; // 0 = rest, 1 = max expansion
  vel: number;
  heat: number; // 0 = rest light gray, 1 = full accent color
}

function hexToRgb(hex: string): [number, number, number] {
  const clean = hex.replace('#', '');
  const full = clean.length === 3 ? clean.split('').map((c) => c + c).join('') : clean;
  const num = Number.parseInt(full, 16);
  if (!Number.isFinite(num)) return [239, 68, 68];
  return [(num >> 16) & 255, (num >> 8) & 255, num & 255];
}

function lerp(a: number, b: number, t: number): number {
  return a + (b - a) * t;
}

const DOT_SPACING = 26;
const BASE_RADIUS = 1.65;
const MAX_EXTRA_RADIUS = 4.2;
const TOUCH_RADIUS = 116;
const WAVE_SPEED = 560; // px/s
const WAVE_BAND = 72; // ring thickness px
const REST_RGB: [number, number, number] = [212, 212, 216]; // #D4D4D8 light gray

export function TouchGridCanvas({ accentColor }: TouchGridCanvasProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const accentRef = useRef(accentColor);
  const pointerRef = useRef<{ x: number; y: number; active: boolean }>({ x: -9999, y: -9999, active: false });
  const ripplesRef = useRef<RippleWave[]>([]);
  const dotsRef = useRef<DotState[]>([]);
  const gridRef = useRef<{ cols: number; rows: number; offsetX: number; offsetY: number }>({
    cols: 0,
    rows: 0,
    offsetX: 0,
    offsetY: 0,
  });
  const rafRef = useRef<number | null>(null);
  const lastTsRef = useRef<number>(0);
  const rippleCountRef = useRef<number>(0);

  useEffect(() => {
    accentRef.current = accentColor;
  }, [accentColor]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const prefersReduced =
      typeof window !== 'undefined' && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

    let width = window.innerWidth;
    let height = window.innerHeight;
    let dpr = Math.min(window.devicePixelRatio || 1, 2);

    const drawDotsAtRest = () => {
      const { cols, rows, offsetX, offsetY } = gridRef.current;
      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(0, 0, width, height);
      ctx.fillStyle = `rgb(${REST_RGB[0]}, ${REST_RGB[1]}, ${REST_RGB[2]})`;
      ctx.beginPath();
      for (let r = 0; r < rows; r += 1) {
        const y = offsetY + r * DOT_SPACING;
        for (let c = 0; c < cols; c += 1) {
          const x = offsetX + c * DOT_SPACING;
          ctx.moveTo(x + BASE_RADIUS, y);
          ctx.arc(x, y, BASE_RADIUS, 0, Math.PI * 2);
        }
      }
      ctx.fill();
    };

    const resize = () => {
      width = window.innerWidth;
      height = window.innerHeight;
      dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = Math.floor(width * dpr);
      canvas.height = Math.floor(height * dpr);
      canvas.style.width = `${width}px`;
      canvas.style.height = `${height}px`;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

      const cols = Math.floor(width / DOT_SPACING) + 1;
      const rows = Math.floor(height / DOT_SPACING) + 1;
      const offsetX = (width - (cols - 1) * DOT_SPACING) / 2;
      const offsetY = (height - (rows - 1) * DOT_SPACING) / 2;
      gridRef.current = { cols, rows, offsetX, offsetY };
      dotsRef.current = Array.from({ length: cols * rows }, () => ({ scale: 0, vel: 0, heat: 0 }));

      drawDotsAtRest();
    };

    const tick = () => {
      const now = performance.now();
      const dt = lastTsRef.current ? Math.min(0.032, Math.max(0.004, (now - lastTsRef.current) / 1000)) : 0.016;
      lastTsRef.current = now;

      const { cols, rows, offsetX, offsetY } = gridRef.current;
      const dots = dotsRef.current;
      const [ar, ag, ab] = hexToRgb(accentRef.current);
      const px = pointerRef.current.x;
      const py = pointerRef.current.y;
      const pointerActive = pointerRef.current.active;

      const activeRipples = ripplesRef.current.filter((rp) => {
        const radius = ((now - rp.startedAt) / 1000) * WAVE_SPEED;
        return radius >= -WAVE_BAND && radius < rp.maxRadius + WAVE_BAND;
      });
      ripplesRef.current = activeRipples;

      // Fast path when fully idle
      if (!pointerActive && activeRipples.length === 0) {
        let stillMoving = false;
        for (let i = 0; i < dots.length; i += 1) {
          const d = dots[i];
          if (d.scale !== 0 || d.vel !== 0 || d.heat !== 0) {
            stillMoving = true;
            break;
          }
        }
        if (!stillMoving) {
          drawDotsAtRest();
          rafRef.current = null;
          lastTsRef.current = 0;
          return;
        }
      }

      ctx.fillStyle = '#FFFFFF';
      ctx.fillRect(0, 0, width, height);

      // Draw resting dots in a single batched path
      ctx.beginPath();
      const energizedIdx: number[] = [];
      let anyEnergy = false;

      const stiffness = 220;
      const damping = 15;

      for (let row = 0; row < rows; row += 1) {
        const y = offsetY + row * DOT_SPACING;
        for (let col = 0; col < cols; col += 1) {
          const idx = row * cols + col;
          const x = offsetX + col * DOT_SPACING;
          const dot = dots[idx];

          let target = 0;
          let targetHeat = 0;

          if (pointerActive) {
            const dx = x - px;
            const dy = y - py;
            if (dx > -TOUCH_RADIUS && dx < TOUCH_RADIUS && dy > -TOUCH_RADIUS && dy < TOUCH_RADIUS) {
              const dist = Math.hypot(dx, dy);
              if (dist < TOUCH_RADIUS) {
                const t = 1 - dist / TOUCH_RADIUS;
                const falloff = t * t * (3 - 2 * t);
                target = falloff;
                targetHeat = falloff;
              }
            }
          }

          for (let ri = 0; ri < activeRipples.length; ri += 1) {
            const rp = activeRipples[ri];
            const waveRadius = ((now - rp.startedAt) / 1000) * WAVE_SPEED;
            const dist = Math.hypot(x - rp.x, y - rp.y);
            const bandDist = Math.abs(dist - waveRadius);
            if (bandDist < WAVE_BAND) {
              const progress = Math.min(1, waveRadius / rp.maxRadius);
              const fade = Math.pow(1 - progress, 0.9);
              const waveShape = Math.cos((bandDist / WAVE_BAND) * (Math.PI / 2));
              const energy = waveShape * waveShape * fade;
              if (energy * 1.05 > target) target = energy * 1.05;
              if (energy > targetHeat) targetHeat = energy;
            }
          }

          if (target === 0 && dot.scale === 0 && dot.vel === 0 && dot.heat === 0) {
            ctx.moveTo(x + BASE_RADIUS, y);
            ctx.arc(x, y, BASE_RADIUS, 0, Math.PI * 2);
            continue;
          }

          const force = (target - dot.scale) * stiffness - dot.vel * damping;
          dot.vel += force * dt;
          dot.scale += dot.vel * dt;

          const heatRate = targetHeat > dot.heat ? 20 : 7.5;
          dot.heat += (targetHeat - dot.heat) * Math.min(1, heatRate * dt);

          if (target === 0 && Math.abs(dot.scale) < 0.012 && Math.abs(dot.vel) < 0.025 && dot.heat < 0.015) {
            dot.scale = 0;
            dot.vel = 0;
            dot.heat = 0;
            ctx.moveTo(x + BASE_RADIUS, y);
            ctx.arc(x, y, BASE_RADIUS, 0, Math.PI * 2);
          } else {
            anyEnergy = true;
            energizedIdx.push(idx);
          }
        }
      }

      ctx.fillStyle = `rgb(${REST_RGB[0]}, ${REST_RGB[1]}, ${REST_RGB[2]})`;
      ctx.fill();

      for (let i = 0; i < energizedIdx.length; i += 1) {
        const idx = energizedIdx[i];
        const row = Math.floor(idx / cols);
        const col = idx - row * cols;
        const x = offsetX + col * DOT_SPACING;
        const y = offsetY + row * DOT_SPACING;
        const dot = dots[idx];
        const clampedScale = Math.max(-0.18, Math.min(1.25, dot.scale));
        const radius = Math.max(1.0, BASE_RADIUS + clampedScale * MAX_EXTRA_RADIUS);
        const heat = Math.max(0, Math.min(1, dot.heat));
        const r = Math.round(lerp(REST_RGB[0], ar, heat));
        const g = Math.round(lerp(REST_RGB[1], ag, heat));
        const b = Math.round(lerp(REST_RGB[2], ab, heat));
        ctx.fillStyle = `rgb(${r}, ${g}, ${b})`;
        ctx.beginPath();
        ctx.arc(x, y, radius, 0, Math.PI * 2);
        ctx.fill();
      }

      if (pointerActive || activeRipples.length > 0 || anyEnergy) {
        rafRef.current = window.requestAnimationFrame(tick);
      } else {
        rafRef.current = null;
        lastTsRef.current = 0;
      }
    };

    const scheduleTick = () => {
      if (prefersReduced) return;
      if (rafRef.current === null) {
        lastTsRef.current = 0;
        rafRef.current = window.requestAnimationFrame(tick);
      }
    };

    let isPressed = false;
    let idleTimer: number | null = null;

    const fireRipple = (x: number, y: number) => {
      const maxR = Math.max(
        Math.hypot(x, y),
        Math.hypot(width - x, y),
        Math.hypot(x, height - y),
        Math.hypot(width - x, height - y),
      );
      ripplesRef.current.push({
        x,
        y,
        startedAt: performance.now(),
        maxRadius: maxR,
      });
      rippleCountRef.current += 1;
      canvas.dataset.ripplesFired = String(rippleCountRef.current);
      scheduleTick();
    };

    const onPointerDown = (e: PointerEvent) => {
      isPressed = true;
      if (idleTimer !== null) {
        window.clearTimeout(idleTimer);
        idleTimer = null;
      }
      pointerRef.current = { x: e.clientX, y: e.clientY, active: true };
      scheduleTick();
    };

    const onPointerMove = (e: PointerEvent) => {
      pointerRef.current = { x: e.clientX, y: e.clientY, active: true };
      if (!isPressed) {
        if (idleTimer !== null) window.clearTimeout(idleTimer);
        idleTimer = window.setTimeout(() => {
          if (!isPressed) pointerRef.current.active = false;
          idleTimer = null;
        }, 160);
      }
      scheduleTick();
    };

    const onPointerUp = (e: PointerEvent) => {
      isPressed = false;
      pointerRef.current.active = false;
      fireRipple(e.clientX, e.clientY);
    };

    const onPointerCancel = (e: PointerEvent) => {
      isPressed = false;
      pointerRef.current.active = false;
      fireRipple(e.clientX, e.clientY);
    };

    const onPointerLeave = () => {
      isPressed = false;
      pointerRef.current.active = false;
      scheduleTick();
    };

    resize();
    window.addEventListener('resize', resize);
    window.addEventListener('pointerdown', onPointerDown, { passive: true });
    window.addEventListener('pointermove', onPointerMove, { passive: true });
    window.addEventListener('pointerup', onPointerUp, { passive: true });
    window.addEventListener('pointercancel', onPointerCancel, { passive: true });
    window.addEventListener('pointerleave', onPointerLeave, { passive: true });

    return () => {
      if (idleTimer !== null) window.clearTimeout(idleTimer);
      window.removeEventListener('resize', resize);
      window.removeEventListener('pointerdown', onPointerDown);
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerup', onPointerUp);
      window.removeEventListener('pointercancel', onPointerCancel);
      window.removeEventListener('pointerleave', onPointerLeave);
      if (rafRef.current !== null) window.cancelAnimationFrame(rafRef.current);
    };
  }, []);

  return (
    <canvas
      ref={canvasRef}
      data-testid="touch-grid-canvas"
      data-mode="dot-matrix"
      data-ripples-fired="0"
      aria-hidden="true"
      className="pointer-events-none fixed inset-0 z-0 h-full w-full"
    />
  );
}
