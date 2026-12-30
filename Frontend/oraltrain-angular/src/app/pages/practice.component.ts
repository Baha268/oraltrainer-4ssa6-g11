import { Component, OnInit, inject, input, numberAttribute, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Exercise, label } from '../core/models';
import { SessionService } from '../core/session.service';
import { RecorderComponent, Take } from '../shared/recorder.component';

@Component({
  selector: 'app-practice',
  standalone: true,
  imports: [RecorderComponent, RouterLink],
  template: `
    <div class="page narrow">
      <a routerLink="/exercices" class="small">Retour aux exercices</a>
      @if (exercise(); as e) {
        <div class="stack">
          <div class="row"><span class="pill ok">{{ e.niveau }}</span><span class="pill">{{ label(e.type) }}</span></div>
          <h1>{{ e.titre }}</h1>
          <p class="prompt prewrap">{{ e.consigne }}</p>
        </div>
        <section class="card">
          <app-recorder [lang]="lang()" [maxSeconds]="180" [busy]="sending()" (submitted)="send($event)" />
          @if (status()) { <p class="muted status" role="status">{{ status() }}</p> }
        </section>
        <p class="muted small">Parlez au moins 30 secondes. Vous avez 3 minutes. Des mots de liaison comme « cependant » ou « par exemple » améliorent la note de cohérence.</p>
      }
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
    </div>
  `,
  styles: `
    .narrow { max-width: 760px; }
    .prompt { font-size: 1.15rem; border-left: 4px solid var(--amber); padding-left: 18px; }
    .status { margin-top: 14px; }
  `,
})
export class PracticeComponent implements OnInit {
  readonly id = input.required({ transform: numberAttribute });
  private readonly api = inject(ApiService);
  private readonly session = inject(SessionService);
  private readonly router = inject(Router);
  readonly label = label;

  readonly exercise = signal<Exercise | null>(null);
  readonly sending = signal(false);
  readonly status = signal('');
  readonly error = signal('');

  readonly lang = () => (this.exercise()?.sujet?.certification?.langue?.toUpperCase() === 'EN' ? 'en-US' : 'fr-FR');

  async ngOnInit(): Promise<void> {
    try {
      this.exercise.set(await this.api.exercise(this.id()));
    } catch (e) {
      this.error.set(this.api.message(e));
    }
  }

  async send(take: Take): Promise<void> {
    const me = this.session.me();
    if (!me) return;
    this.sending.set(true);
    this.error.set('');
    this.status.set('Envoi et analyse de votre voix…');
    try {
      const recording = await this.api.upload({ ...take, userId: me.id, exerciseId: this.id(), langue: this.lang().slice(0, 2) });
      if (recording.statut === 'ECHEC') {
        this.error.set(recording.derniereErreur ?? "L'analyse a échoué. Réenregistrez votre réponse.");
        return;
      }
      this.status.set('Calcul de votre feedback…');
      const feedback = await this.api.waitForFeedback(me.id, recording.id);
      void this.session.refreshNotifications();
      if (feedback) {
        await this.router.navigate(['/feedbacks', feedback.id]);
      } else {
        this.error.set('Votre réponse est enregistrée, mais le feedback prend plus de temps que prévu. Il apparaîtra dans « Mes feedbacks ».');
      }
    } catch (e) {
      this.error.set(this.api.message(e));
    } finally {
      this.sending.set(false);
      this.status.set('');
    }
  }
}
