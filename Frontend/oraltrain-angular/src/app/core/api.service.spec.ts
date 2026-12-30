import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ApiService } from './api.service';

describe('ApiService', () => {
  let api: ApiService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(ApiService);
    backend = TestBed.inject(HttpTestingController);
  });

  it('passe toujours par la Gateway (8090)', () => {
    void api.exercises();
    void api.classDashboard(1);
    void api.notifications(1);
    const requests = backend.match(() => true);
    expect(requests.length).toBe(3);
    expect(requests.every((r) => r.request.url.startsWith('http://localhost:8090/api/'))).toBeTrue();
  });

  it("n'envoie que les champs connus avec l'audio", () => {
    void api.upload({ audio: new Blob(['x']), userId: 5, exerciseId: 1, langue: 'fr' });
    const body = backend.expectOne('http://localhost:8090/api/recordings/upload').request.body as FormData;
    expect(['audio', 'userId', 'exerciseId', 'langue'].every((key) => body.has(key))).toBeTrue();
    expect(['simulationId', 'etapeId', 'transcription', 'confiance'].some((key) => body.has(key))).toBeFalse();
  });

  it('affiche la phrase du Problem Details', () => {
    const error = (status: number, body: unknown) => new HttpErrorResponse({ status, error: body });
    expect(api.message(error(503, { detail: 'content-service ne répond pas' }))).toBe('content-service ne répond pas');
    expect(api.message(error(403, null))).toContain('rôle');
    expect(api.message(error(0, null))).toContain('Gateway');
  });
});
