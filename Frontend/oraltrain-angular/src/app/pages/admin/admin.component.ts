import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { label } from '../../core/models';
import { ToastService } from '../../core/toast.service';
import { StatusComponent } from '../../shared/ui';
import { Action, AdminModule, Field, MODULES, REFS, RefKey } from './modules';

type Row = Record<string, unknown> & { id: string | number };
type Value = string | number | boolean | null;

/** Gestion CRUD de toutes les ressources, à partir de la description de chaque module (modules.ts). */
@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [FormsModule, RouterLink, StatusComponent],
  templateUrl: './admin.component.html',
  styleUrl: './admin.component.css',
})
export class AdminComponent {
  readonly module = input<string>();
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);

  readonly label = label;
  readonly modules = MODULES;
  readonly current = computed<AdminModule>(() => MODULES.find((m) => m.key === this.module()) ?? MODULES[0]);
  readonly rows = signal<Row[]>([]);
  readonly loading = signal(false);
  readonly error = signal('');
  readonly search = signal('');
  readonly refs = signal<Partial<Record<RefKey, { id: number; text: string }[]>>>({});
  readonly shown = computed(() => {
    const query = this.search().trim().toLowerCase();
    return this.rows().filter((row) => !query || this.current().columns.some((c) => this.cell(row, c.key).toLowerCase().includes(query)));
  });

  readonly editing = signal<Row | 'new' | null>(null);
  readonly deleting = signal<Row | null>(null);
  readonly saving = signal(false);
  readonly errors = signal<Record<string, string>>({});
  form: Record<string, Value> = {};

  constructor() {
    effect(() => {
      const module = this.current();
      untracked(() => {
        this.editing.set(null);
        this.deleting.set(null);
        this.search.set('');
        this.rows.set([]);
        void this.load(module);
        void this.loadRefs(module);
      });
    }, { allowSignalWrites: true });
  }

  cell(row: Row, key: string): string {
    const value = row[key];
    if (value === null || value === undefined) return '–';
    if (typeof value === 'boolean') return value ? 'Oui' : 'Non';
    if (Array.isArray(value)) return value.join(', ');
    if (key === 'userId') return this.refs().users?.find((u) => u.id === Number(value))?.text ?? `n° ${value}`;
    if (/^date/.test(key)) return new Date(String(value)).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
    return key === 'type' ? label(String(value)) : String(value);
  }

  /** « done » est comparé au statut de la ligne, ou à « traitee » pour les alertes. */
  actions = (row: Row) => (this.current().actions ?? []).filter((a) => a.done !== (row['statut'] ?? row['traitee']));

  open(row: Row | 'new'): void {
    this.errors.set({});
    this.form = {};
    for (const field of this.current().fields) {
      const value = row === 'new' ? field.initial : row[field.name];
      if (field.nested) this.form[field.name] = (value as { id: number } | null | undefined)?.id ?? null;
      else if (field.type === 'tags') this.form[field.name] = Array.isArray(value) ? value.join(', ') : '';
      else if (field.ref) this.form[field.name] = value === undefined || value === null ? null : Number(value);
      else this.form[field.name] = (value as Value | undefined) ?? '';
    }
    this.editing.set(row);
  }

  async save(): Promise<void> {
    const target = this.editing();
    if (!target) return;
    const errors = this.validate();
    this.errors.set(errors);
    if (Object.keys(errors).length) return;

    const module = this.current();
    const body = Object.fromEntries(module.fields.map((f) => [f.name, this.toJson(f)]).filter(([, v]) => v !== null));
    this.saving.set(true);
    try {
      if (target === 'new') {
        const query = module.userIdInQuery ? `?userId=${this.form['userId']}` : '';
        await this.api.post(module.endpoint + query, body);
        this.toast.ok('Élément créé.');
      } else {
        await this.api.put(this.path(module, target), body);
        this.toast.ok('Modifications enregistrées.');
      }
      this.editing.set(null);
      await this.load(module);
    } catch (e) {
      this.toast.error(this.api.message(e));
    } finally {
      this.saving.set(false);
    }
  }

  async run(row: Row, action: Action): Promise<void> {
    await this.change(() => this.api.put(`${this.path(this.current(), row)}/${action.path}`), 'Statut mis à jour.');
  }

  async remove(row: Row): Promise<void> {
    await this.change(() => this.api.delete(this.path(this.current(), row)), 'Élément supprimé.');
    this.deleting.set(null);
  }

  private async change(action: () => Promise<unknown>, done: string): Promise<void> {
    try {
      await action();
      this.toast.ok(done);
      await this.load(this.current());
    } catch (e) {
      this.toast.error(this.api.message(e));
    }
  }

  private path = (module: AdminModule, row: Row) => `${module.endpoint}/${encodeURIComponent(row.id)}`;

  private toJson(field: Field): unknown {
    const value = this.form[field.name];
    if (value === null || value === '') return field.type === 'tags' ? [] : null;
    if (field.nested) return { id: value };
    if (field.type === 'tags') return String(value).split(',').map((t) => t.trim().toLowerCase()).filter(Boolean);
    return typeof value === 'string' ? value.trim() : value;
  }

  private validate(): Record<string, string> {
    const errors: Record<string, string> = {};
    for (const f of this.current().fields) {
      const value = this.form[f.name];
      const text = String(value ?? '').trim();
      if (!text) {
        if (!f.optional) errors[f.name] = 'Ce champ est obligatoire.';
      } else if (f.type === 'email' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(text)) {
        errors[f.name] = 'Adresse invalide, par exemple nom@domaine.tn.';
      } else if (f.type === 'number' && ((f.min !== undefined && Number(value) < f.min) || (f.max !== undefined && Number(value) > f.max))) {
        errors[f.name] = `Entre ${f.min} et ${f.max}.`;
      }
    }
    return errors;
  }

  private async load(module: AdminModule): Promise<void> {
    this.loading.set(true);
    this.error.set('');
    try {
      const rows = await this.api.get<Row[]>(module.endpoint);
      if (module === this.current()) this.rows.set(rows);
    } catch (e) {
      if (module === this.current()) this.error.set(this.api.message(e));
    } finally {
      this.loading.set(false);
    }
  }

  private async loadRefs(module: AdminModule): Promise<void> {
    const needed = new Set(module.fields.flatMap((f) => (f.ref ? [f.ref] : [])));
    if (module.columns.some((c) => c.key === 'userId')) needed.add('users');
    for (const key of needed) {
      try {
        const rows = await this.api.get<Row[]>(REFS[key].endpoint);
        const { text, only } = REFS[key];
        const choices = rows.filter((r) => !only || only(r)).map((r) => ({ id: Number(r.id), text: text(r) }));
        this.refs.update((all) => ({ ...all, [key]: choices }));
      } catch (e) {
        this.toast.error(this.api.message(e));
      }
    }
  }
}
