import { Component, inject } from '@angular/core';
import { SessionService } from '../core/session.service';

@Component({
  selector: 'app-landing',
  standalone: true,
  template: `
    <main>
      <div class="brand"><img src="logo.svg" alt="" width="40" height="40" /> OralTrain</div>
      <h1>Parlez. <span class="whole">Écoutez-vous.</span> Progressez.</h1>
      <p>Enregistrez une réponse orale : OralTrain mesure votre fluidité et votre intonation, repère vos erreurs et situe votre niveau, de A1 à C2.</p>
      @if (session.keycloakDown()) {
        <div class="notice bad" role="alert">Le serveur de connexion (Keycloak) ne répond pas. Démarrez-le, puis rechargez la page.</div>
      } @else {
        <button type="button" class="btn primary" (click)="session.login()">Se connecter</button>
      }
    </main>
    <div class="wave" aria-hidden="true">
      @for (h of bars; track $index) {
        <span [style.height.%]="h"></span>
      }
    </div>
  `,
  styles: `
    :host { display: grid; min-height: 100vh; grid-template-rows: 1fr auto; background: var(--ink); color: #eaf3f0; overflow: hidden; }
    main { max-width: 700px; padding: clamp(48px, 12vh, 130px) clamp(20px, 7vw, 104px) 40px; display: grid; gap: 22px; justify-items: start; align-content: start; }
    .brand { display: flex; gap: 12px; align-items: center; font: 700 1.4rem var(--display); }
    .whole { white-space: nowrap; }
    h1 { font-size: clamp(2.3rem, 1.6rem + 3.4vw, 4rem); margin-top: 20px; }
    p { font-size: 1.15rem; color: #c3d6d2; max-width: 52ch; }
    .btn { background: var(--amber); border-color: var(--amber); color: #2c1b00; padding: 12px 28px; }
    .btn:hover { background: #ffc478; border-color: #ffc478; }
    .wave { height: 26vh; display: flex; align-items: end; gap: 6px; padding: 0 12px; }
    .wave span { flex: 1; background: #24525b; border-radius: 6px 6px 0 0; min-width: 4px; }
    .wave span:nth-child(9n + 4) { background: var(--amber); }
  `,
})
export class LandingComponent {
  readonly session = inject(SessionService);
  readonly bars = Array.from({ length: 56 }, (_, i) => Math.round(18 + 62 * Math.abs(Math.sin(i * 0.42) * Math.cos(i * 0.13 + 0.6))));
}
