/** Message publié sur l'exchange oral.events par les services Spring. */
export interface OralEventMessage {
  eventId: string;
  eventType: string;
  producer?: string;
  userId?: number | string;
  payload?: Record<string, unknown>;
}

/** Publications du catalogue : content-service ne connaît pas les apprenants, on les demande à user-service. */
const POUR_TOUS_LES_APPRENANTS = ['exercise.published', 'subject.published'];

export function concernsAllLearners(event: OralEventMessage): boolean {
  return POUR_TOUS_LES_APPRENANTS.includes(event.eventType);
}

/** Destinataires d'un événement. Celui qui déclenche l'action n'est pas toujours celui à prévenir. */
export function recipientsOf(event: OralEventMessage): string[] {
  const payload = event.payload ?? {};
  switch (event.eventType) {
    case 'progress.alert.raised':
      // L'alerte concerne le formateur ; sans formateur connu, l'apprenant la reçoit
      return toIds([payload.formateurId ?? event.userId]);
    case 'class.path.assigned':
      return toIds(Array.isArray(payload.apprenantIds) ? payload.apprenantIds : []);
    default:
      return toIds([event.userId]);
  }
}

function toIds(values: unknown[]): string[] {
  return [...new Set(values.filter((value) => value !== undefined && value !== null).map(String))];
}

/** Applique le modèle de l'événement ; un type inconnu donne un message neutre. */
export function render(
  template: { sujet: string; corps: string } | null,
  event: OralEventMessage,
): { titre: string; contenu: string } {
  if (!template) {
    return { titre: event.eventType, contenu: `Événement reçu de ${event.producer ?? 'OralTrain'}.` };
  }
  const values: Record<string, unknown> = { userId: event.userId, ...event.payload };
  const fill = (text: string) =>
    text.replace(/\{\{\s*(\w+)\s*\}\}/g, (_, key: string) => String(values[key] ?? '-'));
  return { titre: fill(template.sujet), contenu: fill(template.corps) };
}

/** Lit un message ; renvoie null s'il est illisible (il ira dans la DLQ). */
export function parseEvent(content: string, routingKey: string): OralEventMessage | null {
  try {
    const event = JSON.parse(content) as Partial<OralEventMessage>;
    if (!event || typeof event !== 'object' || !event.eventId) {
      return null;
    }
    return { ...event, eventId: event.eventId, eventType: event.eventType ?? routingKey };
  } catch {
    return null;
  }
}
