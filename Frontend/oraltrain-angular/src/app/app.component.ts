import { DatePipe } from '@angular/common';
import { Component, ElementRef, HostListener, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AppNotification } from './core/models';
import { SessionService } from './core/session.service';
import { ToastService } from './core/toast.service';
import { LandingComponent } from './pages/landing.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [DatePipe, LandingComponent, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css',
})
export class AppComponent {
  readonly session = inject(SessionService);
  readonly toast = inject(ToastService);
  private readonly router = inject(Router);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly panelOpen = signal(false);
  readonly links = computed(() =>
    this.session.isAdmin()
      ? [
          { path: '/', text: 'Accueil' },
          { path: '/feedbacks', text: 'Feedbacks à valider' },
          { path: '/classes', text: 'Classes' },
          { path: '/exercices', text: 'Exercices' },
          { path: '/examens', text: 'Examens blancs' },
          { path: '/administration', text: 'Administration' },
        ]
      : [
          { path: '/', text: 'Accueil' },
          { path: '/exercices', text: 'Exercices' },
          { path: '/examens', text: 'Examens blancs' },
          { path: '/feedbacks', text: 'Mes feedbacks' },
          { path: '/progression', text: 'Ma progression' },
          { path: '/classes', text: 'Ma classe' },
        ],
  );

  @HostListener('document:click', ['$event'])
  closeOutside(event: MouseEvent): void {
    if (!(event.target as HTMLElement).closest?.('.bell')) this.panelOpen.set(false);
  }

  @HostListener('document:keydown.escape')
  closeWithKeyboard(): void {
    if (!this.panelOpen()) return;
    this.panelOpen.set(false);
    this.host.nativeElement.querySelector<HTMLElement>('.bell > button')?.focus();
  }

  async open(notification: AppNotification): Promise<void> {
    this.panelOpen.set(false);
    try {
      if (!notification.lue) await this.session.markRead(notification);
    } finally {
      await this.router.navigateByUrl(this.target(notification.eventType));
    }
  }

  private target(eventType: string | null): string {
    const admin = this.session.isAdmin();
    switch (eventType) {
      case 'feedback.generated':
      case 'feedback.validated':
      case 'recording.analysed':
      case 'recording.failed':
        return '/feedbacks';
      case 'simulation.completed':
        return '/examens';
      case 'attestation.issued':
        return '/progression';
      case 'progress.alert.raised':
        return admin ? '/' : '/progression';
      case 'class.path.assigned':
      case 'trainer.comment.added':
        return '/classes';
      default:
        return '/';
    }
  }
}
