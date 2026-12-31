import { Recording } from './models';

/**
 * Dernière réponse de chaque exercice, quand elle n'a pas pu être analysée.
 * Une nouvelle réponse réussie fait donc disparaître l'échec. Pendant un examen, l'échec s'affiche sur l'étape en cours.
 */
export function failedAttempts(recordings: Recording[]): Recording[] {
  const last = new Map<number, Recording>();
  for (const recording of recordings) {
    const { exerciseId, id } = recording;
    if (exerciseId !== null && id > (last.get(exerciseId)?.id ?? 0)) last.set(exerciseId, recording);
  }
  return [...last.values()].filter((recording) => recording.statut === 'ECHEC');
}
