import * as assert from 'node:assert/strict';
import { test } from 'node:test';
import { parseEvent, recipientsOf, render } from './event-routing';

const event = (eventType: string, userId: number, payload: Record<string, unknown>) => ({ eventId: 'e1', eventType, userId, payload });

test("une alerte de progression prévient le formateur, pas l'apprenant", () => {
  assert.deepEqual(recipientsOf(event('progress.alert.raised', 1, { formateurId: 2 })), ['2']);
  assert.deepEqual(recipientsOf(event('progress.alert.raised', 1, {})), ['1']);
});

test('un parcours assigné prévient chaque apprenant une seule fois', () => {
  assert.deepEqual(recipientsOf(event('class.path.assigned', 2, { apprenantIds: [1, 4, 4] })), ['1', '4']);
  assert.deepEqual(recipientsOf(event('class.path.assigned', 2, {})), []);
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
