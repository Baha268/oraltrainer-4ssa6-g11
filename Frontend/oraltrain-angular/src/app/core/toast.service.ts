import { Injectable, signal } from '@angular/core';

export interface Toast { text: string; kind: 'ok' | 'error' }

@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly current = signal<Toast | null>(null);
  private timer?: ReturnType<typeof setTimeout>;

  ok(text: string): void {
    this.show({ text, kind: 'ok' });
  }
  error(text: string): void {
    this.show({ text, kind: 'error' });
  }

  private show(toast: Toast): void {
    clearTimeout(this.timer);
    this.current.set(toast);
    this.timer = setTimeout(() => this.current.set(null), toast.kind === 'error' ? 8000 : 4000);
  }
}
