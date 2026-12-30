import * as assert from 'node:assert/strict';
import { test } from 'node:test';
import { activeLearnerIds } from '../clientfeign/user.client';
import { UtilisateurDto } from '../dto/user.dto';
import { concernsAllLearners, parseEvent, recipientsOf, render } from './event-routing';

const event = (eventType: string, userId: number, payload: Record<string, unknown>) => ({ eventId: 'e1', eventType, userId, payload });

test("une alerte de progression prévient le formateur, pas l'apprenant", () => {
  assert.deepEqual(recipientsOf(event('progress.alert.raised', 1, { formateurId: 2 })), ['2']);
  assert.deepEqual(recipientsOf(event('progress.alert.raised', 1, {})), ['1']);
});

test('un parcours assigné prévient chaque apprenant une seule fois', () => {
  assert.deepEqual(recipientsOf(event('class.path.assigned', 2, { apprenantIds: [1, 4, 4] })), ['1', '4']);
  assert.deepEqual(recipientsOf(event('class.path.assigned', 2, {})), []);
});

test('une publication du catalogue concerne tous les apprenants actifs', () => {
  assert.equal(concernsAllLearners(event('exercise.published', 0, {})), true);
  assert.equal(concernsAllLearners(event('feedback.generated', 1, {})), false);
  const user = (id: number, statut: string, code: string) => ({ id, statut, roles: [{ code }] }) as unknown as UtilisateurDto;
  assert.deepEqual(activeLearnerIds([user(1, 'ACTIF', 'APPRENANT'), user(2, 'ACTIF', 'FORMATEUR'), user(3, 'INACTIF', 'APPRENANT')]), ['1']);
});

test('les autres événements préviennent userId', () => {
  assert.deepEqual(recipientsOf(event('feedback.generated', 7, { formateurId: 2 })), ['7']);
});

test('le modèle est rempli avec le payload', () => {
  const message = render({ sujet: 'Note', corps: '{{scoreGlobal}}/20 ({{niveauEstime}}) {{absent}}' }, event('x', 1, { scoreGlobal: 12.8, niveauEstime: 'B1' }));
  assert.deepEqual(message, { titre: 'Note', contenu: '12.8/20 (B1) -' });
});

test('un message illisible ou sans eventId est refusé', () => {
  assert.equal(parseEvent('pas du json', 'x'), null);
  assert.equal(parseEvent('{"eventType":"x"}', 'x'), null);
  assert.equal(parseEvent('{"eventId":"1"}', 'user.registered')?.eventType, 'user.registered');
});
