import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Feedback, Recording, User } from '../core/models';
import { SessionService } from '../core/session.service';
import { ToastService } from '../core/toast.service';
import { StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-feedbacks',
  standalone: true,
  imports: [DatePipe, RouterLink, StatusComponent],
  template: `
    <div class="page">
      <div class="page-head">
        <div><h1>{{ admin ? 'Feedbacks' : 'Mes feedbacks' }}</h1><p>{{ admin ? 'Écoutez la réponse, ajustez les notes si nécessaire, puis validez.' : 'Chaque note est calculée à partir de votre voix et de votre texte, puis relue par votre formateur.' }}</p></div>
        @if (admin) {
          <button type="button" class="btn sm" [attr.aria-pressed]="onlyPending()" [class.primary]="onlyPending()" (click)="onlyPending.set(!onlyPending())">Seulement à valider</button>
        }
      </div>
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
      @for (r of failed(); track r.id) {
        <div class="notice bad row between">
          <span>L'enregistrement du {{ r.dateCreation | date: 'd MMM à HH:mm' }} n'a pas pu être analysé. {{ r.derniereErreur }}</span>
          <button type="button" class="btn sm" (click)="retry(r)">Relancer l'analyse</button>
        </div>
      }
      <div class="card table-wrap">
        <table>
          <thead><tr>@if (admin) { <th>Apprenant</th> }<th>Date</th><th>Contexte</th><th>Note</th><th>Niveau</th><th>État</th><th></th></tr></thead>
          <tbody>
            @for (f of shown(); track f.id) {
              <tr>
                @if (admin) { <td>{{ name(f.userId) }}</td> }
                <td class="num">{{ f.dateGeneration | date: 'd MMM y, HH:mm' }}</td>
                <td>{{ f.simulationId ? 'Examen blanc' : 'Exercice' }}</td>
                <td class="num"><strong>{{ f.scoreGlobal }}</strong>/20</td><td>{{ f.niveauEstime }}</td>
                <td><app-status [code]="f.statut" /></td>
                <td><a [routerLink]="['/feedbacks', f.id]">Lire</a></td>
              </tr>
            } @empty { <tr><td colspan="7" class="muted">{{ error() ? 'Liste indisponible.' : loaded() ? 'Aucun feedback à afficher.' : 'Chargement…' }}</td></tr> }
          </tbody>
        </table>
      </div>
    </div>
  `,
})
export class FeedbacksComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly session = inject(SessionService);
  private readonly toast = inject(ToastService);
  readonly admin = this.session.isAdmin();
  readonly feedbacks = signal<Feedback[]>([]);
  readonly failed = signal<Recording[]>([]);
  private readonly users = signal<User[]>([]);
  readonly onlyPending = signal(this.admin);
  readonly loaded = signal(false);
  readonly error = signal('');
  readonly shown = computed(() => this.feedbacks().filter((f) => !this.onlyPending() || f.statut === 'GENERE'));

  async ngOnInit(): Promise<void> {
    const me = this.session.me();
    if (!me) return;
    try {
      this.feedbacks.set((await this.api.feedbacks(this.admin ? {} : { userId: me.id })).sort((a, b) => b.id - a.id));
      if (this.admin) this.users.set(await this.api.users());
      else this.failed.set((await this.api.recordings(me.id)).filter((r) => r.statut === 'ECHEC' && r.nbTentatives < 3));
    } catch (e) {
      this.error.set(this.api.message(e));
    } finally {
      this.loaded.set(true);
    }
  }

  async retry(recording: Recording): Promise<void> {
    try {
      const result = await this.api.retryRecording(recording.id);
      if (result.statut === 'ECHEC') this.toast.error(result.derniereErreur ?? "L'analyse a encore échoué.");
      else this.toast.ok('Analyse relancée. Le feedback arrive dans quelques secondes.');
      await this.ngOnInit();
    } catch (e) {
      this.toast.error(this.api.message(e));
    }
  }

  name(id: number): string {
    const user = this.users().find((u) => u.id === id);
    return user ? `${user.prenom} ${user.nom}` : `n° ${id}`;
  }
}
