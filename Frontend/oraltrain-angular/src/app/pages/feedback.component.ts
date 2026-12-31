import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, inject, input, numberAttribute, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { FeedbackContext, Skill, label } from '../core/models';
import { SessionService } from '../core/session.service';
import { ToastService } from '../core/toast.service';
import { LevelScaleComponent, ScoreComponent, StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-feedback',
  standalone: true,
  imports: [DatePipe, FormsModule, LevelScaleComponent, RouterLink, ScoreComponent, StatusComponent],
  template: `
    <div class="page">
      <a routerLink="/feedbacks" class="small">Retour aux feedbacks</a>
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
      @if (context(); as c) {
        <div class="page-head">
          <div><h1>{{ c.exercice?.titre ?? (c.feedback.simulationId ? 'Examen blanc' : 'Feedback') }}</h1><p>{{ c.feedback.dateGeneration | date: 'd MMMM y à HH:mm' }}</p></div>
          <app-status [code]="c.feedback.statut" />
        </div>
        @if (c.donneesPartielles) { <p class="notice">Un service ne répond pas : certaines informations manquent sur cette page.</p> }
        <div class="layout">
          <div class="stack">
            <section class="card stack">
              <span class="big num">{{ c.feedback.scoreGlobal }}<small>/20</small></span>
              <app-level-scale [level]="c.feedback.niveauEstime" />
              @if (audio()) { <audio controls [src]="audio()"></audio> }
              @else { <button type="button" class="btn" (click)="listen(c.feedback.recordingId)">Réécouter la réponse</button> }
              @if (c.analyseVocale; as a) {
                <dl>
                  @if (a.debitMotsParMin > 0) { <div><dt>Débit</dt><dd class="num">{{ round(a.debitMotsParMin) }} mots/min</dd></div> }
                  <div><dt>Pauses</dt><dd class="num">{{ a.nbPauses }}@if (a.nbPauses) { ({{ a.dureeMoyennePauseSec }} s en moyenne) }</dd></div>
                  <div><dt>Hauteur de voix</dt><dd class="num">{{ round(a.hauteurMoyenneHz) }} Hz ± {{ round(a.variationHauteur) }}</dd></div>
                </dl>
              }
            </section>
            @if (c.transcription; as t) {
              <section class="card stack">
                <h2>{{ session.isAdmin() ? "Texte de l'élève" : 'Votre texte' }}</h2>
                <p class="prewrap">{{ t.texte }}</p>
                <p class="small muted">{{ textOrigin(t.confiance) }}</p>
              </section>
            }
          </div>
          <div class="stack">
            <section class="card stack">
              <h2>Notes par critère</h2>
              @for (s of c.feedback.scoresCriteres; track s.critere) {
                <app-score [score]="s" />
                @if (editing()) {
                  <label class="row small">Nouvelle note
                    <input type="range" min="0" max="20" step="0.5" [(ngModel)]="edited[s.critere]" /><strong class="num">{{ edited[s.critere] }}</strong>
                  </label>
                }
              }
              @if (session.isAdmin() && c.feedback.statut === 'GENERE') {
                <div class="row">
                  @if (editing()) {
                    <button type="button" class="btn primary" (click)="adjust()" [disabled]="busy()">Enregistrer les notes</button>
                    <button type="button" class="btn" (click)="editing.set(false)">Annuler</button>
                  } @else {
                    <button type="button" class="btn primary" (click)="validate()" [disabled]="busy()">Valider ce feedback</button>
                    <button type="button" class="btn" (click)="edit()">Ajuster les notes</button>
                  }
                </div>
              }
            </section>
            @if (c.feedback.corrections.length) {
              <section class="card stack"><h2>Corrections</h2>
                <ul class="stack">
                  @for (k of c.feedback.corrections; track $index) {
                    <li><p><del>{{ k.extraitOriginal }}</del> <ins>{{ k.proposition }}</ins></p><p class="small muted">{{ k.explication }}</p></li>
                  }
                </ul>
              </section>
            }
            @if (c.feedback.recommandations.length) {
              <section class="card stack"><h2>Pour progresser</h2>
                <ul class="stack">@for (r of c.feedback.recommandations; track $index) { <li>{{ r.description }}</li> }</ul>
                @if (c.feedback.exerciseId && !session.isAdmin()) { <div><a class="btn" [routerLink]="['/exercices', c.feedback.exerciseId]">Refaire l'exercice</a></div> }
              </section>
            }
          </div>
        </div>
      }
    </div>
  `,
  styles: `
    .layout { display: grid; grid-template-columns: minmax(0, 5fr) minmax(0, 7fr); gap: 20px; align-items: start; }
    .big { font: 700 3.2rem/1 var(--display); }
    .big small { font-size: 1.2rem; color: var(--ink-2); }
    audio { width: 100%; }
    dl { margin: 0; display: grid; gap: 6px; }
    dl div { display: flex; justify-content: space-between; gap: 12px; }
    dt { color: var(--ink-2); } dd { margin: 0; font-weight: 600; }
    del { color: #9a2414; text-decoration-thickness: 2px; } ins { color: var(--accent-dark); font-weight: 600; text-decoration: none; margin-left: 8px; }
    input[type='range'] { flex: 1; min-width: 120px; }
    @media (max-width: 860px) { .layout { grid-template-columns: minmax(0, 1fr); } }
  `,
})
export class FeedbackComponent implements OnInit, OnDestroy {
  readonly id = input.required({ transform: numberAttribute });
  private readonly api = inject(ApiService);
  readonly session = inject(SessionService);
  private readonly toast = inject(ToastService);
  readonly label = label;
  readonly round = Math.round;

  readonly context = signal<FeedbackContext | null>(null);
  readonly audio = signal('');
  readonly error = signal('');
  readonly editing = signal(false);
  readonly busy = signal(false);
  edited: Partial<Record<Skill, number>> = {};

  /** Une confiance n'est enregistrée que si l'élève n'a pas modifié le texte reconnu par le navigateur. */
  textOrigin(confiance: number): string {
    if (confiance > 0) return 'Transcrit automatiquement à partir de la voix.';
    return this.session.isAdmin() ? "Saisi ou corrigé par l'élève : comparez-le avec l'audio." : 'Saisi ou corrigé par vous.';
  }

  async ngOnInit(): Promise<void> {
    try {
      this.context.set(await this.api.feedbackContext(this.id()));
    } catch (e) {
      this.error.set(this.api.message(e));
    }
  }

  ngOnDestroy(): void {
    URL.revokeObjectURL(this.audio());
  }

  async listen(recordingId: number): Promise<void> {
    try {
      this.audio.set(URL.createObjectURL(await this.api.audio(recordingId)));
    } catch {
      this.toast.error("L'audio de cette réponse n'est pas disponible.");
    }
  }

  edit(): void {
    this.edited = Object.fromEntries(this.context()?.feedback.scoresCriteres.map((s) => [s.critere, s.scoreAjuste ?? s.score]) ?? []);
    this.editing.set(true);
  }

  validate = () => this.save((trainer) => this.api.validateFeedback(this.id(), trainer), 'Feedback validé. L’apprenant est prévenu.');

  adjust(): Promise<void> {
    const changed = (this.context()?.feedback.scoresCriteres ?? [])
      .map((s) => ({ critere: s.critere, before: s.scoreAjuste ?? s.score, score: this.edited[s.critere] ?? s.score }))
      .filter((s) => s.score !== s.before)
      .map(({ critere, score }) => ({ critere, score }));
    if (!changed.length) {
      this.toast.error('Modifiez au moins une note, ou validez le feedback tel quel.');
      return Promise.resolve();
    }
    return this.save((trainer) => this.api.adjustFeedback(this.id(), trainer, changed), 'Notes ajustées. L’apprenant est prévenu.');
  }

  private async save(action: (trainerId: number) => Promise<FeedbackContext['feedback']>, done: string): Promise<void> {
    const me = this.session.me();
    const context = this.context();
    if (!me || !context) return;
    this.busy.set(true);
    try {
      this.context.set({ ...context, feedback: await action(me.id) });
      this.editing.set(false);
      this.toast.ok(done);
    } catch (e) {
      this.toast.error(this.api.message(e));
    } finally {
      this.busy.set(false);
    }
  }
}
