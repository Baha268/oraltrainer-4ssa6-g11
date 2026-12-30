import { DatePipe } from '@angular/common';
import { Component, computed, input, signal } from '@angular/core';
import { ScorePoint, Skill, label } from '../core/models';

const W = 280;
const H = 110;
const PAD = { left: 22, right: 14, top: 10, bottom: 10 };

/** Évolution d'une compétence, toujours sur la même échelle de 0 à 20 pour comparer d'un graphique à l'autre. */
@Component({
  selector: 'app-skill-chart',
  standalone: true,
  imports: [DatePipe],
  template: `
    <div class="top"><h3>{{ name() }}</h3><span class="num">{{ last() }}<small>/20</small></span></div>
    <svg [attr.viewBox]="'0 0 ' + w + ' ' + h" role="img" [attr.aria-label]="summary()" (pointermove)="hover($event)" (pointerleave)="active.set(null)">
      @for (tick of ticks; track tick) {
        <line [attr.x1]="left" [attr.x2]="w - right" [attr.y1]="y(tick)" [attr.y2]="y(tick)" class="grid" />
        <text x="0" [attr.y]="y(tick) + 4">{{ tick }}</text>
      }
      @if (active(); as p) {
        <line [attr.x1]="p.x" [attr.x2]="p.x" [attr.y1]="y(20)" [attr.y2]="y(0)" class="cross" />
      }
      <polyline [attr.points]="line()" class="line" />
      @for (p of points(); track p.id) {
        <circle [attr.cx]="p.x" [attr.cy]="p.y" [attr.r]="active()?.id === p.id ? 6 : 4" />
      }
    </svg>
    <p class="small muted tip">
      @if (active(); as p) {
        <strong class="num">{{ p.score }}/20</strong> le {{ p.date | date: 'd MMM y à HH:mm' }}
      } @else {
        {{ points().length }} mesure{{ points().length > 1 ? 's' : '' }}
      }
    </p>
  `,
  styles: `
    :host { display: grid; gap: 6px; }
    .top { display: flex; justify-content: space-between; align-items: baseline; }
    .top span { font-weight: 700; font-size: 1.1rem; }
    small { color: var(--ink-2); font-weight: 400; }
    svg { width: 100%; height: auto; touch-action: pan-y; }
    text { font-size: 11px; fill: var(--ink-2); }
    .grid { stroke: var(--line); stroke-width: 1; }
    .cross { stroke: var(--ink-3); stroke-width: 1; }
    .line { fill: none; stroke: var(--accent); stroke-width: 2; stroke-linejoin: round; stroke-linecap: round; }
    circle { fill: var(--accent); stroke: var(--card); stroke-width: 2; }
    .tip { min-height: 1.6em; }
  `,
})
export class SkillChartComponent {
  readonly skill = input.required<Skill>();
  readonly history = input.required<ScorePoint[]>();
  readonly w = W;
  readonly h = H;
  readonly left = PAD.left;
  readonly right = PAD.right;
  readonly ticks = [0, 10, 20];
  readonly active = signal<{ id: number; x: number; score: number; date: string } | null>(null);

  readonly name = computed(() => label(this.skill()));
  readonly points = computed(() => {
    const sorted = [...this.history()].sort((a, b) => a.dateMesure.localeCompare(b.dateMesure)).slice(-12);
    const step = sorted.length > 1 ? (W - PAD.left - PAD.right) / (sorted.length - 1) : 0;
    return sorted.map((p, i) => ({
      id: p.id,
      score: p.score,
      date: p.dateMesure,
      x: sorted.length > 1 ? PAD.left + i * step : (W + PAD.left - PAD.right) / 2,
      y: this.y(p.score),
    }));
  });
  readonly line = computed(() => this.points().map((p) => `${p.x},${p.y}`).join(' '));
  readonly last = computed(() => this.points().at(-1)?.score ?? '–');
  readonly summary = computed(() => `${this.name()} : ${this.points().map((p) => p.score).join(', ')} sur 20`);

  y(score: number): number {
    return H - PAD.bottom - (score / 20) * (H - PAD.top - PAD.bottom);
  }

  hover(event: PointerEvent): void {
    const box = (event.currentTarget as SVGElement).getBoundingClientRect();
    const x = ((event.clientX - box.left) / box.width) * W;
    this.active.set(this.points().reduce((best, p) => (Math.abs(p.x - x) < Math.abs(best.x - x) ? p : best)));
  }
}
