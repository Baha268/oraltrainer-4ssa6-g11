const SAMPLE_RATE = 16_000;

/**
 * Convertit l'enregistrement du navigateur (webm, mp4...) ou un fichier audio en WAV mono 16 kHz,
 * le format que recording-service sait analyser.
 */
export async function toWav(source: Blob): Promise<{ wav: Blob; durationSec: number }> {
  const context = new AudioContext();
  try {
    const decoded = await context.decodeAudioData(await source.arrayBuffer());
    const frames = Math.max(1, Math.ceil(decoded.duration * SAMPLE_RATE));
    const offline = new OfflineAudioContext(1, frames, SAMPLE_RATE);
    const node = offline.createBufferSource();
    node.buffer = decoded;
    node.connect(offline.destination);
    node.start();
    const mono = (await offline.startRendering()).getChannelData(0);
    return { wav: encodeWav(mono, SAMPLE_RATE), durationSec: decoded.duration };
  } catch {
    throw new Error("Ce fichier audio n'est pas lisible par le navigateur.");
  } finally {
    await context.close();
  }
}

/** PCM 16 bits mono, en-tête RIFF standard de 44 octets. */
export function encodeWav(samples: Float32Array, sampleRate: number): Blob {
  const view = new DataView(new ArrayBuffer(44 + samples.length * 2));
  const text = (offset: number, value: string) => [...value].forEach((c, i) => view.setUint8(offset + i, c.charCodeAt(0)));
  text(0, 'RIFF');
  view.setUint32(4, 36 + samples.length * 2, true);
  text(8, 'WAVEfmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);
  view.setUint16(22, 1, true);
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * 2, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  text(36, 'data');
  view.setUint32(40, samples.length * 2, true);
  samples.forEach((sample, i) => {
    const clipped = Math.max(-1, Math.min(1, sample));
    view.setInt16(44 + i * 2, clipped < 0 ? clipped * 0x8000 : clipped * 0x7fff, true);
  });
  return new Blob([view], { type: 'audio/wav' });
}
