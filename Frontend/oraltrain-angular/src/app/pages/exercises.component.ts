import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Exercise, LEVELS, Level, label } from '../core/models';

@Component({
  selector: 'app-exercises',
  standalone: true,
  imports: [RouterLink],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>Exercices</h1><p>Choisissez un thème et parlez. Le feedback arrive quelques secondes après l'envoi.</p></div>
        <div class="row" role="group" aria-label="Filtrer par niveau">
          <button type="button" class="btn sm" [class.primary]="!level()" [attr.aria-pressed]="!level()" (click)="level.set(null)">Tous</button>
          @for (l of levels(); track l) {
            <button type="button" class="btn sm" [class.primary]="level() === l" [attr.aria-pressed]="level() === l" (click)="level.set(l)">{{ l }}</button>
          }
        </div>
      </div>
      @if (error()) {
        <p class="notice bad" role="alert">{{ error() }}</p>
      } @else if (!loaded()) {
        <p class="muted" role="status">Chargement des exercices…</p>
      } @else {
        <ul>
          @for (e of shown(); track e.id) {
            <li>
              <a [routerLink]="['/exercices', e.id]">
                <span class="lvl">{{ e.niveau }}</span>
                <span class="main"><strong>{{ e.titre }}</strong><span class="muted">{{ e.consigne }}</span></span>
                <span class="pill">{{ label(e.type) }}</span>
              </a>
            </li>
          } @empty {
            <li class="empty">Aucun exercice publié pour ce niveau.</li>
          }
        </ul>
      }
    </div>
  `,
  styles: `
    ul { display: grid; gap: 10px; }
    a { display: grid; grid-template-columns: 56px minmax(0, 1fr) auto; gap: 18px; align-items: center; background: var(--card); border: 1px solid var(--line); border-radius: var(--radius); padding: 16px 20px; text-decoration: none; color: var(--ink); }
    a:hover { border-color: var(--accent); }
    .lvl { font: 700 1.4rem var(--display); color: var(--accent-dark); }
    .main { display: grid; gap: 3px; }
    @media (max-width: 560px) { a { grid-template-columns: 44px minmax(0, 1fr); } .pill { grid-column: 2; justify-self: start; } }
  `,
})
export class ExercisesComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly label = label;
  readonly exercises = signal<Exercise[]>([]);
  readonly level = signal<Level | null>(null);
  readonly loaded = signal(false);
  readonly error = signal('');
  readonly levels = computed(() => LEVELS.filter((l) => this.exercises().some((e) => e.niveau === l)));
  readonly shown = computed(() => this.exercises().filter((e) => !this.level() || e.niveau === this.level()));

  async ngOnInit(): Promise<void> {
    try {
      this.exercises.set(await this.api.exercises());
      this.loaded.set(true);
    } catch (e) {
      this.error.set(this.api.message(e));
    }
  }
}
