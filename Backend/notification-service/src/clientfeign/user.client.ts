import {
  ForbiddenException,
  HttpException,
  Injectable,
  Logger,
  NotFoundException,
  ServiceUnavailableException,
} from '@nestjs/common';
import { ServiceTokenProvider } from '../auth/service-token';
import { UtilisateurDto } from '../dto/user.dto';
import { EurekaService } from '../eureka/eureka.service';

export function activeLearnerIds(users: UtilisateurDto[]): string[] {
  return users
    .filter((user) => user.statut === 'ACTIF' && user.roles.some((role) => role.code === 'APPRENANT'))
    .map((user) => String(user.id));
}

/**
 * Client HTTP synchrone (équivalent OpenFeign en NestJS) : user-service est trouvé par son nom
 * dans Eureka et le jeton de l'utilisateur est transmis.
 */
@Injectable()
export class UserClient {
  private readonly logger = new Logger(UserClient.name);

  constructor(
    private readonly eureka: EurekaService,
    private readonly serviceToken: ServiceTokenProvider,
  ) {}

  getUserById(userId: string, authorization?: string): Promise<UtilisateurDto> {
    return this.get<UtilisateurDto>(`/api/users/${encodeURIComponent(userId)}`, authorization);
  }

  /** Apprenants dont le compte est actif, pour une annonce à tous. */
  async getActiveLearnerIds(): Promise<string[]> {
    return activeLearnerIds(await this.get<UtilisateurDto[]>('/api/users'));
  }

  private async get<T>(path: string, authorization?: string): Promise<T> {
    const url = `${this.eureka.resolve('user-service')}${path}`;
    const start = Date.now();
    this.logger.log(`---> GET ${url}`);
    try {
      const response = await fetch(url, {
        headers: {
          Accept: 'application/json',
          Authorization: authorization ?? `Bearer ${await this.serviceToken.getToken()}`,
        },
        signal: AbortSignal.timeout(5000),
      });
      this.logger.log(`<--- HTTP ${response.status} (${Date.now() - start}ms)`);
      if (response.status === 404) {
        throw new NotFoundException(`Utilisateur introuvable dans user-service : ${path}`);
      }
      if (response.status === 401 || response.status === 403) {
        throw new ForbiddenException('Accès refusé par user-service');
      }
      if (!response.ok) {
        throw new ServiceUnavailableException(`user-service a répondu ${response.status}`);
      }
      return (await response.json()) as T;
    } catch (error) {
      if (error instanceof HttpException) {
        throw error;
      }
      this.logger.error(`<--- ERROR (${Date.now() - start}ms): ${String(error)}`);
      throw new ServiceUnavailableException('user-service ne répond pas, réessayez dans quelques instants.');
    }
  }
}
