import { Recording } from './models';
import { failedAttempts } from './recordings';

describe('failedAttempts', () => {
  const recording = (id: number, exerciseId: number | null, statut: string) => ({ id, exerciseId, statut }) as Recording;
  const ids = (...recordings: Recording[]) => failedAttempts(recordings).map((r) => r.id);

  it("signale un échec tant que l'exercice n'est pas refait", () => {
    expect(ids(recording(1, 7, 'ANALYSE'), recording(2, 7, 'ECHEC'))).toEqual([2]);
    expect(ids(recording(2, 7, 'ECHEC'), recording(3, 7, 'ANALYSE'))).toEqual([]);
  });

  it("n'affiche qu'un échec par exercice, et aucun pour un examen", () => {
    expect(ids(recording(4, 7, 'ECHEC'), recording(5, 7, 'ECHEC'), recording(6, 8, 'ECHEC'))).toEqual([5, 6]);
    expect(ids(recording(9, null, 'ECHEC'))).toEqual([]);
  });
});
