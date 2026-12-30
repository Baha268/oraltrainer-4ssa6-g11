import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  Alert, AppNotification, AssignedPath, Certificate, Certification, ClassDashboard, Exam, ExamDetail, Exercise, Feedback,
  FeedbackContext, Goal, ProblemDetail, Progress, Recommendation, Recording, SchoolClass, Skill, Subject, TrainerComment, User,
} from './models';

export interface UploadInput {
  audio: Blob;
  userId: number;
  exerciseId?: number;
  simulationId?: number;
  etapeId?: number;
  transcription?: string;
  confiance?: number;
  langue: string;
}

type Params = Record<string, string | number | boolean | undefined>;

/** Tous les appels REST de l'application, à travers l'API Gateway. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  // --- Appels génériques (utilisés aussi par l'administration) ---
  get<T>(path: string, params: Params = {}): Promise<T> {
    const defined = Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined)) as Record<string, string>;
    return firstValueFrom(this.http.get<T>(this.url(path), { params: defined }));
  }
  post<T>(path: string, body: unknown = {}): Promise<T> {
    return firstValueFrom(this.http.post<T>(this.url(path), body));
  }
  put<T>(path: string, body: unknown = {}): Promise<T> {
    return firstValueFrom(this.http.put<T>(this.url(path), body));
  }
  delete(path: string): Promise<void> {
    return firstValueFrom(this.http.delete<void>(this.url(path)));
  }

  /** Phrase à afficher pour une erreur : le champ « detail » du Problem Details quand il existe. */
  message(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      if (error.status === 0) return "L'API Gateway ne répond pas. Vérifiez qu'elle est démarrée, puis réessayez.";
      const problem = error.error as ProblemDetail | null;
      if (problem?.detail) return problem.detail;
      if (error.status === 403) return 'Votre rôle ne permet pas cette action.';
      return `Le serveur a répondu avec une erreur ${error.status}.`;
    }
    return error instanceof Error ? error.message : 'Une erreur inattendue est survenue.';
  }

  // --- user-service ---
  me = () => this.get<User>('/api/users/me');
  users = () => this.get<User[]>('/api/users');

  // --- content-service ---
  exercises = () => this.get<Exercise[]>('/api/exercises', { statut: 'PUBLIE' });
  exercise = (id: number) => this.get<Exercise>(`/api/exercises/${id}`);
  subjects = () => this.get<Subject[]>('/api/subjects', { statut: 'PUBLIE' });
  certifications = () => this.get<Certification[]>('/api/certifications');

  // --- recording-service ---
  recordings = (userId: number) => this.get<Recording[]>('/api/recordings', { userId });
  retryRecording = (id: number) => this.post<Recording>(`/api/recordings/${id}/retry`);
  audio = (recordingId: number) =>
    firstValueFrom(this.http.get(this.url(`/api/recordings/${recordingId}/audio`), { responseType: 'blob' }));
  upload(input: UploadInput): Promise<Recording> {
    const form = new FormData();
    form.append('audio', input.audio, 'oral.wav');
    for (const key of ['userId', 'exerciseId', 'simulationId', 'etapeId', 'transcription', 'confiance', 'langue'] as const) {
      const value = input[key];
      if (value !== undefined && value !== '') form.append(key, String(value));
    }
    return this.post<Recording>('/api/recordings/upload', form);
  }

  // --- simulation-service ---
  exams = (userId?: number) => this.get<Exam[]>('/api/simulations', { userId });
  exam = (id: number) => this.get<Exam>(`/api/simulations/${id}`);
  examDetails = (id: number) => this.get<ExamDetail>(`/api/simulations/${id}/details`);
  createExam = (userId: number, certificationId: number, subjectId: number) =>
    this.post<Exam>('/api/simulations', { userId, certificationId, subjectId });
  startExam = (id: number) => this.post<Exam>(`/api/simulations/${id}/start`);
  completeStep = (id: number, stepId: number, recordingId?: number) =>
    this.post<Exam>(`/api/simulations/${id}/steps/${stepId}/complete${recordingId ? `?recordingId=${recordingId}` : ''}`);

  // --- feedback-service ---
  feedbacks = (params: { userId?: number; statut?: string } = {}) => this.get<Feedback[]>('/api/feedbacks', params);
  feedbackContext = (id: number) => this.get<FeedbackContext>(`/api/feedbacks/${id}/context`);
  validateFeedback = (id: number, formateurId: number) =>
    this.put<Feedback>(`/api/feedbacks/${id}/validate?formateurId=${formateurId}`);
  adjustFeedback = (id: number, formateurId: number, scoresCriteres: { critere: Skill; score: number }[]) =>
    this.put<Feedback>(`/api/feedbacks/${id}/adjust?formateurId=${formateurId}`, { scoresCriteres });

  /** Le feedback est créé par RabbitMQ après l'analyse : on l'attend quelques secondes. */
  async waitForFeedback(userId: number, recordingId: number, attempts = 15): Promise<Feedback | null> {
    for (let i = 0; i < attempts; i++) {
      const found = (await this.feedbacks({ userId })).find((f) => f.recordingId === recordingId);
      if (found) return found;
      await new Promise((resolve) => setTimeout(resolve, 1500));
    }
    return null;
  }

  // --- progress-service ---
  progress = (userId: number) => this.get<Progress>(`/api/progress/${userId}`);
  recommendations = (userId: number) => this.get<Recommendation[]>(`/api/recommendations/${userId}`);
  createGoal = (userId: number, goal: Pick<Goal, 'niveauCible' | 'competence' | 'echeance'>) =>
    this.post<Goal>(`/api/goals?userId=${userId}`, goal);
  alerts = (params: { formateurId?: number; traitee?: boolean }) => this.get<Alert[]>('/api/alerts', params);
  resolveAlert = (id: number) => this.put<Alert>(`/api/alerts/${id}/resolve`);
  issueCertificate = (userId: number, certificationId: number, niveau: string) =>
    this.post<Certificate>(`/api/attestations?userId=${userId}`, { certificationId, niveau });

  // --- classroom-service ---
  classes = (formateurId?: number) => this.get<SchoolClass[]>('/api/classes', { formateurId });
  classesOfLearner = (userId: number) => this.get<SchoolClass[]>(`/api/classes/by-learner/${userId}`);
  schoolClass = (id: number) => this.get<SchoolClass>(`/api/classes/${id}`);
  classDashboard = (id: number) => this.get<ClassDashboard>(`/api/classes/${id}/dashboard`);
  enroll = (classId: number, apprenantId: number) => this.post(`/api/classes/${classId}/enrollments`, { apprenantId });
  assignPath = (classId: number, path: { certificationId: number; subjectIds: number[]; dateLimite: string | null }) =>
    this.post<AssignedPath>(`/api/classes/${classId}/paths`, path);
  comment = (classId: number, comment: { formateurId: number; apprenantId: number; contenu: string }) =>
    this.post<TrainerComment>(`/api/classes/${classId}/comments`, comment);

  // --- notification-service ---
  notifications = (userId: number) => this.get<AppNotification[]>('/api/notifications', { userId });
  markNotificationRead = (id: string) => this.put(`/api/notifications/${encodeURIComponent(id)}/read`);

  private url(path: string): string {
    return environment.gatewayUrl + path;
  }
}
