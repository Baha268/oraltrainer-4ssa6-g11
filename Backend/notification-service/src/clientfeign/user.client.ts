import {
  Injectable,
  Logger,
  NotFoundException,
  ServiceUnavailableException,
} from '@nestjs/common';
import { UtilisateurDto } from '../dto/user.dto';

/**
 * Client HTTP synchrone (équivalent OpenFeign en NestJS) pour consulter user-service.
 */
@Injectable()
export class UserClient {
  private readonly logger = new Logger(UserClient.name);
  private readonly baseUrl =
    process.env.USER_SERVICE_URL ?? 'http://127.0.0.1:8091';

  async getUserById(userId: string): Promise<UtilisateurDto> {
    const url = `${this.baseUrl}/api/users/${encodeURIComponent(userId)}`;
    const start = Date.now();
    this.logger.log(`---> GET ${url}`);
    try {
      const response = await fetch(url, {
        method: 'GET',
        headers: { Accept: 'application/json' },
        signal: AbortSignal.timeout(5000),
      });
      this.logger.log(`<--- HTTP ${response.status} (${Date.now() - start}ms)`);
      if (response.status === 404) {
        throw new NotFoundException(
          `Utilisateur distant introuvable dans user-service : id=${userId}`,
        );
      }
      if (!response.ok) {
        throw new ServiceUnavailableException(
          `user-service indisponible (HTTP ${response.status})`,
        );
      }
      return (await response.json()) as UtilisateurDto;
    } catch (error) {
      if (
        error instanceof NotFoundException ||
        error instanceof ServiceUnavailableException
      ) {
        throw error;
      }
      this.logger.error(
        `<--- ERROR (${Date.now() - start}ms): ${error instanceof Error ? error.message : String(error)}`,
      );
      throw new ServiceUnavailableException(
        `Impossible de contacter user-service : ${error instanceof Error ? error.message : String(error)}`,
      );
    }
  }
}
