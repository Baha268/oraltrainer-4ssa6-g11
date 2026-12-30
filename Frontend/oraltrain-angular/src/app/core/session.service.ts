import { Injectable, computed, inject, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';
import { ApiService } from './api.service';
import { AppNotification, User } from './models';

const POLL_MS = 15_000;

/** Connexion Keycloak (OpenID Connect, PKCE), profil de l'utilisateur et notifications. */
@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly api = inject(ApiService);
  private readonly keycloak = new Keycloak(environment.keycloak);

  readonly authenticated = signal(false);
  readonly keycloakDown = signal(false);
  readonly me = signal<User | null>(null);
  readonly profileError = signal<string | null>(null);
  readonly isAdmin = signal(false);
  readonly notifications = signal<AppNotification[]>([]);
  readonly unread = computed(() => this.notifications().filter((n) => !n.lue).length);

  async start(): Promise<void> {
    try {
      const ok = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html`,
      });
      this.authenticated.set(ok);
      this.isAdmin.set(ok && this.hasRole('admin'));
    } catch {
      this.keycloakDown.set(true);
      return;
    }
    if (this.authenticated()) {
      void this.loadProfile();
      setInterval(() => void this.refreshNotifications(), POLL_MS);
    }
  }

  async loadProfile(): Promise<void> {
    try {
      this.me.set(await this.api.me());
      this.profileError.set(null);
      await this.refreshNotifications();
    } catch (error) {
      this.profileError.set(this.api.message(error));
    }
  }

  login(): void {
    void this.keycloak.login({ redirectUri: location.href });
  }

  logout(): void {
    void this.keycloak.logout({ redirectUri: `${location.origin}/` });
  }

  /** Jeton valable au moins 30 secondes, renouvelé si nécessaire. */
  async token(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) {
      return undefined;
    }
    try {
      await this.keycloak.updateToken(30);
    } catch {
      // Session expirée : keycloak-js a effacé le jeton. Simple coupure réseau : on garde la page ouverte.
      if (!this.keycloak.authenticated) {
        this.login();
      }
    }
    return this.keycloak.token;
  }

  async refreshNotifications(): Promise<void> {
    const user = this.me();
    if (!user || document.hidden) {
      return;
    }
    try {
      this.notifications.set(await this.api.notifications(user.id));
    } catch {
      // notification-service arrêté : le reste de l'application continue
    }
  }

  async markRead(notification: AppNotification): Promise<void> {
    await this.api.markNotificationRead(notification.id);
    this.notifications.update((all) => all.map((n) => (n.id === notification.id ? { ...n, lue: true } : n)));
  }

  private hasRole(role: string): boolean {
    return this.keycloak.hasRealmRole(role) || this.keycloak.hasResourceRole(role, 'gateway');
  }
}
