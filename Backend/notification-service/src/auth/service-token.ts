import { Injectable, ServiceUnavailableException } from '@nestjs/common';
import { keycloakUrl } from './jwt-auth.guard';

/** Jeton client_credentials utilisé quand aucun utilisateur n'est à l'origine de l'appel. */
@Injectable()
export class ServiceTokenProvider {
  private token = '';
  private expiresAt = 0;

  async getToken(): Promise<string> {
    if (Date.now() < this.expiresAt) {
      return this.token;
    }
    try {
      const response = await fetch(
        `${keycloakUrl()}/realms/OralTrainRealm/protocol/openid-connect/token`,
        {
          method: 'POST',
          body: new URLSearchParams({
            grant_type: 'client_credentials',
            client_id: 'gateway',
            client_secret: process.env.KEYCLOAK_CLIENT_SECRET ?? 'oraltrain-gateway-secret',
          }),
          signal: AbortSignal.timeout(5000),
        },
      );
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}`);
      }
      const body = (await response.json()) as { access_token: string; expires_in: number };
      this.token = body.access_token;
      this.expiresAt = Date.now() + (body.expires_in - 30) * 1000;
      return this.token;
    } catch (error) {
      throw new ServiceUnavailableException(`Keycloak n'a pas délivré de jeton de service (${String(error)})`);
    }
  }
}
