import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { Certification, LEVELS, Level, Progress, SKILLS, Skill, label } from '../core/models';
import { SessionService } from '../core/session.service';
import { ToastService } from '../core/toast.service';
import { SkillChartComponent } from '../shared/skill-chart.component';
import { LevelScaleComponent, StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-progress',
  standalone: true,
  imports: [DatePipe, FormsModule, LevelScaleComponent, SkillChartComponent, StatusComponent],
  template: `
    <div class="page">
      <div class="page-head"><h1>{{ other() ? 'Progression de ' + owner() : 'Ma progression' }}</h1></div>
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
      @if (empty()) { <p class="empty">Aucune mesure pour le moment. La progression démarre avec le premier feedback.</p> }
      @if (progress(); as p) {
        <section class="card level">
          <div class="stack"><h2>Niveau actuel</h2><app-level-scale [level]="p.niveauActuel" /></div>
          <div class="stack"><h2>Tendance</h2><div><app-status [code]="p.tendance" /></div></div>
        </section>
        @if (charts().length) {
          <section class="stack">
            <h2>Notes par compétence</h2>
            <div class="charts">
              @for (c of charts(); track c.skill) { <div class="card"><app-skill-chart [skill]="c.skill" [history]="c.points" /></div> }
            </div>
            <details class="card">
              <summary>Voir les mesures dans un tableau</summary>
              <div class="table-wrap"><table>
                <thead><tr><th>Date</th><th>Compétence</th><th>Note</th><th>Niveau</th><th>Origine</th></tr></thead>
                <tbody>@for (h of history(); track h.id) {
                  <tr><td class="num">{{ h.dateMesure | date: 'd MMM y, HH:mm' }}</td><td>{{ label(h.competence) }}</td><td class="num">{{ h.score }}/20</td><td>{{ h.niveau }}</td><td>{{ h.source === 'SIMULATION' ? 'Examen blanc' : 'Exercice' }}</td></tr>
                }</tbody>
              </table></div>
            </details>
          </section>
        }
        <div class="cols">
          <section class="card stack">
            <h2>Objectifs</h2>
            @for (g of p.objectifs; track g.id) {
              <div class="stack tight">
                <div class="row between"><span>{{ label(g.competence) }} vers {{ g.niveauCible }}</span><app-status [code]="g.statut" /></div>
                <div class="track"><div [style.width.%]="g.pourcentageAtteint"></div></div>
                <span class="small muted num">{{ g.pourcentageAtteint }} %@if (g.echeance) { · échéance le {{ g.echeance | date: 'd MMM y' }} }</span>
              </div>
            } @empty { <p class="muted">Aucun objectif fixé.</p> }
            <form class="goal-form" (ngSubmit)="addGoal()">
              <label class="field"><span>Compétence</span><select name="competence" [(ngModel)]="goal.competence">@for (s of skills; track s) { <option [value]="s">{{ label(s) }}</option> }</select></label>
              <label class="field"><span>Niveau visé</span><select name="niveau" [(ngModel)]="goal.niveauCible">@for (l of levels; track l) { <option>{{ l }}</option> }</select></label>
              <label class="field"><span>Échéance</span><input type="date" name="echeance" [(ngModel)]="goal.echeance" [min]="today" /></label>
              <button class="btn">Ajouter l'objectif</button>
            </form>
          </section>
          <section class="card stack">
            <h2>Attestations</h2>
            @for (a of p.attestations; track a.id) {
              <div class="cert"><strong>Niveau {{ a.niveau }}</strong><span class="small muted">{{ certificationName(a.certificationId) }}, le {{ a.dateEmission | date: 'd MMMM y' }}</span><code>{{ a.codeVerification }}</code></div>
            } @empty { <p class="muted">Aucune attestation délivrée.</p> }
            @if (session.isAdmin() && other()) {
              <form class="goal-form" (ngSubmit)="issue()">
                <label class="field"><span>Certification</span><select name="certification" [(ngModel)]="certificationId">@for (c of certifications(); track c.id) { <option [ngValue]="c.id">{{ c.libelle }}</option> }</select></label>
                <button class="btn">Délivrer une attestation {{ p.niveauActuel }}</button>
              </form>
            }
          </section>
        </div>
      }
    </div>
  `,
  styles: `
    .level { display: grid; grid-template-columns: minmax(0, 3fr) minmax(0, 1fr); gap: 28px; }
    .charts { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 280px), 1fr)); gap: 16px; }
    .tight { gap: 6px; }
    .track { height: 8px; border-radius: 4px; background: #e5ebe8; overflow: hidden; }
    .track div { height: 100%; background: var(--accent); }
    .goal-form { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 12px; align-items: end; padding-top: 14px; border-top: 1px solid var(--line); }
    .cert { display: grid; gap: 2px; padding: 14px 16px; border-radius: 12px; background: var(--accent-soft); }
    summary { cursor: pointer; font-weight: 600; }
    @media (max-width: 640px) { .level { grid-template-columns: minmax(0, 1fr); } }
  `,
})
export class ProgressComponent implements OnInit {
  readonly userId = input<string>();
  private readonly api = inject(ApiService);
  readonly session = inject(SessionService);
  private readonly toast = inject(ToastService);
  readonly label = label;
  readonly skills = SKILLS;
  readonly levels = LEVELS;
  readonly today = new Date().toISOString().slice(0, 10);

  readonly progress = signal<Progress | null>(null);
  readonly certifications = signal<Certification[]>([]);
  readonly empty = signal(false);
  readonly error = signal('');
  readonly owner = signal('');
  readonly learnerId = computed(() => Number(this.userId() ?? this.session.me()?.id));
  readonly other = computed(() => this.learnerId() !== this.session.me()?.id);
  readonly history = computed(() => [...(this.progress()?.historiques ?? [])].sort((a, b) => b.dateMesure.localeCompare(a.dateMesure)));
  readonly charts = computed(() =>
    SKILLS.map((skill) => ({ skill, points: this.history().filter((h) => h.competence === skill) })).filter((c) => c.points.length > 0),
  );
  goal: { competence: Skill; niveauCible: Level; echeance: string } = { competence: 'FLUIDITE', niveauCible: 'B2', echeance: '' };
  certificationId: number | null = null;

  async ngOnInit(): Promise<void> {
    await this.load();
    try {
      this.certifications.set(await this.api.certifications());
      this.certificationId = this.certifications()[0]?.id ?? null;
      if (this.other()) {
        const user = (await this.api.users()).find((u) => u.id === this.learnerId());
        this.owner.set(user ? `${user.prenom} ${user.nom}` : `l'apprenant n° ${this.learnerId()}`);
      }
    } catch (e) {
      this.error.set(this.api.message(e));
    }
  }

  async addGoal(): Promise<void> {
    await this.act(() => this.api.createGoal(this.learnerId(), { ...this.goal, echeance: this.goal.echeance || null }), 'Objectif ajouté.');
  }

  async issue(): Promise<void> {
    const level = this.progress()?.niveauActuel;
    const certification = this.certificationId;
    if (!level || !certification) return;
    await this.act(() => this.api.issueCertificate(this.learnerId(), certification, level), "Attestation délivrée. L'apprenant est prévenu.");
  }

  certificationName = (id: number) => this.certifications().find((c) => c.id === id)?.libelle ?? `Certification n° ${id}`;

  private async act(action: () => Promise<unknown>, done: string): Promise<void> {
    try {
      await action();
      this.toast.ok(done);
      await this.load();
    } catch (e) {
      this.toast.error(this.api.message(e));
    }
  }

  private async load(): Promise<void> {
    try {
      this.progress.set(await this.api.progress(this.learnerId()));
      this.empty.set(false);
    } catch (e) {
      if (e instanceof HttpErrorResponse && e.status === 404) this.empty.set(true);
      else this.error.set(this.api.message(e));
    }
  }
}
