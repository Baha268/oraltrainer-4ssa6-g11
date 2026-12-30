import { Component, computed, input } from '@angular/core';
import { CriterionScore, LEVELS, Level, label } from '../core/models';

/** Échelle CECRL : le niveau atteint est mis en évidence parmi les six. */
@Component({
  selector: 'app-level-scale',
  standalone: true,
  template: `
    @for (l of levels; track l) {
      <span [class.on]="l === level()" [class.past]="isPast(l)">{{ l }}</span>
    }
  `,
  host: { role: 'img', '[attr.aria-label]': '"Niveau " + level()' },
  styles: `
    :host { display: grid; grid-template-columns: repeat(6, 1fr); gap: 4px; }
    span { text-align: center; padding: 5px 0; border-radius: 7px; background: #e9eeeb; color: var(--ink-2); font-weight: 600; font-size: 0.86rem; }
    .past { background: var(--accent-soft); color: var(--accent-dark); }
    .on { background: var(--accent); color: #fff; }
  `,
})
export class LevelScaleComponent {
  readonly level = input.required<Level>();
  readonly levels = LEVELS;
  isPast = (l: Level) => LEVELS.indexOf(l) < LEVELS.indexOf(this.level());
}

/** Note d'un critère sur 20, avec son poids et son explication. */
@Component({
  selector: 'app-score',
  standalone: true,
  template: `
    <div class="top"><strong>{{ name() }}</strong><span class="num">{{ value() }}<small>/20</small></span></div>
    <div class="track"><div [style.width.%]="value() * 5"></div></div>
    @if (score().commentaire) {
      <p class="small muted">{{ score().commentaire }}</p>
    }
    @if (score().scoreAjuste !== null) {
      <p class="small muted">Ajusté par le formateur (note calculée : {{ score().score }}/20).</p>
    }
  `,
  styles: `
    :host { display: grid; gap: 6px; }
    .top { display: flex; justify-content: space-between; align-items: baseline; }
    .top span { font-weight: 700; }
    small { color: var(--ink-2); font-weight: 400; }
    .track { height: 8px; border-radius: 4px; background: #e5ebe8; overflow: hidden; }
    .track div { height: 100%; background: var(--accent); border-radius: 0 4px 4px 0; }
  `,
})
export class ScoreComponent {
  readonly score = input.required<CriterionScore>();
  readonly name = computed(() => label(this.score().critere));
  readonly value = computed(() => this.score().scoreAjuste ?? this.score().score);
}

const OK = ['VALIDE', 'AJUSTE', 'TERMINEE', 'ANALYSE', 'OUVERTE', 'ATTEINT', 'PUBLIE', 'ACTIF', 'HAUSSE'];
const WARN = ['GENERE', 'EN_COURS', 'EN_ATTENTE_FEEDBACK', 'EN_ANALYSE', 'EN_TRANSCRIPTION', 'RECU', 'BROUILLON', 'STAGNATION', 'INACTIVITE'];
const BAD = ['ECHEC', 'EN_RETARD', 'BAISSE', 'SUSPENDU', 'ABANDONNEE', 'OBJECTIF_EN_RETARD'];

@Component({
  selector: 'app-status',
  standalone: true,
  template: `<span class="pill" [class.ok]="kind() === 'ok'" [class.warn]="kind() === 'warn'" [class.bad]="kind() === 'bad'">{{ text() }}</span>`,
})
export class StatusComponent {
  readonly code = input.required<string>();
  readonly text = computed(() => label(this.code()));
  readonly kind = computed(() => (OK.includes(this.code()) ? 'ok' : WARN.includes(this.code()) ? 'warn' : BAD.includes(this.code()) ? 'bad' : ''));
}
