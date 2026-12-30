import { SetMetadata } from '@nestjs/common';

export const PUBLIC_KEY = 'oraltrain:public';
export const ROLES_KEY = 'oraltrain:roles';

/** Route accessible sans jeton (santé, infos, métriques). */
export const Public = () => SetMetadata(PUBLIC_KEY, true);

/** Équivalent de @PreAuthorize("hasRole('...')") dans les services Spring. */
export const Roles = (...roles: string[]) => SetMetadata(ROLES_KEY, roles);
