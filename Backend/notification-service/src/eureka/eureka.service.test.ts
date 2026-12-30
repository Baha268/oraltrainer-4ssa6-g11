import * as assert from 'node:assert/strict';
import { networkInterfaces } from 'node:os';
import { test } from 'node:test';
import { instanceAddress } from './eureka.service';

const interfaces = {
  lo: [{ address: '127.0.0.1', family: 'IPv4', internal: true }],
  eth0: [
    { address: 'fe80::1', family: 'IPv6', internal: false },
    { address: '172.21.0.9', family: 'IPv4', internal: false },
  ],
} as unknown as ReturnType<typeof networkInterfaces>;

test('dans Docker, Eureka reçoit l’IP du conteneur et non son nom', () => {
  assert.equal(instanceAddress(true, interfaces), '172.21.0.9');
});

test('en local, ou sans réseau, l’adresse reste 127.0.0.1', () => {
  assert.equal(instanceAddress(false, interfaces), '127.0.0.1');
  assert.equal(instanceAddress(true, { lo: interfaces.lo }), '127.0.0.1');
});
