import { LEVELS } from '../../core/models';

/** Un champ de formulaire. « ref » charge les choix depuis un autre service, « path » lit la valeur dans un objet imbriqué. */
export interface Field {
  name: string;
  label: string;
  type: 'text' | 'textarea' | 'number' | 'email' | 'select' | 'checkbox' | 'tags';
  options?: string[];
  ref?: RefKey;
  /** Envoie { id } au lieu de l'identifiant seul (relation JPA). */
  nested?: boolean;
  min?: number;
  max?: number;
  optional?: boolean;
  initial?: string | number | boolean;
}
export type RefKey = 'users' | 'trainers' | 'learners' | 'certifications' | 'subjects' | 'rubrics' | 'establishments';
/** Action sur une ligne, masquée quand la ligne est déjà dans l'état « done ». */
export interface Action { label: string; path: string; done: string | boolean }
export interface AdminModule {
  key: string;
  title: string;
  service: string;
  endpoint: string;
  columns: { key: string; label: string }[];
  fields: Field[];
  readOnly?: boolean;
  noEdit?: boolean;
  actions?: Action[];
  /** userId attendu en paramètre d'URL plutôt que dans le corps. */
  userIdInQuery?: boolean;
}

const level = (name = 'niveau', label = 'Niveau'): Field => ({ name, label, type: 'select', options: LEVELS, initial: 'B2' });
const ACTIONS: Action[] = [{ label: 'Publier', path: 'publish', done: 'PUBLIE' }, { label: 'Archiver', path: 'archive', done: 'ARCHIVE' }];

type Remote = Record<string, unknown>;
const fullName = (user: Remote) => `${user['prenom']} ${user['nom']}`;
const hasRole = (code: string) => (user: Remote) => (user['roles'] as { code: string }[]).some((role) => role.code === code);

/** « only » garde seulement les lignes utiles : un élève n'est pas proposé comme formateur. */
export const REFS: Record<RefKey, { endpoint: string; text: (row: Remote) => string; only?: (row: Remote) => boolean }> = {
  users: { endpoint: '/api/users', text: fullName },
  trainers: { endpoint: '/api/users', text: fullName, only: hasRole('FORMATEUR') },
  learners: { endpoint: '/api/users', text: fullName, only: hasRole('APPRENANT') },
  certifications: { endpoint: '/api/certifications', text: (c) => String(c['libelle']) },
  subjects: { endpoint: '/api/subjects', text: (s) => String(s['titre']) },
  rubrics: { endpoint: '/api/rubrics', text: (r) => String(r['nom']) },
  establishments: { endpoint: '/api/establishments', text: (e) => String(e['nom']) },
};

export const MODULES: AdminModule[] = [
  {
    key: 'subjects', title: 'Sujets', service: 'content-service', endpoint: '/api/subjects', actions: ACTIONS,
    columns: [{ key: 'titre', label: 'Titre' }, { key: 'theme', label: 'Thème' }, { key: 'dureePreparationSec', label: 'Préparation (s)' }, { key: 'statut', label: 'Statut' }],
    fields: [
      { name: 'titre', label: 'Titre', type: 'text' }, { name: 'theme', label: 'Thème', type: 'text' }, { name: 'consigne', label: 'Consigne', type: 'textarea' },
      { name: 'dureePreparationSec', label: 'Préparation (secondes)', type: 'number', min: 30, max: 1800, initial: 180 },
      { name: 'certification', label: 'Certification', type: 'select', ref: 'certifications', nested: true, optional: true },
    ],
  },
  {
    key: 'exercises', title: 'Exercices', service: 'content-service', endpoint: '/api/exercises', actions: ACTIONS,
    columns: [{ key: 'titre', label: 'Titre' }, { key: 'type', label: 'Type' }, { key: 'niveau', label: 'Niveau' }, { key: 'tags', label: 'Compétences' }, { key: 'statut', label: 'Statut' }],
    fields: [
      { name: 'titre', label: 'Titre', type: 'text' }, { name: 'consigne', label: 'Consigne', type: 'textarea' },
      { name: 'type', label: 'Type', type: 'select', options: ['MONOLOGUE', 'DIALOGUE', 'LECTURE', 'PRONONCIATION', 'ARGUMENTATION'], initial: 'MONOLOGUE' }, level(),
      { name: 'tags', label: 'Compétences travaillées (séparées par des virgules)', type: 'tags', optional: true },
      { name: 'sujet', label: 'Sujet', type: 'select', ref: 'subjects', nested: true, optional: true },
      { name: 'grille', label: 'Grille de notation', type: 'select', ref: 'rubrics', nested: true, optional: true },
    ],
  },
  {
    key: 'certifications', title: 'Certifications', service: 'content-service', endpoint: '/api/certifications',
    columns: [{ key: 'code', label: 'Code' }, { key: 'libelle', label: 'Nom' }, { key: 'langue', label: 'Langue' }, { key: 'niveauCible', label: 'Niveau visé' }],
    fields: [
      { name: 'code', label: 'Code', type: 'text' }, { name: 'libelle', label: 'Nom', type: 'text' }, { name: 'langue', label: 'Langue', type: 'select', options: ['FR', 'EN'], initial: 'FR' },
      level('niveauCible', 'Niveau visé'), level('niveauMinimalAttestation', 'Niveau minimal pour attester'),
      { name: 'nbEpreuvesRequises', label: 'Épreuves requises', type: 'number', min: 1, max: 10, initial: 1 }, { name: 'grille', label: 'Grille de notation', type: 'select', ref: 'rubrics', nested: true, optional: true },
    ],
  },
  {
    key: 'classes', title: 'Classes', service: 'classroom-service', endpoint: '/api/classes', actions: [{ label: 'Fermer', path: 'close', done: 'FERMEE' }],
    columns: [{ key: 'nom', label: 'Nom' }, { key: 'niveau', label: 'Niveau' }, { key: 'anneeScolaire', label: 'Année' }, { key: 'statut', label: 'Statut' }],
    fields: [
      { name: 'nom', label: 'Nom', type: 'text' }, level(), { name: 'anneeScolaire', label: 'Année scolaire', type: 'text', initial: '2026-2027' },
      { name: 'formateurId', label: 'Formateur', type: 'select', ref: 'trainers' }, { name: 'etablissement', label: 'Établissement', type: 'select', ref: 'establishments', nested: true, optional: true },
    ],
  },
  {
    key: 'establishments', title: 'Établissements', service: 'classroom-service', endpoint: '/api/establishments',
    columns: [{ key: 'nom', label: 'Nom' }, { key: 'adresse', label: 'Adresse' }, { key: 'ville', label: 'Ville' }],
    fields: [{ name: 'nom', label: 'Nom', type: 'text' }, { name: 'adresse', label: 'Adresse', type: 'text', optional: true }, { name: 'ville', label: 'Ville', type: 'text' }],
  },
  {
    key: 'users', title: 'Utilisateurs', service: 'user-service', endpoint: '/api/users', actions: [{ label: 'Activer', path: 'activate', done: 'ACTIF' }, { label: 'Désactiver', path: 'deactivate', done: 'INACTIF' }],
    columns: [{ key: 'prenom', label: 'Prénom' }, { key: 'nom', label: 'Nom' }, { key: 'email', label: 'E-mail' }, { key: 'statut', label: 'Statut' }],
    fields: [
      { name: 'prenom', label: 'Prénom', type: 'text' }, { name: 'nom', label: 'Nom', type: 'text' }, { name: 'email', label: 'E-mail', type: 'email' },
      { name: 'keycloakId', label: 'Identifiant Keycloak', type: 'text' },
    ],
  },
  {
    key: 'recordings', title: 'Enregistrements', service: 'recording-service', endpoint: '/api/recordings', readOnly: true, fields: [],
    columns: [{ key: 'userId', label: 'Apprenant' }, { key: 'dureeSec', label: 'Durée (s)' }, { key: 'dateCreation', label: 'Date' }, { key: 'statut', label: 'Statut' }, { key: 'derniereErreur', label: "Raison de l'échec" }],
  },
  {
    key: 'alerts', title: 'Alertes', service: 'progress-service', endpoint: '/api/alerts', userIdInQuery: true, actions: [{ label: 'Traiter', path: 'resolve', done: true }],
    columns: [{ key: 'type', label: 'Type' }, { key: 'message', label: 'Message' }, { key: 'traitee', label: 'Traitée' }],
    fields: [
      { name: 'userId', label: 'Apprenant', type: 'select', ref: 'learners' },
      { name: 'type', label: 'Type', type: 'select', options: ['STAGNATION', 'BAISSE', 'INACTIVITE', 'OBJECTIF_EN_RETARD'], initial: 'INACTIVITE' }, { name: 'message', label: 'Message', type: 'textarea' },
    ],
  },
  {
    key: 'notifications', title: 'Notifications', service: 'notification-service', endpoint: '/api/notifications',
    columns: [{ key: 'userId', label: 'Destinataire' }, { key: 'titre', label: 'Titre' }, { key: 'contenu', label: 'Message' }, { key: 'lue', label: 'Lue' }],
    fields: [{ name: 'userId', label: 'Destinataire', type: 'select', ref: 'users' }, { name: 'titre', label: 'Titre', type: 'text' }, { name: 'contenu', label: 'Message', type: 'textarea' }],
  },
  {
    key: 'templates', title: 'Modèles de message', service: 'notification-service', endpoint: '/api/templates',
    columns: [{ key: 'eventType', label: 'Événement' }, { key: 'sujet', label: 'Titre' }, { key: 'corps', label: 'Message' }],
    fields: [{ name: 'eventType', label: "Type d'événement", type: 'text' }, { name: 'sujet', label: 'Titre', type: 'text' }, { name: 'corps', label: 'Message', type: 'textarea' }],
  },
  {
    key: 'events', title: 'Événements reçus', service: 'notification-service', endpoint: '/api/events', readOnly: true, fields: [],
    columns: [{ key: 'eventType', label: 'Type' }, { key: 'eventId', label: 'Identifiant' }, { key: 'statut', label: 'Statut' }, { key: 'dateReception', label: 'Reçu le' }],
  },
];
