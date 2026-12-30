import {
  CanActivate,
  ExecutionContext,
  ForbiddenException,
  Injectable,
  Logger,
  ServiceUnavailableException,
  UnauthorizedException,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import type { Request } from 'express';
import { createRemoteJWKSet, errors, JWTPayload, jwtVerify } from 'jose';
import { PUBLIC_KEY, ROLES_KEY } from './auth.decorators';

export function keycloakUrl(): string {
  return process.env.KEYCLOAK_URL ?? 'http://localhost:8099';
}

/** Rôles du realm et du client « gateway », comme dans SecurityConfig côté Spring. */
export function extractRoles(claims: JWTPayload): string[] {
  const realm = (claims.realm_access as { roles?: string[] })?.roles ?? [];
  const client =
    (claims.resource_access as Record<string, { roles?: string[] }>)?.gateway?.roles ?? [];
  return [...new Set([...realm, ...client])];
}

/**
 * Chaque microservice valide lui-même le JWT Keycloak (signature, émetteur, expiration) :
 * un appel direct sans passer par la Gateway est donc refusé aussi.
 */
@Injectable()
export class JwtAuthGuard implements CanActivate {
  private readonly logger = new Logger(JwtAuthGuard.name);
  private readonly issuer =
    process.env.KEYCLOAK_ISSUER ?? 'http://localhost:8099/realms/OralTrainRealm';
  private readonly keys = createRemoteJWKSet(
    new URL(`${keycloakUrl()}/realms/OralTrainRealm/protocol/openid-connect/certs`),
  );

  constructor(private readonly reflector: Reflector) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const targets = [context.getHandler(), context.getClass()];
    if (this.reflector.getAllAndOverride<boolean>(PUBLIC_KEY, targets)) {
      return true;
    }
    const request = context.switchToHttp().getRequest<Request>();
    const roles = extractRoles(await this.verify(request.headers.authorization));

    const required = this.reflector.getAllAndOverride<string[]>(ROLES_KEY, targets) ?? [];
    if (required.length > 0 && !required.some((role) => roles.includes(role))) {
      throw new ForbiddenException('Votre rôle ne permet pas cette action.');
    }
    return true;
  }

  private async verify(authorization?: string): Promise<JWTPayload> {
    const token = authorization?.match(/^Bearer (.+)$/i)?.[1];
    if (!token) {
      throw new UnauthorizedException(
        'Un jeton Keycloak valide est nécessaire (en-tête Authorization: Bearer).',
      );
    }
    try {
      return (await jwtVerify(token, this.keys, { issuer: this.issuer })).payload;
    } catch (error) {
      const invalid =
        error instanceof errors.JWTInvalid ||
        error instanceof errors.JWSInvalid ||
        error instanceof errors.JWTExpired ||
        error instanceof errors.JWTClaimValidationFailed ||
        error instanceof errors.JWSSignatureVerificationFailed ||
        error instanceof errors.JOSEAlgNotAllowed ||
        error instanceof errors.JWKSNoMatchingKey ||
        error instanceof errors.JOSENotSupported;
      if (invalid) {
        throw new UnauthorizedException('Jeton invalide ou expiré.');
      }
      this.logger.error(`Clés publiques Keycloak illisibles : ${String(error)}`);
      throw new ServiceUnavailableException('Keycloak ne répond pas, réessayez dans quelques instants.');
    }
  }
}
