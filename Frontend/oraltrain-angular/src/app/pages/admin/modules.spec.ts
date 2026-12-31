import { MODULES, REFS } from './modules';

describe('choix des formulaires', () => {
  const user = (...codes: string[]) => ({ roles: codes.map((code) => ({ code })) });
  const field = (module: string, name: string) => MODULES.find((m) => m.key === module)?.fields.find((f) => f.name === name);

  it("ne propose pas un élève comme formateur d'une classe", () => {
    expect(field('classes', 'formateurId')?.ref).toBe('trainers');
    expect(REFS.trainers.only?.(user('FORMATEUR', 'ADMIN'))).toBeTrue();
    expect(REFS.trainers.only?.(user('APPRENANT'))).toBeFalse();
  });
});
