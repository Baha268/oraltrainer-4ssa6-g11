import { Component, ElementRef, OnDestroy, computed, input, output, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { toWav } from '../core/wav';

export interface Take { audio: Blob; durationSec: number; transcription?: string; confiance?: number }

/** API de reconnaissance vocale du navigateur (absente des types TypeScript standard). */
interface SpeechResultEvent { resultIndex: number; results: ArrayLike<ArrayLike<{ transcript: string; confidence: number }> & { isFinal: boolean }> }
interface SpeechRecognizer { lang: string; continuous: boolean; interimResults: boolean; onresult: ((e: SpeechResultEvent) => void) | null; onerror: (() => void) | null; start(): void; stop(): void }
type SpeechWindow = Window & { SpeechRecognition?: new () => SpeechRecognizer; webkitSpeechRecognition?: new () => SpeechRecognizer };

/** Enregistre au micro (ou importe un fichier), propose la réécoute et la transcription avant l'envoi. */
@Component({
  selector: 'app-recorder',
  standalone: true,
  imports: [FormsModule],
  template: `
    <canvas #wave width="900" height="120" [hidden]="!recording()" aria-hidden="true"></canvas>
    @if (recording()) {
      <div class="row between">
        <button type="button" class="btn stop" (click)="stop()"><span class="square"></span> Terminer l'enregistrement</button>
        <span class="time num" role="timer">{{ clock() }}</span>
      </div>
      @if (live()) {
        <p class="muted small">{{ live() }}</p>
      }
    } @else if (take()) {
      <audio controls [src]="previewUrl()"></audio>
      <label class="field">
        <span>Ce que vous avez dit</span>
        <textarea [(ngModel)]="text" [disabled]="busy()" placeholder="Écrivez ou corrigez ici votre texte."></textarea>
        <small class="muted">Facultatif. Sans texte, seules la fluidité et l'intonation sont notées.</small>
      </label>
      <div class="row">
        <button type="button" class="btn primary" (click)="send()" [disabled]="busy()">{{ busy() ? 'Analyse en cours…' : 'Envoyer ma réponse' }}</button>
        <button type="button" class="btn" (click)="reset()" [disabled]="busy()">Recommencer</button>
      </div>
    } @else {
      <div class="row">
        <button type="button" class="btn record" (click)="start()" [disabled]="converting()"><span class="dot"></span> Enregistrer ma réponse</button>
        <label class="btn file">{{ converting() ? 'Lecture du fichier…' : 'Importer un fichier audio' }}<input type="file" accept="audio/*" (change)="importFile($event)" [disabled]="converting()" /></label>
      </div>
      @if (canTranscribe) {
        <label class="check small"><input type="checkbox" [(ngModel)]="useSpeech" /> <span>Transcrire automatiquement (l'audio est traité par le service vocal de votre navigateur)</span></label>
      }
    }
    @if (error()) {
      <p class="notice bad" role="alert">{{ error() }}</p>
    }
  `,
  styles: `
    :host { display: grid; gap: 16px; }
    canvas { width: 100%; height: 88px; border-radius: 12px; background: var(--ink); }
    audio { width: 100%; }
    .record { background: var(--rec); border-color: var(--rec); color: #fff; }
    .record:hover { background: #a92816; border-color: #a92816; }
    .dot { width: 12px; height: 12px; border-radius: 50%; background: #fff; }
    .square { width: 12px; height: 12px; border-radius: 3px; background: var(--rec); }
    .time { font: 700 1.6rem var(--display); }
    .file { position: relative; }
    .file input { position: absolute; inset: 0; opacity: 0; cursor: pointer; }
    .file:focus-within { outline: 3px solid var(--amber); outline-offset: 2px; }
  `,
})
export class RecorderComponent implements OnDestroy {
  readonly lang = input('fr-FR');
  readonly maxSeconds = input(600);
  readonly busy = input(false);
  readonly submitted = output<Take>();

  readonly recording = signal(false);
  readonly converting = signal(false);
  readonly elapsed = signal(0);
  readonly live = signal('');
  readonly take = signal<{ audio: Blob; durationSec: number } | null>(null);
  readonly previewUrl = signal('');
  readonly error = signal('');
  readonly clock = computed(() => {
    const left = Math.max(0, this.maxSeconds() - this.elapsed());
    return `${Math.floor(left / 60)}:${String(left % 60).padStart(2, '0')}`;
  });

  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('wave');
  private readonly speechApi = (window as SpeechWindow).SpeechRecognition ?? (window as SpeechWindow).webkitSpeechRecognition;
  readonly canTranscribe = !!this.speechApi;
  useSpeech = false;
  text = '';

  private stream?: MediaStream;
  private recorder?: MediaRecorder;
  private context?: AudioContext;
  private speech?: SpeechRecognizer;
  private timer?: ReturnType<typeof setInterval>;
  private heard = '';
  private confidences: number[] = [];
  private destroyed = false;

  async start(): Promise<void> {
    this.error.set('');
    try {
      this.stream = await navigator.mediaDevices.getUserMedia({ audio: true });
    } catch {
      this.error.set("Le micro n'est pas accessible. Autorisez-le dans le navigateur, ou importez un fichier audio.");
      return;
    }
    if (this.destroyed) {
      this.release();
      return;
    }
    const chunks: Blob[] = [];
    this.recorder = new MediaRecorder(this.stream);
    this.recorder.ondataavailable = (e) => chunks.push(e.data);
    this.recorder.onstop = () => {
      const type = this.recorder?.mimeType;
      this.release();
      if (!this.destroyed) void this.convert(new Blob(chunks, { type }), this.heard.trim());
    };
    this.recorder.start();
    this.recording.set(true);
    this.elapsed.set(0);
    this.timer = setInterval(() => {
      this.elapsed.update((s) => s + 1);
      if (this.elapsed() >= this.maxSeconds()) this.stop();
    }, 1000);
    this.draw(this.stream);
    if (this.useSpeech) this.listen();
  }

  stop(): void {
    this.recording.set(false);
    if (this.recorder?.state === 'recording') this.recorder.stop();
  }

  async importFile(event: Event): Promise<void> {
    const field = event.target as HTMLInputElement;
    const file = field.files?.[0];
    field.value = '';
    if (file) await this.convert(file, '');
  }

  send(): void {
    const take = this.take();
    if (!take) return;
    const transcription = this.text.trim();
    // Une confiance n'a de sens que si le texte vient de la reconnaissance vocale, sans retouche
    const automatic = transcription !== '' && transcription === this.heard.trim() && this.confidences.length > 0;
    const confiance = automatic ? this.confidences.reduce((a, b) => a + b, 0) / this.confidences.length : undefined;
    this.submitted.emit({ ...take, transcription: transcription || undefined, confiance });
  }

  reset(): void {
    URL.revokeObjectURL(this.previewUrl());
    this.take.set(null);
    this.previewUrl.set('');
    this.text = '';
    this.heard = '';
    this.confidences = [];
    this.live.set('');
    this.error.set('');
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    this.stop();
    this.release();
    URL.revokeObjectURL(this.previewUrl());
  }

  private async convert(source: Blob, text: string): Promise<void> {
    this.converting.set(true);
    this.error.set('');
    try {
      const { wav, durationSec } = await toWav(source);
      this.text = text;
      this.previewUrl.set(URL.createObjectURL(wav));
      this.take.set({ audio: wav, durationSec });
    } catch (e) {
      this.error.set((e as Error).message);
    } finally {
      this.converting.set(false);
    }
  }

  private listen(): void {
    if (!this.speechApi) return;
    this.heard = '';
    this.confidences = [];
    this.speech = new this.speechApi();
    this.speech.lang = this.lang();
    this.speech.continuous = true;
    this.speech.interimResults = true;
    this.speech.onresult = (e) => {
      let interim = '';
      for (let i = e.resultIndex; i < e.results.length; i++) {
        const best = e.results[i][0];
        if (e.results[i].isFinal) {
          this.heard += `${best.transcript} `;
          if (best.confidence > 0) this.confidences.push(best.confidence);
        } else {
          interim += best.transcript;
        }
      }
      this.live.set(this.heard + interim);
    };
    this.speech.onerror = () => this.live.set('');
    this.speech.start();
  }

  private draw(stream: MediaStream): void {
    this.context = new AudioContext();
    const analyser = this.context.createAnalyser();
    analyser.fftSize = 1024;
    this.context.createMediaStreamSource(stream).connect(analyser);
    const samples = new Uint8Array(analyser.fftSize);
    const canvas = this.canvas().nativeElement;
    const pen = canvas.getContext('2d');
    const bars: number[] = [];
    const frame = () => {
      if (!this.recording() || !pen) return;
      analyser.getByteTimeDomainData(samples);
      const peak = samples.reduce((max, s) => Math.max(max, Math.abs(s - 128)), 0) / 128;
      bars.push(peak);
      if (bars.length > 150) bars.shift();
      pen.clearRect(0, 0, canvas.width, canvas.height);
      pen.fillStyle = '#ffb454';
      bars.forEach((b, i) => {
        const height = Math.max(3, b * canvas.height);
        pen.fillRect(i * 6, (canvas.height - height) / 2, 3, height);
      });
      requestAnimationFrame(frame);
    };
    frame();
  }

  private release(): void {
    clearInterval(this.timer);
    this.speech?.stop();
    this.speech = undefined;
    this.stream?.getTracks().forEach((track) => track.stop());
    void this.context?.close().catch(() => undefined);
    this.context = undefined;
  }
}
