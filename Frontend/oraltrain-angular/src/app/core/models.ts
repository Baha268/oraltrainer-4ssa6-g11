export type Level = 'A1' | 'A2' | 'B1' | 'B2' | 'C1' | 'C2';
export const LEVELS: Level[] = ['A1', 'A2', 'B1', 'B2', 'C1', 'C2'];

export type Skill = 'PRONONCIATION' | 'FLUIDITE' | 'INTONATION' | 'GRAMMAIRE' | 'LEXIQUE' | 'COHERENCE';
export const SKILLS: Skill[] = ['PRONONCIATION', 'FLUIDITE', 'INTONATION', 'GRAMMAIRE', 'LEXIQUE', 'COHERENCE'];

export interface User { id: number; keycloakId: string; nom: string; prenom: string; email: string; statut: string; roles: { code: string }[]; indisponible?: boolean }

export interface Certification { id: number; code: string; libelle: string; langue: string; niveauCible: Level; niveauMinimalAttestation: Level; indisponible?: boolean }
export interface Subject { id: number; titre: string; theme: string | null; consigne: string | null; dureePreparationSec: number; statut: string; certification: Certification | null; indisponible?: boolean }
export interface Exercise { id: number; titre: string; consigne: string | null; type: string; niveau: Level; tags: string[]; statut: string; sujet?: Subject | null }

export interface VoiceAnalysis { debitMotsParMin: number; nbPauses: number; dureeMoyennePauseSec: number; hauteurMoyenneHz: number; variationHauteur: number; scoreFluidite: number; scoreIntonation: number; scorePrononciation: { scoreGlobal: number } | null }
export interface Recording { id: number; userId: number; exerciseId: number | null; simulationId: number | null; dureeSec: number; statut: string; nbTentatives: number; derniereErreur: string | null; dateCreation: string; audioRef: string; transcription: { texte: string; confiance: number } | null; analyseVocale: VoiceAnalysis | null }

export interface CriterionScore { id?: number; critere: Skill; score: number; scoreAjuste: number | null; ponderation: number | null; commentaire: string | null }
export interface Correction { id?: number; type: string; extraitOriginal: string; proposition: string; explication: string | null }
export interface Feedback { id: number; userId: number; recordingId: number; exerciseId: number | null; simulationId: number | null; scoreGlobal: number; niveauEstime: Level; statut: 'GENERE' | 'VALIDE' | 'AJUSTE'; dateGeneration?: string; scoresCriteres: CriterionScore[]; corrections: Correction[]; recommandations: { id?: number; description: string; priorite: number; exerciseId: number | null }[] }
export interface FeedbackContext { feedback: Feedback; exercice: Exercise | null; analyseVocale: VoiceAnalysis | null; transcription: { texte: string; confiance: number } | null; donneesPartielles: boolean }

export interface ExamStep { id: number; type: 'PREPARATION' | 'MONOLOGUE' | 'INTERACTION'; ordre: number; dureeMaxSec: number; statut: 'EN_ATTENTE' | 'EN_COURS' | 'TERMINEE'; recordingId: number | null; scoreFeedback: number | null; relances: { id: number; question: string; ordre: number }[] }
export interface Exam { id: number; userId: number; certificationId: number; subjectId: number; statut: 'CREEE' | 'EN_COURS' | 'EN_ATTENTE_FEEDBACK' | 'TERMINEE' | 'ABANDONNEE'; dateDebut: string | null; dateFin: string | null; preparationRestanteSec: number | null; etapes: ExamStep[]; noteEstimee: { scoreGlobal: number; niveauEstime: Level; detailParCritere: string | null } | null }
export interface ExamDetail { simulation: Exam; sujet: Subject | null; certification: Certification | null }

export interface ScorePoint { id: number; competence: Skill; score: number; niveau: Level; source: string; dateMesure: string }
export interface Goal { id: number; niveauCible: Level; competence: Skill; echeance: string | null; pourcentageAtteint: number; statut: string }
export interface Alert { id: number; type: string; message: string; formateurId: number | null; traitee: boolean; dateCreation: string; userId: number }
export interface Certificate { id: number; certificationId: number; niveau: Level; codeVerification: string; dateEmission: string; userId: number }
export interface Progress { userId: number; niveauActuel: Level; tendance: 'HAUSSE' | 'STABLE' | 'BAISSE'; derniereActivite: string; historiques: ScorePoint[]; objectifs: Goal[]; alertes: Alert[]; attestations: Certificate[] }
export interface Recommendation { competenceFaible: Skill; scoreActuel: number; exercicesRecommandes: Exercise[] }

export interface AssignedPath { id: number; certificationId: number; subjectIds: number[]; dateAffectation: string; dateLimite: string | null }
export interface TrainerComment { id: number; formateurId: number; apprenantId: number; contenu: string; dateCreation: string }
export interface SchoolClass { id: number; nom: string; niveau: Level; anneeScolaire: string; formateurId: number; statut: string; inscriptions: { id: number; apprenantId: number; statut: string }[]; parcours: AssignedPath[]; commentaires: TrainerComment[] }
export interface ProgressSummary { userId: number; niveauActuel: Level; tendance: string; moyenneScores: number; nbAttestations: number; nbAlertesOuvertes: number }
export interface ClassDashboard { classeId: number; nom: string; niveau: Level; statut: string; formateur: User | null; apprenants: User[]; progressions: ProgressSummary[]; moyenneClasse: number | null; apprenantsEnDifficulte: number[]; donneesPartielles: boolean }

export interface AppNotification { id: string; userId: string; titre: string; contenu: string; lue: boolean; dateCreation: string; eventType: string | null }

/** Erreur renvoyée par tous les services et par la Gateway (RFC 9457). */
export interface ProblemDetail { title?: string; status?: number; detail?: string; service?: string }

const LABELS: Record<string, string> = {
  PRONONCIATION: 'Prononciation', FLUIDITE: 'Fluidité', INTONATION: 'Intonation', GRAMMAIRE: 'Grammaire', LEXIQUE: 'Vocabulaire', COHERENCE: 'Cohérence',
  MONOLOGUE: 'Monologue suivi', DIALOGUE: 'Dialogue', LECTURE: 'Lecture', ARGUMENTATION: 'Argumentation', PREPARATION: 'Préparation', INTERACTION: 'Échange avec le jury',
  CREEE: 'À commencer', EN_COURS: 'En cours', EN_ATTENTE_FEEDBACK: 'Correction en cours', TERMINEE: 'Terminé', ABANDONNEE: 'Abandonné',
  GENERE: 'En attente de validation', VALIDE: 'Validé', AJUSTE: 'Ajusté', RECU: 'Reçu', ANALYSE: 'Analysé', ECHEC: 'Échec', EN_TRANSCRIPTION: 'En transcription', EN_ANALYSE: 'En analyse',
  HAUSSE: 'En hausse', STABLE: 'Stable', BAISSE: 'En baisse', ATTEINT: 'Atteint', EN_RETARD: 'En retard',
  STAGNATION: 'Stagnation', INACTIVITE: 'Inactivité', OBJECTIF_EN_RETARD: 'Objectif en retard',
  OUVERTE: 'Ouverte', FERMEE: 'Fermée', ARCHIVEE: 'Archivée', BROUILLON: 'Brouillon', PUBLIE: 'Publié', ARCHIVE: 'Archivé',
  ACTIF: 'Actif', INACTIF: 'Inactif', SUSPENDU: 'Suspendu', REFORMULATION: 'Reformulation',
};

export function label(code: string | null | undefined): string {
  return code ? (LABELS[code] ?? code) : '';
}
