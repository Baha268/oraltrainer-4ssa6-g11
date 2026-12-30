import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Alert, Exam, Feedback, Progress, Recommendation, User, label } from '../core/models';
import { SessionService } from '../core/session.service';
import { ToastService } from '../core/toast.service';
import { LevelScaleComponent, StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [DatePipe, LevelScaleComponent, RouterLink, StatusComponent],
  template: `
    <div class="page">
      <div class="page-head">
        <h1>Bonjour {{ session.me()?.prenom }}</h1>
      </div>
      @if (error()) {
        <p class="notice bad" role="alert">{{ error() }}</p>
      }
      @if (session.isAdmin()) {
        <div class="cols">
          <section class="card stack">
            <div class="row between"><h2>Feedbacks à valider</h2><a routerLink="/feedbacks" class="small">Tout voir</a></div>
            @for (f of toReview().slice(0, 6); track f.id) {
              <a class="line" [routerLink]="['/feedbacks', f.id]">
                <span>{{ name(f.userId) }}<small>{{ f.dateGeneration | date: 'd MMM à HH:mm' }}</small></span>
                <strong class="num">{{ f.scoreGlobal }}/20</strong>
              </a>
            } @empty {
              @if (ready().has('feedbacks')) { <p class="muted">Aucun feedback n'attend votre validation.</p> }
            }
          </section>
          <section class="card stack">
            <h2>Alertes de progression</h2>
            @for (a of alerts(); track a.id) {
              <div class="alert">
                <div class="row between"><app-status [code]="a.type" /><a [routerLink]="['/progression', a.userId]" class="small">{{ name(a.userId) }}</a></div>
                <p>{{ a.message }}</p>
                <div><button type="button" class="btn sm" (click)="resolve(a)">Marquer comme traitée</button></div>
              </div>
            } @empty {
              @if (ready().has('alerts')) { <p class="muted">Aucune alerte ouverte.</p> }
            }
          </section>
        </div>
      } @else {
        <section class="hero">
          <div class="stack">
            <h2>{{ nextTitle() }}</h2>
            <p>{{ nextText() }}</p>
            <div class="row">
              <a class="btn go" [routerLink]="nextLink()">{{ runningExam() ? "Reprendre l'examen" : 'Commencer' }}</a>
              <a class="btn ghost" routerLink="/exercices">Choisir un autre exercice</a>
            </div>
          </div>
        </section>
        <div class="cols">
          <section class="card stack">
            <h2>Votre niveau</h2>
            @if (progress(); as p) {
              <app-level-scale [level]="p.niveauActuel" />
              <div class="row"><app-status [code]="p.tendance" /><span class="muted small">Dernière activité le {{ p.derniereActivite | date: 'd MMMM' }}</span></div>
              @for (g of p.objectifs.slice(0, 3); track g.id) {
                <div class="goal">
                  <div class="row between small"><span>{{ label(g.competence) }} vers {{ g.niveauCible }}</span><strong class="num">{{ g.pourcentageAtteint }} %</strong></div>
                  <div class="track"><div [style.width.%]="g.pourcentageAtteint"></div></div>
                </div>
              }
              <a routerLink="/progression" class="small">Voir ma progression</a>
            } @else if (ready().has('progress')) {
              <p class="muted">Votre niveau apparaîtra après votre premier exercice.</p>
            }
          </section>
          <section class="card stack">
            <div class="row between"><h2>Derniers feedbacks</h2><a routerLink="/feedbacks" class="small">Tout voir</a></div>
            @for (f of feedbacks().slice(0, 4); track f.id) {
              <a class="line" [routerLink]="['/feedbacks', f.id]">
                <span>Niveau {{ f.niveauEstime }}<small>{{ f.dateGeneration | date: 'd MMM à HH:mm' }}</small></span>
                <strong class="num">{{ f.scoreGlobal }}/20</strong>
              </a>
            } @empty {
              @if (ready().has('feedbacks')) { <p class="muted">Enregistrez une première réponse pour recevoir un feedback.</p> }
            }
          </section>
        </div>
      }
    </div>
  `,
  styles: `
    .hero { background: var(--ink); color: #fff; border-radius: 20px; padding: clamp(24px, 4vw, 44px); }
    .hero h2 { font-size: clamp(1.4rem, 1.1rem + 1.4vw, 2rem); max-width: 24ch; }
    .hero p { color: #c3d6d2; max-width: 56ch; }
    .go { background: var(--amber); border-color: var(--amber); color: #2c1b00; }
    .go:hover { background: #ffc478; border-color: #ffc478; }
    .ghost { background: transparent; color: #fff; border-color: #4d757d; }
    .ghost:hover { background: #1d454d; border-color: #7da0a6; }
    .line { display: flex; justify-content: space-between; align-items: center; padding: 10px 0; border-bottom: 1px solid var(--line); text-decoration: none; color: var(--ink); }
    .line:last-child { border-bottom: 0; }
    .line:hover span { text-decoration: underline; }
    .line small { display: block; color: var(--ink-2); }
    .alert { display: grid; gap: 8px; padding-bottom: 14px; border-bottom: 1px solid var(--line); }
    .alert:last-child { border-bottom: 0; padding-bottom: 0; }
    .goal { display: grid; gap: 5px; }
    .track { height: 8px; border-radius: 4px; background: #e5ebe8; overflow: hidden; }
    .track div { height: 100%; background: var(--accent); }
  `,
})
export class HomeComponent implements OnInit {
  readonly session = inject(SessionService);
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  readonly label = label;

  /** Blocs réellement chargés : un service arrêté ne doit pas afficher « aucun résultat ». */
  readonly ready = signal<ReadonlySet<string>>(new Set());
  readonly error = signal('');
  readonly progress = signal<Progress | null>(null);
  readonly feedbacks = signal<Feedback[]>([]);
  readonly recommendation = signal<Recommendation | null>(null);
  readonly runningExam = signal<Exam | null>(null);
  readonly toReview = signal<Feedback[]>([]);
  readonly alerts = signal<Alert[]>([]);
  private readonly users = signal<User[]>([]);

  async ngOnInit(): Promise<void> {
    const me = this.session.me();
    if (!me) return;
    // Chaque bloc est indépendant : un service arrêté n'empêche pas d'afficher les autres
    if (this.session.isAdmin()) {
      await Promise.all([
        this.load('users', this.api.users(), this.users.set),
        this.load('feedbacks', this.api.feedbacks({ statut: 'GENERE' }), (f) => this.toReview.set(f.sort((a, b) => b.id - a.id))),
        this.load('alerts', this.api.alerts({ formateurId: me.id, traitee: false }), this.alerts.set),
      ]);
    } else {
      await Promise.all([
        this.load('progress', this.api.progress(me.id), this.progress.set),
        this.load('feedbacks', this.api.feedbacks({ userId: me.id }), (f) => this.feedbacks.set(f.sort((a, b) => b.id - a.id))),
        this.load('recommendations', this.api.recommendations(me.id), (r) => this.recommendation.set(r.find((x) => x.exercicesRecommandes.length > 0) ?? null)),
        this.load('exams', this.api.exams(me.id), (e) => this.runningExam.set(e.find((x) => x.statut === 'EN_COURS') ?? null)),
      ]);
    }
  }

  nextTitle(): string {
    if (this.runningExam()) return 'Un examen blanc est en cours';
    const recommended = this.recommendation()?.exercicesRecommandes[0].titre;
    if (recommended) return recommended;
    // « Première réponse » seulement quand on sait que l'apprenant n'en a pas
    if (this.feedbacks().length) return 'Choisissez votre prochain exercice';
    return this.ready().has('feedbacks') ? 'Enregistrez votre première réponse' : "Entraînez-vous à l'oral";
  }
  nextText(): string {
    if (this.runningExam()) return "Reprenez à l'étape où vous vous êtes arrêté.";
    const r = this.recommendation();
    return r
      ? `Votre compétence à renforcer est « ${label(r.competenceFaible).toLowerCase()} » (${r.scoreActuel}/20). Cet exercice la travaille.`
      : 'Choisissez un exercice, parlez une à deux minutes et recevez votre feedback.';
  }
  nextLink(): unknown[] {
    const exam = this.runningExam();
    if (exam) return ['/examens', exam.id];
    const exercise = this.recommendation()?.exercicesRecommandes[0];
    return exercise ? ['/exercices', exercise.id] : ['/exercices'];
  }

  name(userId: number): string {
    const user = this.users().find((u) => u.id === userId);
    return user ? `${user.prenom} ${user.nom}` : `Apprenant n° ${userId}`;
  }

  async resolve(alert: Alert): Promise<void> {
    try {
      await this.api.resolveAlert(alert.id);
      this.alerts.update((all) => all.filter((a) => a.id !== alert.id));
      this.toast.ok('Alerte traitée.');
    } catch (e) {
      this.toast.error(this.api.message(e));
    }
  }

  private async load<T>(block: string, request: Promise<T>, use: (value: T) => void): Promise<void> {
    try {
      use(await request);
    } catch (e) {
      // 404 : l'apprenant n'a pas encore de progression, ce n'est pas une erreur
      if (!(e instanceof HttpErrorResponse && e.status === 404)) {
        this.error.set(this.api.message(e));
        return;
      }
    }
    this.ready.update((done) => new Set(done).add(block));
  }
}
