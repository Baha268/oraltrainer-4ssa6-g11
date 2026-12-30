import { Component, OnDestroy, OnInit, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Exam, ExamDetail, ExamStep, label } from '../core/models';
import { SessionService } from '../core/session.service';
import { RecorderComponent, Take } from '../shared/recorder.component';
import { LevelScaleComponent, StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-exam',
  standalone: true,
  imports: [LevelScaleComponent, RecorderComponent, RouterLink, StatusComponent],
  template: `
    <div class="page narrow">
      <a routerLink="/examens" class="small">Retour aux examens</a>
      @if (exam(); as e) {
        <div class="stack">
          <div class="row"><app-status [code]="e.statut" /><span class="muted">{{ detail()?.certification?.libelle }}</span></div>
          <h1>{{ detail()?.sujet?.titre }}</h1>
          @if (detail()?.sujet?.indisponible) { <p class="notice">Le détail du sujet est momentanément indisponible. Vous pouvez continuer l'examen.</p> }
        </div>
        <ol class="steps">
          @for (s of e.etapes; track s.id) {
            <li [class.done]="s.statut === 'TERMINEE'" [class.now]="s.statut === 'EN_COURS'">
              <strong>{{ label(s.type) }}</strong><span class="small num">{{ minutes(s) }}@if (s.scoreFeedback !== null) { · {{ s.scoreFeedback }}/20 }</span>
            </li>
          }
        </ol>
        @switch (e.statut) {
          @case ('CREEE') {
            <section class="card stack">
              <p>Le chronomètre de préparation démarre dès que vous commencez. Gardez une feuille à portée de main.</p>
              <div><button type="button" class="btn primary" (click)="start()" [disabled]="busy()">Commencer l'examen</button></div>
            </section>
          }
          @case ('EN_COURS') {
            @if (current(); as step) {
              <section class="card stack">
                <h2>{{ label(step.type) }}</h2>
                @if (step.type === 'INTERACTION') {
                  <p class="muted">Répondez aux questions du jury dans un seul enregistrement.</p>
                  <ol class="questions">@for (q of step.relances; track q.id) { <li>{{ q.question }}</li> }</ol>
                } @else {
                  <p class="prompt prewrap">{{ detail()?.sujet?.consigne }}</p>
                }
                @if (step.type === 'PREPARATION') {
                  <div class="row between">
                    <span class="clock num" role="timer">{{ clock() }}</span>
                    <button type="button" class="btn primary" (click)="complete(step)" [disabled]="busy()">Je suis prêt</button>
                  </div>
                  @if (left() === 0) { <p class="notice">Le temps de préparation est écoulé. Passez au monologue.</p> }
                } @else {
                  @for (id of [step.id]; track id) {
                    <app-recorder [lang]="lang()" [maxSeconds]="step.dureeMaxSec" [busy]="busy()" (submitted)="answer(step, $event)" />
                  }
                }
              </section>
            }
          }
          @case ('EN_ATTENTE_FEEDBACK') {
            <section class="card stack" role="status"><h2>Correction en cours</h2><p class="muted">Vos deux réponses sont analysées. Le résultat s'affiche ici dès qu'il est prêt.</p></section>
          }
          @case ('TERMINEE') {
            @if (e.noteEstimee; as n) {
              <section class="card stack result">
                <div class="row between"><h2>Résultat estimé</h2><span class="big num">{{ n.scoreGlobal }}<small>/20</small></span></div>
                <app-level-scale [level]="n.niveauEstime" />
                <a routerLink="/feedbacks">Lire le feedback de chaque étape</a>
              </section>
            }
          }
        }
      }
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
    </div>
  `,
  styles: `
    .narrow { max-width: 780px; }
    ol { margin: 0; padding: 0; list-style: none; display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); gap: 8px; }
    .steps li { display: grid; padding: 12px 16px; border-radius: 12px; background: #e9eeeb; color: var(--ink-2); }
    .steps li.done { background: var(--accent-soft); color: var(--accent-dark); }
    .steps li.now { background: var(--ink); color: #fff; }
    .questions { grid-template-columns: minmax(0, 1fr); }
    .questions li { padding: 14px 18px; border-radius: 12px; background: var(--amber-soft); color: var(--ink); font-size: 1.05rem; }
    .prompt { font-size: 1.1rem; border-left: 4px solid var(--amber); padding-left: 18px; }
    .clock { font: 700 2.4rem var(--display); }
    .big { font: 700 2.4rem var(--display); }
    .big small { font-size: 1rem; color: var(--ink-2); }
  `,
})
export class ExamComponent implements OnInit, OnDestroy {
  readonly id = input.required({ transform: numberAttribute });
  private readonly api = inject(ApiService);
  private readonly session = inject(SessionService);
  readonly label = label;

  readonly detail = signal<ExamDetail | null>(null);
  readonly exam = signal<Exam | null>(null);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly left = signal(0);
  readonly current = computed(() => this.exam()?.etapes.find((s) => s.statut === 'EN_COURS'));
  readonly clock = computed(() => `${Math.floor(this.left() / 60)}:${String(this.left() % 60).padStart(2, '0')}`);
  private countdown?: ReturnType<typeof setInterval>;
  private poll?: ReturnType<typeof setTimeout>;
  private timedStep?: number;

  readonly lang = () => (this.detail()?.certification?.langue?.toUpperCase() === 'EN' ? 'en-US' : 'fr-FR');
  minutes = (s: ExamStep) => (s.dureeMaxSec % 60 ? `${s.dureeMaxSec} s` : `${s.dureeMaxSec / 60} min`);

  async ngOnInit(): Promise<void> {
    await this.run(async () => {
      const detail = await this.api.examDetails(this.id());
      this.detail.set(detail);
      this.show(detail.simulation);
    });
  }

  ngOnDestroy(): void {
    clearInterval(this.countdown);
    clearTimeout(this.poll);
  }

  start = () => this.run(async () => this.show(await this.api.startExam(this.id())));
  complete = (step: ExamStep) => this.run(async () => this.show(await this.api.completeStep(this.id(), step.id)));

  answer(step: ExamStep, take: Take): Promise<void> {
    return this.run(async () => {
      const exam = this.exam();
      if (!exam) return;
      const recording = await this.api.upload({
        ...take, userId: exam.userId, simulationId: exam.id, etapeId: step.id, langue: this.lang().slice(0, 2),
      });
      if (recording.statut === 'ECHEC') throw new Error(recording.derniereErreur ?? 'Analyse impossible. Recommencez votre réponse.');
      this.show(await this.api.completeStep(exam.id, step.id, recording.id));
    });
  }

  private show(exam: Exam): void {
    exam.etapes.sort((a, b) => a.ordre - b.ordre);
    this.exam.set(exam);
    const step = this.current();
    if (step?.type === 'PREPARATION' && this.timedStep !== step.id) {
      this.timedStep = step.id;
      this.left.set(exam.preparationRestanteSec ?? step.dureeMaxSec);
      this.countdown = setInterval(() => this.left.update((s) => Math.max(0, s - 1)), 1000);
    } else if (step?.type !== 'PREPARATION') {
      clearInterval(this.countdown);
    }
    if (exam.statut === 'EN_ATTENTE_FEEDBACK') this.poll = setTimeout(() => void this.refresh(), 2500);
    if (exam.statut === 'TERMINEE') void this.session.refreshNotifications();
  }

  private refresh = () => this.run(async () => this.show(await this.api.exam(this.id())));

  private async run(action: () => Promise<void>): Promise<void> {
    this.busy.set(true);
    this.error.set('');
    try {
      await action();
    } catch (e) {
      this.error.set(this.api.message(e));
    } finally {
      this.busy.set(false);
    }
  }
}
