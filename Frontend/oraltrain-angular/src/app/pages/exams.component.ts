import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Certification, Exam, Subject } from '../core/models';
import { SessionService } from '../core/session.service';
import { StatusComponent } from '../shared/ui';

@Component({
  selector: 'app-exams',
  standalone: true,
  imports: [DatePipe, FormsModule, RouterLink, StatusComponent],
  template: `
    <div class="page">
      <div class="page-head"><div><h1>Examens blancs</h1><p>Trois étapes, comme le jour de l'épreuve : préparation, monologue, puis échange avec le jury.</p></div></div>
      @if (error()) { <p class="notice bad" role="alert">{{ error() }}</p> }
      <section class="card">
        <form class="form" (ngSubmit)="create()">
          <label class="field"><span>Certification</span>
            <select name="certification" [ngModel]="certificationId()" (ngModelChange)="choose($event)">
              @for (c of certifications(); track c.id) { <option [ngValue]="c.id">{{ c.libelle }} ({{ c.niveauCible }})</option> }
            </select>
          </label>
          <label class="field"><span>Sujet</span>
            <select name="subject" [ngModel]="subjectId()" (ngModelChange)="subjectId.set($event)">
              @for (s of available(); track s.id) { <option [ngValue]="s.id">{{ s.titre }}</option> }
            </select>
          </label>
          <button class="btn primary" [disabled]="creating() || !subjectId()">{{ creating() ? 'Création…' : "Préparer l'examen" }}</button>
        </form>
        @if (certificationId() && !available().length) { <p class="muted small gap">Aucun sujet publié pour cette certification.</p> }
      </section>
      <section class="stack">
        <h2>{{ session.isAdmin() ? 'Tous les examens' : 'Vos examens' }}</h2>
        <div class="card table-wrap">
          <table>
            <thead><tr><th>Sujet</th><th>Certification</th><th>Date</th><th>État</th><th>Note</th><th></th></tr></thead>
            <tbody>
              @for (e of exams(); track e.id) {
                <tr>
                  <td>{{ subjectName(e.subjectId) }}</td><td>{{ certificationName(e.certificationId) }}</td>
                  <td class="num">{{ e.dateDebut ? (e.dateDebut | date: 'd MMM y') : '–' }}</td>
                  <td><app-status [code]="e.statut" /></td>
                  <td class="num">{{ e.noteEstimee ? e.noteEstimee.scoreGlobal + '/20 (' + e.noteEstimee.niveauEstime + ')' : '–' }}</td>
                  <td><a [routerLink]="['/examens', e.id]">{{ e.statut === 'TERMINEE' ? 'Revoir' : 'Ouvrir' }}</a></td>
                </tr>
              } @empty { <tr><td colspan="6" class="muted">{{ error() ? 'Liste indisponible.' : loaded() ? 'Aucun examen pour le moment.' : 'Chargement…' }}</td></tr> }
            </tbody>
          </table>
        </div>
      </section>
    </div>
  `,
  styles: `
    .form { display: grid; grid-template-columns: 1fr 1fr auto; gap: 16px; align-items: end; }
    .gap { margin-top: 12px; }
    @media (max-width: 760px) { .form { grid-template-columns: minmax(0, 1fr); } }
  `,
})
export class ExamsComponent implements OnInit {
  private readonly api = inject(ApiService);
  readonly session = inject(SessionService);
  private readonly router = inject(Router);

  readonly certifications = signal<Certification[]>([]);
  readonly subjects = signal<Subject[]>([]);
  readonly exams = signal<Exam[]>([]);
  readonly certificationId = signal<number | null>(null);
  readonly subjectId = signal<number | null>(null);
  readonly creating = signal(false);
  readonly loaded = signal(false);
  readonly error = signal('');
  readonly available = computed(() => this.subjects().filter((s) => s.certification?.id === this.certificationId()));

  async ngOnInit(): Promise<void> {
    const me = this.session.me();
    if (!me) return;
    const results = await Promise.allSettled([
      this.api.certifications(), this.api.subjects(), this.api.exams(this.session.isAdmin() ? undefined : me.id),
    ]);
    const [certifications, subjects, exams] = results;
    if (exams.status === 'fulfilled') this.exams.set(exams.value.sort((a, b) => b.id - a.id));
    if (subjects.status === 'fulfilled') this.subjects.set(subjects.value);
    if (certifications.status === 'fulfilled') {
      this.certifications.set(certifications.value);
      const first = certifications.value.find((c) => this.subjects().some((s) => s.certification?.id === c.id)) ?? certifications.value[0];
      if (first) this.choose(first.id);
    }
    const failed = results.find((r) => r.status === 'rejected');
    if (failed) this.error.set(this.api.message((failed as PromiseRejectedResult).reason));
    this.loaded.set(true);
  }

  choose(id: number): void {
    this.certificationId.set(id);
    this.subjectId.set(this.available()[0]?.id ?? null);
  }

  async create(): Promise<void> {
    const me = this.session.me();
    const certificationId = this.certificationId();
    const subjectId = this.subjectId();
    if (!me || !certificationId || !subjectId) return;
    this.creating.set(true);
    try {
      const exam = await this.api.createExam(me.id, certificationId, subjectId);
      await this.router.navigate(['/examens', exam.id]);
    } catch (e) {
      this.error.set(this.api.message(e));
    } finally {
      this.creating.set(false);
    }
  }

  subjectName = (id: number) => this.subjects().find((s) => s.id === id)?.titre ?? `Sujet n° ${id}`;
  certificationName = (id: number) => this.certifications().find((c) => c.id === id)?.code ?? `n° ${id}`;
}
