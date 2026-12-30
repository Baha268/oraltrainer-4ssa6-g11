import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { SessionService } from './core/session.service';

const adminOnly: CanActivateFn = () => inject(SessionService).isAdmin() || inject(Router).parseUrl('/');

export const routes: Routes = [
  { path: '', pathMatch: 'full', title: 'Accueil · OralTrain', loadComponent: () => import('./pages/home.component').then((m) => m.HomeComponent) },
  { path: 'exercices', title: 'Exercices · OralTrain', loadComponent: () => import('./pages/exercises.component').then((m) => m.ExercisesComponent) },
  { path: 'exercices/:id', title: "S'entraîner · OralTrain", loadComponent: () => import('./pages/practice.component').then((m) => m.PracticeComponent) },
  { path: 'examens', title: 'Examens blancs · OralTrain', loadComponent: () => import('./pages/exams.component').then((m) => m.ExamsComponent) },
  { path: 'examens/:id', title: 'Examen blanc · OralTrain', loadComponent: () => import('./pages/exam.component').then((m) => m.ExamComponent) },
  { path: 'feedbacks', title: 'Feedbacks · OralTrain', loadComponent: () => import('./pages/feedbacks.component').then((m) => m.FeedbacksComponent) },
  { path: 'feedbacks/:id', title: 'Feedback · OralTrain', loadComponent: () => import('./pages/feedback.component').then((m) => m.FeedbackComponent) },
  { path: 'progression', title: 'Progression · OralTrain', loadComponent: () => import('./pages/progress.component').then((m) => m.ProgressComponent) },
  { path: 'progression/:userId', title: 'Progression · OralTrain', loadComponent: () => import('./pages/progress.component').then((m) => m.ProgressComponent) },
  { path: 'classes', title: 'Classes · OralTrain', loadComponent: () => import('./pages/classes.component').then((m) => m.ClassesComponent) },
  { path: 'classes/:id', title: 'Classe · OralTrain', loadComponent: () => import('./pages/class.component').then((m) => m.ClassComponent) },
  { path: 'administration', canActivate: [adminOnly], title: 'Administration · OralTrain', loadComponent: () => import('./pages/admin/admin.component').then((m) => m.AdminComponent) },
  { path: 'administration/:module', canActivate: [adminOnly], title: 'Administration · OralTrain', loadComponent: () => import('./pages/admin/admin.component').then((m) => m.AdminComponent) },
  { path: '**', redirectTo: '' },
];
