import 'reflect-metadata';
import { ExecutionContext } from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { exportJWK, generateKeyPair, SignJWT } from 'jose';
import * as assert from 'node:assert/strict';
import { createServer, Server } from 'node:http';
import { AddressInfo } from 'node:net';
import { after, before, test } from 'node:test';
import { Public, Roles } from './auth.decorators';
import { JwtAuthGuard } from './jwt-auth.guard';

const ISSUER = 'http://localhost:8099/realms/OralTrainRealm';

class Controller {
  read() {}

  @Roles('admin')
  remove() {}

  @Public()
  health() {}
}

let keycloak: Server;
let guard: JwtAuthGuard;
let sign: (roles: string[], options?: { issuer?: string; expires?: string }) => Promise<string>;

before(async () => {
  const { publicKey, privateKey } = await generateKeyPair('RS256');
  const jwk = { ...(await exportJWK(publicKey)), kid: 'k1', alg: 'RS256', use: 'sig' };
  keycloak = createServer((_, res) => res.setHeader('Content-Type', 'application/json').end(JSON.stringify({ keys: [jwk] })));
  await new Promise<void>((ready) => keycloak.listen(0, '127.0.0.1', ready));
  process.env.KEYCLOAK_URL = `http://127.0.0.1:${(keycloak.address() as AddressInfo).port}`;
  delete process.env.KEYCLOAK_ISSUER;
  guard = new JwtAuthGuard(new Reflector());
  sign = (roles, options = {}) =>
    new SignJWT({ realm_access: { roles } })
      .setProtectedHeader({ alg: 'RS256', kid: 'k1' })
      .setIssuer(options.issuer ?? ISSUER)
      .setExpirationTime(options.expires ?? '5m')
      .sign(privateKey);
});

after(() => keycloak.close());

function call(method: keyof Controller, token?: string): Promise<boolean> {
  const context = {
    getHandler: () => Controller.prototype[method],
    getClass: () => Controller,
    switchToHttp: () => ({ getRequest: () => ({ headers: { authorization: token && `Bearer ${token}` } }) }),
  };
  return guard.canActivate(context as unknown as ExecutionContext);
}

test('401 sans jeton, avec un jeton faux, expiré ou d’un autre émetteur', async () => {
  await assert.rejects(call('read'), { status: 401 });
  await assert.rejects(call('read', 'abc'), { status: 401 });
  await assert.rejects(call('read', await sign(['admin'], { expires: '-1m' })), { status: 401 });
  await assert.rejects(call('read', await sign(['admin'], { issuer: 'http://autre' })), { status: 401 });
});

test('403 si le rôle est insuffisant, accès sinon', async () => {
  assert.equal(await call('read', await sign(['user'])), true);
  await assert.rejects(call('remove', await sign(['user'])), { status: 403 });
  assert.equal(await call('remove', await sign(['admin'])), true);
});

test('une route publique ne demande pas de jeton', async () => {
  assert.equal(await call('health'), true);
});
