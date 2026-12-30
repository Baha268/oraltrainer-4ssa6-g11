import { encodeWav, toWav } from './wav';

describe('wav', () => {
  it('écrit un en-tête WAV mono 16 bits correct', async () => {
    const view = new DataView(await encodeWav(new Float32Array([0, 1, -1, 2]), 16000).arrayBuffer());
    const text = (at: number) => String.fromCharCode(...[0, 1, 2, 3].map((i) => view.getUint8(at + i)));
    expect([text(0), text(8), text(36)]).toEqual(['RIFF', 'WAVE', 'data']);
    expect(view.getUint32(24, true)).toBe(16000);
    expect(view.getUint32(40, true)).toBe(8);
    expect([0, 1, 2, 3].map((i) => view.getInt16(44 + i * 2, true))).toEqual([0, 32767, -32768, 32767]);
  });

  it('convertit un audio 48 kHz en 16 kHz sans changer sa durée', async () => {
    const source = encodeWav(Float32Array.from({ length: 48000 }, (_, i) => Math.sin(i / 20) / 2), 48000);
    const { wav, durationSec } = await toWav(source);
    expect(durationSec).toBeCloseTo(1, 2);
    expect(wav.size).toBeCloseTo(44 + 32000, -2);
  });

  it('refuse un fichier qui n’est pas un audio', async () => {
    await expectAsync(toWav(new Blob(['pas un audio']))).toBeRejectedWithError(/pas lisible/);
  });
});
