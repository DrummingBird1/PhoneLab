export class Sparkline {
  private canvas: HTMLCanvasElement;
  private ctx: CanvasRenderingContext2D;
  private values: number[] = [];
  private readonly max: number;
  /** Samples kept for the expanded view; the card itself shows the last `max`. */
  private static readonly HISTORY = 600;
  private dpr: number;

  constructor(canvas: HTMLCanvasElement, capacity = 60) {
    const ctx = canvas.getContext("2d");
    if (!ctx) throw new Error("2d context unavailable");
    this.canvas = canvas;
    this.ctx = ctx;
    this.max = capacity;
    this.dpr = Math.min(window.devicePixelRatio || 1, 2);
    this.resize();
    // The card's CSS may not have laid out yet on the very first synchronous
    // pass (constructed immediately on module load) — correct once after the
    // browser has painted, so the canvas doesn't stay stuck at a 0/1px buffer.
    requestAnimationFrame(() => this.resize());
    window.addEventListener("resize", () => this.resize());
    window.addEventListener("orientationchange", () => this.resize());
  }

  resize() {
    const rect = this.canvas.getBoundingClientRect();
    const w = Math.max(rect.width, 1);
    const h = Math.max(rect.height || 44, 1);
    this.canvas.width = Math.round(w * this.dpr);
    this.canvas.height = Math.round(h * this.dpr);
    this.ctx.setTransform(this.dpr, 0, 0, this.dpr, 0, 0);
    if (this.values.length) this.draw();
  }

  push(value: number) {
    if (!Number.isFinite(value)) return;
    this.values.push(value);
    if (this.values.length > Math.max(this.max, Sparkline.HISTORY)) this.values.shift();
    // A hidden canvas (compact mode, filtered card) keeps its history but isn't painted.
    if (this.canvas.offsetParent !== null) this.draw();
  }

  private draw() {
    const rect = this.canvas.getBoundingClientRect();
    const w = rect.width || 240;
    const h = rect.height || 44;
    const ctx = this.ctx;
    // The canvas changes size when its card is expanded or closed.
    if (this.canvas.width !== Math.round(Math.max(w, 1) * this.dpr)) {
      this.resize();
      return;
    }
    ctx.clearRect(0, 0, w, h);
    const expanded = this.canvas.closest(".focus-overlay") !== null;
    const capacity = expanded ? Math.max(this.values.length, this.max) : this.max;
    const shown = this.values.slice(-capacity);
    if (shown.length < 2) return;

    let lo = Math.min(...shown);
    let hi = Math.max(...shown);
    const stats = expanded ? rangeLabel(shown) : "";
    if (hi - lo < 1e-6) {
      lo -= 1;
      hi += 1;
    }
    const pad = (hi - lo) * 0.12;
    lo -= pad;
    hi += pad;

    const stepX = w / (capacity - 1);
    const startIdx = capacity - shown.length;

    const grad = ctx.createLinearGradient(0, 0, 0, h);
    grad.addColorStop(0, "rgba(79, 216, 196, 0.35)");
    grad.addColorStop(1, "rgba(79, 216, 196, 0)");

    ctx.beginPath();
    shown.forEach((v, i) => {
      const x = (startIdx + i) * stepX;
      const y = h - ((v - lo) / (hi - lo)) * h;
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    });
    const lastX = (startIdx + shown.length - 1) * stepX;
    ctx.lineTo(lastX, h);
    ctx.lineTo(startIdx * stepX, h);
    ctx.closePath();
    ctx.fillStyle = grad;
    ctx.fill();

    ctx.beginPath();
    shown.forEach((v, i) => {
      const x = (startIdx + i) * stepX;
      const y = h - ((v - lo) / (hi - lo)) * h;
      if (i === 0) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    });
    ctx.strokeStyle = getComputedStyle(this.canvas).getPropertyValue("--accent").trim() || "#4fd8c4";
    ctx.lineWidth = 1.6;
    ctx.lineJoin = "round";
    ctx.stroke();

    if (stats) {
      ctx.fillStyle = getComputedStyle(this.canvas).getPropertyValue("--text-dim").trim();
      ctx.font = "12px ui-monospace, Consolas, monospace";
      ctx.direction = "ltr";
      ctx.textAlign = "left";
      ctx.fillText(stats, 4, 13);
    }
  }
}

/** Lowest, average and highest, written with symbols so it needs no translation. */
export function rangeLabel(values: number[]): string {
  const avg = values.reduce((sum, v) => sum + v, 0) / values.length;
  const f = (v: number) => (Math.abs(v) >= 100 ? v.toFixed(0) : v.toFixed(2));
  return `↓ ${f(Math.min(...values))}   ~ ${f(avg)}   ↑ ${f(Math.max(...values))}`;
}
