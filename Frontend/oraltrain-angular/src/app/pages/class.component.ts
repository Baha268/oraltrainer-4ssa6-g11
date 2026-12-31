import { Component, OnInit, computed, inject, input, numberAttribute, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Certification, ClassDashboard, Subject, User } from '../core/models';
import { SessionService } from '../core/session.service';
import { ToastService } from '../core/toast.service';
import { StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-class',
  standalone: true,
  imports: [FormsModule, RouterLink, StatusComponent],
  template: `
    <div class="page">
      <a routerLink="/classes" class="small">Retour aux classes</a>
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
      @if (dashboard(); as d) {
        <div class="page-head">
          <div><h1>{{ d.nom }}</h1><p>Niveau visé {{ d.niveau }}. @if (d.moyenneClasse !== null) { Moyenne de la classe : <strong class="num">{{ d.moyenneClasse }}/20</strong>. } @else if (d.donneesPartielles) { Moyenne indisponible pour le moment. }</p></div>
          <app-status [code]="d.statut" />
        </div>
        @if (d.donneesPartielles) { <p class="notice">Un service ne répond pas : certaines informations sont provisoires.</p> }
        <div class="card table-wrap">
          <table>
            <thead><tr><th>Apprenant</th><th>Niveau</th><th>Moyenne</th><th>Tendance</th><th>Alertes</th><th></th></tr></thead>
            <tbody>
              @for (r of rows(); track r.user.id) {
                <tr>
                  <td><strong>{{ r.user.prenom }} {{ r.user.nom }}</strong>@if (r.struggling) { <span class="pill bad flag">À accompagner</span> }</td>
                  @if (r.progress; as p) {
                    <td>{{ p.niveauActuel }}</td><td class="num">{{ p.moyenneScores }}/20</td><td><app-status [code]="p.tendance" /></td><td class="num">{{ p.nbAlertesOuvertes }}</td>
                  } @else { <td colspan="4" class="muted">{{ d.donneesPartielles ? 'Résultats indisponibles' : 'Pas encore de mesure' }}</td> }
                  <td><a [routerLink]="['/progression', r.user.id]">Progression</a></td>
                </tr>
              } @empty { <tr><td colspan="6" class="muted">Aucun apprenant inscrit.</td></tr> }
            </tbody>
          </table>
        </div>
        @if (session.isAdmin()) {
          <div class="cols">
            <form class="card stack" (ngSubmit)="enroll()">
              <h2>Inscrire un apprenant</h2>
              @if (candidates().length) {
                <label class="field"><span>Apprenant</span><select name="learner" [(ngModel)]="learnerId"><option [ngValue]="null" disabled>Choisir un apprenant</option>@for (u of candidates(); track u.id) { <option [ngValue]="u.id">{{ u.prenom }} {{ u.nom }}</option> }</select></label>
                <div><button class="btn" [disabled]="!learnerId">Inscrire</button></div>
              } @else {
                <p class="muted">Tous les apprenants connus sont déjà inscrits. Un apprenant apparaît ici après sa première connexion.</p>
              }
            </form>
            <form class="card stack" (ngSubmit)="assign()">
              <h2>Assigner un parcours</h2>
              <label class="field"><span>Certification</span><select name="cert" [(ngModel)]="certificationId">@for (c of certifications(); track c.id) { <option [ngValue]="c.id">{{ c.libelle }}</option> }</select></label>
              <fieldset><legend>Sujets</legend>
                @for (s of subjectsOf(certificationId); track s.id) { <label class="check small"><input type="checkbox" [checked]="picked.has(s.id)" (change)="toggle(s.id)" /> <span>{{ s.titre }}</span></label> }
                @empty { <p class="muted small">Aucun sujet publié.</p> }
              </fieldset>
              <label class="field"><span>Date limite</span><input type="date" name="limit" [(ngModel)]="deadline" [min]="today" /></label>
              <div><button class="btn" [disabled]="!certificationId">Assigner</button></div>
            </form>
            <form class="card stack" (ngSubmit)="comment()">
              <h2>Écrire un commentaire</h2>
              @if (d.apprenants.length) {
                <label class="field"><span>Pour</span><select name="target" [(ngModel)]="commentFor"><option [ngValue]="null" disabled>Choisir un apprenant</option>@for (u of d.apprenants; track u.id) { <option [ngValue]="u.id">{{ u.prenom }} {{ u.nom }}</option> }</select></label>
                <label class="field"><span>Message</span><textarea name="text" [(ngModel)]="commentText"></textarea></label>
                <div><button class="btn" [disabled]="!commentFor || !commentText.trim()">Envoyer</button></div>
              } @else {
                <p class="muted">Aucun apprenant dans cette classe : inscrivez-en un pour pouvoir lui écrire.</p>
              }
            </form>
          </div>
        }
      }
    </div>
  `,
  styles: `
    .flag { margin-left: 8px; }
    fieldset { border: 0; padding: 0; margin: 0; display: grid; gap: 6px; }
    legend { font-weight: 600; font-size: 0.92rem; padding: 0; margin-bottom: 6px; }
  `,
})
export class ClassComponent implements OnInit {
  readonly id = input.required({ transform: numberAttribute });
  private readonly api = inject(ApiService);
  readonly session = inject(SessionService);
  private readonly toast = inject(ToastService);

  readonly dashboard = signal<ClassDashboard | null>(null);
  readonly certifications = signal<Certification[]>([]);
  private readonly subjects = signal<Subject[]>([]);
  private readonly users = signal<User[]>([]);
  readonly error = signal('');
  readonly rows = computed(() => {
    const d = this.dashboard();
    return (d?.apprenants ?? []).map((user) => ({
      user,
      progress: d?.progressions.find((p) => p.userId === user.id),
      struggling: d?.apprenantsEnDifficulte.includes(user.id) ?? false,
    }));
  });
  readonly candidates = computed(() => {
    const enrolled = new Set(this.dashboard()?.apprenants.map((a) => a.id));
    return this.users().filter((u) => !enrolled.has(u.id) && u.roles.some((r) => r.code === 'APPRENANT'));
  });

  readonly today = new Date().toISOString().slice(0, 10);
  learnerId: number | null = null;
  certificationId: number | null = null;
  picked = new Set<number>();
  deadline = '';
  commentFor: number | null = null;
  commentText = '';

  async ngOnInit(): Promise<void> {
    await this.load();
    if (!this.session.isAdmin()) return;
    try {
      const [users, certifications, subjects] = await Promise.all([this.api.users(), this.api.certifications(), this.api.subjects()]);
      this.users.set(users);
      this.certifications.set(certifications);
      this.subjects.set(subjects);
      this.certificationId = certifications[0]?.id ?? null;
    } catch (e) {
      this.error.set(this.api.message(e));
    }
  }

  subjectsOf = (certificationId: number | null) => this.subjects().filter((s) => s.certification?.id === certificationId);

  toggle(id: number): void {
    if (!this.picked.delete(id)) this.picked.add(id);
  }

  enroll(): Promise<void> {
    const learner = this.learnerId;
    if (!learner) return Promise.resolve();
    return this.act(() => this.api.enroll(this.id(), learner), 'Apprenant inscrit.', () => (this.learnerId = null));
  }

  assign(): Promise<void> {
    const certificationId = this.certificationId;
    if (!certificationId) return Promise.resolve();
    const allowed = new Set(this.subjectsOf(certificationId).map((s) => s.id));
    const subjectIds = [...this.picked].filter((id) => allowed.has(id));
    return this.act(() => this.api.assignPath(this.id(), { certificationId, subjectIds, dateLimite: this.deadline || null }), 'Parcours assigné. Les apprenants sont prévenus.', () => this.picked.clear());
  }

  comment(): Promise<void> {
    const me = this.session.me();
    const apprenantId = this.commentFor;
    if (!me || !apprenantId) return Promise.resolve();
    return this.act(() => this.api.comment(this.id(), { formateurId: me.id, apprenantId, contenu: this.commentText.trim() }), "Commentaire envoyé. L'apprenant est prévenu.", () => (this.commentText = ''));
  }

  private async act(action: () => Promise<unknown>, done: string, reset: () => void): Promise<void> {
    try {
      await action();
      reset();
      this.toast.ok(done);
      await this.load();
    } catch (e) {
      this.toast.error(this.api.message(e));
    }
  }

  private async load(): Promise<void> {
    try {
      this.dashboard.set(await this.api.classDashboard(this.id()));
    } catch (e) {
      this.error.set(this.api.message(e));
    }
  }
}
