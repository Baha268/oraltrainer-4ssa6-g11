import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Certification, SchoolClass, Subject } from '../core/models';
import { SessionService } from '../core/session.service';
import { StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-classes',
  standalone: true,
  imports: [DatePipe, RouterLink, StatusComponent],
  template: `
    <div class="page">
      <div class="page-head">
        <h1>{{ admin ? 'Classes' : 'Ma classe' }}</h1>
        @if (admin) { <a class="btn sm" routerLink="/administration/classes">Créer une classe</a> }
      </div>
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
      @for (c of classes(); track c.id) {
        <section class="card stack">
          <div class="row between">
            <div class="row"><h2>{{ c.nom }}</h2><span class="pill ok">{{ c.niveau }}</span><app-status [code]="c.statut" /></div>
            @if (admin) { <a class="btn sm" [routerLink]="['/classes', c.id]">Ouvrir le tableau de bord</a> }
          </div>
          @if (admin) {
            <p class="muted">{{ c.inscriptions.length }} inscrit{{ c.inscriptions.length > 1 ? 's' : '' }}, {{ c.parcours.length }} parcours assigné{{ c.parcours.length > 1 ? 's' : '' }}, {{ c.anneeScolaire }}</p>
          } @else {
            <div class="cols">
              <div class="stack">
                <h3>Parcours à préparer</h3>
                @for (p of c.parcours; track p.id) {
                  <div><strong>{{ certificationName(p.certificationId) }}</strong>
                    <p class="muted small">{{ subjectNames(p.subjectIds) }}</p>
                    @if (p.dateLimite) { <p class="small">À terminer avant le {{ p.dateLimite | date: 'd MMMM y' }}</p> }
                  </div>
                } @empty { <p class="muted">Aucun parcours assigné.</p> }
                <div><a class="btn sm" routerLink="/examens">Passer un examen blanc</a></div>
              </div>
              <div class="stack">
                <h3>Commentaires de votre formateur</h3>
                @for (k of mine(c); track k.id) { <blockquote>{{ k.contenu }}<small class="muted">{{ k.dateCreation | date: 'd MMM y' }}</small></blockquote> }
                @empty { <p class="muted">Aucun commentaire pour le moment.</p> }
              </div>
            </div>
          }
        </section>
      } @empty {
        @if (loaded() && !error()) { <p class="empty">{{ admin ? 'Aucune classe. Créez-en une pour inscrire des apprenants.' : "Vous n'êtes inscrit dans aucune classe. Votre formateur peut vous ajouter." }}</p> }
      }
    </div>
  `,
  styles: `blockquote { margin: 0; padding: 12px 16px; background: var(--paper); border-radius: 12px; display: grid; gap: 4px; }`,
})
export class ClassesComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly session = inject(SessionService);
  readonly admin = this.session.isAdmin();
  readonly classes = signal<SchoolClass[]>([]);
  private readonly certifications = signal<Certification[]>([]);
  private readonly subjects = signal<Subject[]>([]);
  readonly loaded = signal(false);
  readonly error = signal('');

  async ngOnInit(): Promise<void> {
    const me = this.session.me();
    if (!me) return;
    try {
      this.classes.set(await (this.admin ? this.api.classes() : this.api.classesOfLearner(me.id)));
      if (!this.admin) {
        const [certifications, subjects] = await Promise.all([this.api.certifications(), this.api.subjects()]);
        this.certifications.set(certifications);
        this.subjects.set(subjects);
      }
    } catch (e) {
      this.error.set(this.api.message(e));
    } finally {
      this.loaded.set(true);
    }
  }

  mine = (c: SchoolClass) => c.commentaires.filter((k) => k.apprenantId === this.session.me()?.id);
  certificationName = (id: number) => this.certifications().find((c) => c.id === id)?.libelle ?? `Certification n° ${id}`;
  subjectNames = (ids: number[]) => ids.map((id) => this.subjects().find((s) => s.id === id)?.titre ?? `Sujet n° ${id}`).join(', ');
}
