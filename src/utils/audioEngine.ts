// Lightweight Web Audio chord synthesizer so built-in tracks play real warm sound
// without relying on fragile external MP3 URLs. Uploaded local files use native HTMLAudioElement.

const CHORD_PRESETS: number[][][] = [
  [
    [220.0, 261.63, 329.63, 392.0], // Am7
    [174.61, 220.0, 261.63, 329.63], // Fmaj7
    [196.0, 246.94, 293.66, 392.0], // G6
    [164.81, 196.0, 246.94, 329.63], // Em7
  ],
  [
    [261.63, 329.63, 392.0, 493.88], // Cmaj7
    [220.0, 261.63, 329.63, 440.0], // Am
    [293.66, 349.23, 440.0, 523.25], // Dm7
    [196.0, 246.94, 293.66, 349.23], // G7
  ],
  [
    [196.0, 246.94, 293.66, 369.99], // Gmaj7
    [164.81, 196.0, 246.94, 293.66], // Em7
    [130.81, 164.81, 196.0, 246.94], // Cmaj7
    [146.83, 185.0, 220.0, 293.66], // Dadd9
  ],
  [
    [246.94, 293.66, 369.99, 440.0], // Bm7
    [196.0, 246.94, 293.66, 369.99], // Gmaj7
    [220.0, 277.18, 329.63, 440.0], // A
    [185.0, 220.0, 277.18, 329.63], // F#m7
  ],
];

class SynthAudioEngine {
  private ctx: AudioContext | null = null;
  private master: GainNode | null = null;
  private timer: number | null = null;
  private step = 0;
  private activePreset = 0;
  private isPlaying = false;

  private ensureContext(): boolean {
    if (typeof window === 'undefined') return false;
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return false;
    if (!this.ctx) {
      this.ctx = new AudioCtx();
      this.master = this.ctx.createGain();
      this.master.gain.value = 0.08;
      this.master.connect(this.ctx.destination);
    }
    if (this.ctx.state === 'suspended') {
      void this.ctx.resume();
    }
    return true;
  }

  private playChord(freqs: number[]): void {
    if (!this.ctx || !this.master) return;
    const now = this.ctx.currentTime;
    freqs.forEach((freq, i) => {
      if (!this.ctx || !this.master) return;
      const osc = this.ctx.createOscillator();
      const gain = this.ctx.createGain();
      osc.type = i === 0 ? 'triangle' : 'sine';
      osc.frequency.setValueAtTime(freq, now);
      gain.gain.setValueAtTime(0.0001, now);
      gain.gain.exponentialRampToValueAtTime(i === 0 ? 0.28 : 0.16, now + 0.25);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + 2.3);
      osc.connect(gain);
      gain.connect(this.master);
      osc.start(now);
      osc.stop(now + 2.4);
    });
  }

  start(preset = 0): void {
    this.activePreset = ((preset % CHORD_PRESETS.length) + CHORD_PRESETS.length) % CHORD_PRESETS.length;
    if (!this.ensureContext()) return;
    if (this.isPlaying) {
      this.stop();
    }
    this.isPlaying = true;
    const chords = CHORD_PRESETS[this.activePreset];
    this.playChord(chords[this.step % chords.length]);
    this.step += 1;
    this.timer = window.setInterval(() => {
      if (!this.isPlaying) return;
      const current = CHORD_PRESETS[this.activePreset];
      this.playChord(current[this.step % current.length]);
      this.step += 1;
    }, 2400);
  }

  playPreviewChime(): void {
    if (!this.ensureContext() || !this.ctx || !this.master) return;
    const now = this.ctx.currentTime;
    [523.25, 659.25, 783.99].forEach((freq, idx) => {
      if (!this.ctx || !this.master) return;
      const osc = this.ctx.createOscillator();
      const gain = this.ctx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(freq, now + idx * 0.14);
      gain.gain.setValueAtTime(0.0001, now + idx * 0.14);
      gain.gain.exponentialRampToValueAtTime(0.32, now + idx * 0.14 + 0.04);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + idx * 0.14 + 0.7);
      osc.connect(gain);
      gain.connect(this.master);
      osc.start(now + idx * 0.14);
      osc.stop(now + idx * 0.14 + 0.75);
    });
  }

  stop(): void {
    this.isPlaying = false;
    if (this.timer !== null) {
      window.clearInterval(this.timer);
      this.timer = null;
    }
  }
}

export const synthEngine = new SynthAudioEngine();
