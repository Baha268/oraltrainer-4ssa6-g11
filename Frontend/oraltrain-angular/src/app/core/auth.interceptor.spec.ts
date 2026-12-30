import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed, fakeAsync, tick } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { authInterceptor } from './auth.interceptor';
import { SessionService } from './session.service';

describe('authInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: SessionService, useValue: { token: () => Promise.resolve('jwt') } },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  it('envoie le JWT à la Gateway', fakeAsync(() => {
    http.get(`${environment.gatewayUrl}/api/users/me`).subscribe();
    tick();
    const request = backend.expectOne(`${environment.gatewayUrl}/api/users/me`);
    expect(request.request.headers.get('Authorization')).toBe('Bearer jwt');
  }));

  it("n'envoie jamais le JWT à une autre adresse", fakeAsync(() => {
    for (const url of ['http://localhost:8099/x', 'http://localhost:80901/x', 'https://exemple.tn/x']) {
      http.get(url).subscribe();
      tick();
      expect(backend.expectOne(url).request.headers.has('Authorization')).toBeFalse();
    }
  }));
});
