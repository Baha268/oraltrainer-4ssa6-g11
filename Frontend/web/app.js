const GATEWAY_URL = 'http://localhost:8090';
const KEYCLOAK_TOKEN_URL = 'http://localhost:8099/realms/OralTrainRealm/protocol/openid-connect/token';
let keycloakAccessToken = null;
let currentView = 'dashboard';

const ALL_TESTS = [
  { name: 'recording -> simulation (check-step)', path: '/api/recordings/check-step?simulationId=1&stepId=2' },
  { name: 'simulation -> content (subject)', path: '/api/simulations/feign/subjects/1' },
  { name: 'simulation -> content (certification)', path: '/api/simulations/feign/certifications/1' },
  { name: 'simulation -> content (details)', path: '/api/simulations/1/details' },
  { name: 'feedback -> recording (transcription)', path: '/api/feedbacks/feign/recordings/1/transcription' },
  { name: 'feedback -> recording (analysis)', path: '/api/feedbacks/feign/recordings/1/analysis' },
  { name: 'feedback -> content (exercise)', path: '/api/feedbacks/feign/exercises/1' },
  { name: 'feedback -> content (rubric)', path: '/api/feedbacks/feign/rubrics/1' },
  { name: 'feedback -> recording + content (context)', path: '/api/feedbacks/1/context' },
  { name: 'progress -> content (certification)', path: '/api/progress/feign/certifications/1' },
  { name: 'progress -> content (exercises)', path: '/api/progress/feign/exercises?tags=coherence&niveau=B2' },
  { name: 'progress -> classroom (classes)', path: '/api/progress/feign/classes/by-learner/1' },
  { name: 'classroom -> progress (summary)', path: '/api/classes/feign/progress/summary?userIds=1' },
  { name: 'classroom -> content (subject)', path: '/api/classes/feign/subjects/1' },
  { name: 'classroom -> user + progress (dashboard)', path: '/api/classes/1/dashboard' },
  { name: 'notification -> user (recipient)', path: '/api/notifications/recipient/1' },
];

const CRUD_CONFIG = {
  users: {
    label: 'Utilisateurs (user-service :8091)',
    endpoint: '/api/users',
    rabbitEvent: 'user.registered → notification-service',
    feignNote: 'Fournisseur synchrone pour classroom-service & notification-service',
    fields: [
      { name: 'keycloakId', label: 'Keycloak ID', type: 'text', default: () => `kc-demo-${Date.now().toString().slice(-4)}` },
      { name: 'prenom', label: 'Prénom', type: 'text', default: 'Youssef' },
      { name: 'nom', label: 'Nom', type: 'text', default: 'Ben Ali' },
      { name: 'email', label: 'Email', type: 'email', default: () => `youssef.${Date.now().toString().slice(-4)}@oraltrain.tn` },
    ],
    columns: ['id', 'prenom', 'nom', 'email', 'statut'],
  },
  subjects: {
    label: 'Sujets Oraux (content-service :8082)',
    endpoint: '/api/subjects',
    rabbitEvent: null,
    feignNote: 'Fournisseur synchrone pour simulation, progress & classroom',
    fields: [
      { name: 'titre', label: 'Titre du sujet', type: 'text', default: 'L’impact du numérique sur l’éducation' },
      { name: 'theme', label: 'Thème', type: 'text', default: 'Société & Innovation' },
      { name: 'consigne', label: 'Consigne', type: 'text', default: 'Présentez 2 avantages et 2 risques en 3 minutes.' },
      { name: 'dureePreparationSec', label: 'Préparation (sec)', type: 'number', default: 180 },
    ],
    columns: ['id', 'titre', 'theme', 'statut'],
  },
  recordings: {
    label: 'Enregistrements (recording-service :8083)',
    endpoint: '/api/recordings',
    rabbitEvent: 'recording.analysed → feedback-service & notification-service',
    feignNote: 'Appelle simulation-service en synchrone (OpenFeign)',
    fields: [
      { name: 'userId', label: 'User ID', type: 'number', default: 1 },
      { name: 'exerciseId', label: 'Exercise ID', type: 'number', default: 1 },
      { name: 'audioRef', label: 'Référence Audio', type: 'text', default: 'audio/demo-oral.wav' },
      { name: 'dureeSec', label: 'Durée (sec)', type: 'number', default: 95 },
      { name: 'format', label: 'Format', type: 'text', default: 'wav' },
    ],
    columns: ['id', 'userId', 'audioRef', 'dureeSec', 'statut'],
  },
  simulations: {
    label: 'Simulations (simulation-service :8084)',
    endpoint: '/api/simulations',
    rabbitEvent: 'simulation.completed → progress-service & notification-service',
    feignNote: 'Appelle content-service en synchrone (OpenFeign)',
    fields: [
      { name: 'userId', label: 'User ID', type: 'number', default: 1 },
      { name: 'certificationId', label: 'Certification ID', type: 'number', default: 1 },
      { name: 'subjectId', label: 'Subject ID', type: 'number', default: 1 },
    ],
    columns: ['id', 'userId', 'certificationId', 'subjectId', 'statut'],
  },
  feedbacks: {
    label: 'Feedbacks (feedback-service :8085)',
    endpoint: '/api/feedbacks',
    rabbitEvent: 'feedback.generated → progress-service + simulation-service + notification-service',
    feignNote: 'Appelle recording-service & content-service (OpenFeign)',
    fields: [
      { name: 'userId', label: 'User ID', type: 'number', default: 1 },
      { name: 'recordingId', label: 'Recording ID', type: 'number', default: () => Math.floor(1000 + Math.random() * 9000) },
      { name: 'exerciseId', label: 'Exercise ID', type: 'number', default: 1 },
      { name: 'scoreGlobal', label: 'Score (/100)', type: 'number', default: 85 },
      { name: 'niveauEstime', label: 'Niveau CECRL', type: 'text', default: 'B2' },
    ],
    columns: ['id', 'userId', 'recordingId', 'scoreGlobal', 'niveauEstime', 'statut'],
  },
  alerts: {
    label: 'Alertes Progression (progress-service :8086)',
    endpoint: '/api/alerts',
    rabbitEvent: 'progress.alert.raised → notification-service',
    feignNote: 'Appelle classroom-service (OpenFeign) pour résoudre le formateurId',
    fields: [
      { name: 'userId', label: 'User ID', type: 'number', default: 1 },
      { name: 'type', label: 'Type (INACTIVITE / CHUTE_SCORE)', type: 'text', default: 'INACTIVITE' },
      { name: 'message', label: 'Message d’alerte', type: 'text', default: 'Baisse de pratique orale cette semaine' },
    ],
    columns: ['id', 'type', 'message', 'formateurId', 'traitee'],
  },
  classes: {
    label: 'Classes (classroom-service :8089)',
    endpoint: '/api/classes',
    rabbitEvent: 'class.path.assigned / trainer.comment.added → notification-service',
    feignNote: 'Appelle user-service, content-service & progress-service (OpenFeign)',
    fields: [
      { name: 'nom', label: 'Nom de la classe', type: 'text', default: 'Groupe 4SSA6-Demo' },
      { name: 'niveau', label: 'Niveau CECRL', type: 'text', default: 'B2' },
      { name: 'anneeScolaire', label: 'Année scolaire', type: 'text', default: '2026-2027' },
      { name: 'formateurId', label: 'Formateur ID', type: 'number', default: 2 },
    ],
    columns: ['id', 'nom', 'niveau', 'anneeScolaire', 'statut'],
  },
  notifications: {
    label: 'Notifications (notification-service :8088 NestJS)',
    endpoint: '/api/notifications',
    rabbitEvent: 'Consumer global (#) de tous les événements RabbitMQ oral.events',
    feignNote: 'Appelle user-service en synchrone (/recipient/:id)',
    fields: [
      { name: 'userId', label: 'User ID', type: 'text', default: '1' },
      { name: 'canal', label: 'Canal (IN_APP / EMAIL)', type: 'text', default: 'IN_APP' },
      { name: 'titre', label: 'Titre', type: 'text', default: 'Rappel entraînement' },
      { name: 'contenu', label: 'Contenu', type: 'text', default: 'Pensez à compléter votre simulation orale.' },
    ],
    columns: ['id', 'userId', 'canal', 'titre', 'contenu'],
  },
};

const VIEW_TITLES = {
  dashboard: 'Tableau de bord OralTrain',
  architecture: 'Architecture & Tests OpenFeign (16 Flux)',
};

let currentCrudSvc = 'users';
let editingItemId = null;
let crudRowsCache = [];

function updateAuthUi(labelText = null) {
  const pill = document.getElementById('auth-status');
  const btnToken = document.getElementById('btn-keycloak-token');
  if (keycloakAccessToken) {
    pill.className = 'auth-pill auth-on';
    pill.textContent = labelText || 'Connecté (JWT actif)';
    btnToken.textContent = '🔓 Déconnexion';
  } else {
    pill.className = 'auth-pill auth-off';
    pill.textContent = 'Non connecté (401)';
    btnToken.textContent = '🔑 Token Gateway';
  }
}

async function loginKeycloakUser() {
  const username = document.getElementById('login-user').value.trim() || 'baha';
  const password = document.getElementById('login-pass').value;
  await fetchKeycloakToken(
    new URLSearchParams({
      grant_type: 'password',
      client_id: 'gateway',
      client_secret: 'oraltrain-gateway-secret',
      username,
      password,
      scope: 'openid',
    }),
    `Connecté : ${username}`
  );
}

async function toggleKeycloakToken() {
  if (keycloakAccessToken) {
    keycloakAccessToken = null;
    updateAuthUi();
    addCommLog('KEYCLOAK', 'Session déconnectée (les appels renverront 401 Unauthorized).', false);
    return;
  }
  await fetchKeycloakToken(
    new URLSearchParams({
      grant_type: 'client_credentials',
      client_id: 'gateway',
      client_secret: 'oraltrain-gateway-secret',
    }),
    'Connecté : gateway (JWT)'
  );
}

async function fetchKeycloakToken(bodyParams, pillLabel) {
  const metaEl = document.getElementById('meta-info');
  const outEl = document.getElementById('json-output');
  try {
    const resp = await fetch(KEYCLOAK_TOKEN_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: bodyParams,
    });
    const data = await resp.json();
    if (!resp.ok || !data.access_token) {
      throw new Error(JSON.stringify(data));
    }
    keycloakAccessToken = data.access_token;
    updateAuthUi(pillLabel);
    metaEl.innerHTML = `<span class="ok">Token Keycloak récupéré</span> · ${pillLabel} (expire dans ${data.expires_in}s)`;
    outEl.textContent = JSON.stringify(data, null, 2);
    addCommLog('KEYCLOAK (OAuth2)', `${pillLabel} authentifié avec succès.`, false);
    await refreshDashboardKpis();
    if (currentView !== 'dashboard' && currentView !== 'architecture') {
      await loadCrudList();
    }
  } catch (err) {
    metaEl.innerHTML = '<span class="err">Erreur Keycloak</span>';
    outEl.textContent = String(err);
  }
}

function switchView(viewKey) {
  currentView = viewKey;
  document.querySelectorAll('.nav-item').forEach((b) => {
    b.classList.toggle('active', b.dataset.view === viewKey);
  });
  document.querySelectorAll('.view').forEach((v) => v.classList.remove('active'));

  if (viewKey === 'dashboard' || viewKey === 'architecture') {
    document.getElementById(`view-${viewKey}`).classList.add('active');
    document.getElementById('view-title').textContent = VIEW_TITLES[viewKey];
    if (viewKey === 'dashboard' && keycloakAccessToken) refreshDashboardKpis();
  } else {
    document.getElementById('view-crud').classList.add('active');
    const cfg = CRUD_CONFIG[viewKey];
    document.getElementById('view-title').textContent = cfg.label;
    document.getElementById('crud-section-title').textContent = cfg.label;
    document.getElementById('crud-section-sub').textContent =
      cfg.feignNote + (cfg.rabbitEvent ? ` · RabbitMQ : ${cfg.rabbitEvent}` : '');
    selectCrudService(viewKey);
  }
}

async function refreshDashboardKpis() {
  if (!keycloakAccessToken) return;
  const targets = [
    ['kpi-users', '/api/users'],
    ['kpi-subjects', '/api/subjects'],
    ['kpi-simulations', '/api/simulations'],
    ['kpi-feedbacks', '/api/feedbacks'],
    ['kpi-notifications', '/api/notifications'],
  ];
  for (const [elId, path] of targets) {
    try {
      const resp = await fetch(`${GATEWAY_URL}${path}`, {
        headers: { Accept: 'application/json', Authorization: `Bearer ${keycloakAccessToken}` },
      });
      if (resp.ok) {
        const list = await resp.json();
        const count = Array.isArray(list) ? list.length : '-';
        document.getElementById(elId).textContent = count;
        if (elId === 'kpi-notifications') {
          document.getElementById('notif-badge').textContent = count;
        }
      }
    } catch {}
  }
}

async function callApi(method, path, flowLabel, body = null) {
  const metaEl = document.getElementById('meta-info');
  const outEl = document.getElementById('json-output');
  const start = performance.now();

  metaEl.textContent = `Appel en cours : ${method} ${GATEWAY_URL}${path} ...`;

  try {
    const options = {
      method,
      headers: { Accept: 'application/json' },
    };
    if (keycloakAccessToken) {
      options.headers['Authorization'] = `Bearer ${keycloakAccessToken}`;
    }
    if (body !== null) {
      options.headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }

    const resp = await fetch(`${GATEWAY_URL}${path}`, options);
    const ms = Math.round(performance.now() - start);
    const text = await resp.text();
    let parsed;
    try {
      parsed = JSON.parse(text);
    } catch {
      parsed = text;
    }

    const statusClass = resp.ok ? 'ok' : 'err';
    metaEl.innerHTML = `<span class="${statusClass}">HTTP ${resp.status}</span> · ${flowLabel} · <code>${method} ${path}</code> (${ms} ms)`;
    outEl.textContent = typeof parsed === 'string' ? parsed : JSON.stringify(parsed, null, 2);
    if (resp.ok && method === 'GET' && flowLabel.includes('->')) {
      addCommLog(`OPENFEIGN (${flowLabel})`, `<code>${path}</code> → HTTP ${resp.status} (${ms} ms)`, false);
    }
    return { ok: resp.ok, status: resp.status, ms, data: parsed };
  } catch (err) {
    const ms = Math.round(performance.now() - start);
    metaEl.innerHTML = `<span class="err">ERREUR RÉSEAU</span> · ${flowLabel} (${ms} ms)`;
    outEl.textContent = String(err);
    return { ok: false, status: 0, ms, data: null };
  }
}

async function runAllTests() {
  const btn = document.getElementById('btn-run-all');
  const tbody = document.querySelector('#batch-table tbody');
  const summary = document.getElementById('batch-summary');

  btn.disabled = true;
  tbody.innerHTML = '';
  summary.textContent = 'Tests en cours...';

  let passed = 0;
  for (const t of ALL_TESTS) {
    const res = await callApi('GET', t.path, t.name);
    if (res.ok) passed++;

    const tr = document.createElement('tr');
    tr.innerHTML = `
      <td><a href="#" onclick="callApi('GET', '${t.path}', '${t.name}'); return false;">${t.name}</a></td>
      <td class="${res.ok ? 'ok' : 'err'}">${res.ok ? 'OK ' + res.status : 'ERR ' + res.status}</td>
      <td>${res.ms} ms</td>
    `;
    tbody.appendChild(tr);
  }

  summary.innerHTML = `<span class="${passed === ALL_TESTS.length ? 'ok' : 'err'}">${passed}/${ALL_TESTS.length} communications réussies</span>`;
  btn.disabled = false;
}

async function setUserPrenom(newPrenom) {
  const current = await callApi('GET', '/api/users/1', 'user-service (lecture)');
  if (!current.ok || !current.data) return;

  const payload = {
    keycloakId: current.data.keycloakId,
    nom: current.data.nom,
    prenom: newPrenom,
    email: current.data.email,
    statut: current.data.statut,
  };
  await callApi('PUT', '/api/users/1', `user-service -> prenom="${newPrenom}"`, payload);
}

function updateUserPrenom() {
  const val = document.getElementById('prenom-input').value.trim() || 'Sarra-DEMO-WEB';
  setUserPrenom(val);
}

function restoreUserPrenom() {
  document.getElementById('prenom-input').value = 'Sarra';
  setUserPrenom('Sarra');
}

function addCommLog(badge, text, isAsync = false) {
  const feed = document.getElementById('comm-feed');
  if (!feed) return;
  const item = document.createElement('div');
  item.className = `comm-item ${isAsync ? 'comm-async' : 'comm-sync'}`;
  const time = new Date().toLocaleTimeString('fr-FR');
  item.innerHTML = `<span class="comm-time">[${time}]</span> <strong>${badge}</strong> — ${text}`;
  feed.prepend(item);
}

function selectCrudService(svcKey) {
  currentCrudSvc = svcKey;
  editingItemId = null;
  renderCrudForm();
  loadCrudList();
}

function renderCrudForm(existingRow = null) {
  const cfg = CRUD_CONFIG[currentCrudSvc];
  const fieldsEl = document.getElementById('crud-fields');
  const titleEl = document.getElementById('crud-form-title');
  const submitBtn = document.getElementById('crud-submit-btn');
  const cancelBtn = document.getElementById('crud-cancel-btn');

  titleEl.textContent = existingRow ? `Modifier #${existingRow.id}` : 'Nouvel enregistrement';
  submitBtn.textContent = existingRow ? '💾 Enregistrer (PUT)' : '➕ Créer (POST)';
  cancelBtn.style.display = existingRow ? 'inline-flex' : 'none';

  fieldsEl.innerHTML = '';
  for (const f of cfg.fields) {
    const val = existingRow && existingRow[f.name] !== undefined && existingRow[f.name] !== null
      ? existingRow[f.name]
      : (typeof f.default === 'function' ? f.default() : f.default);
    const wrap = document.createElement('label');
    wrap.className = 'crud-field';
    wrap.innerHTML = `<span>${f.label}</span><input name="${f.name}" type="${f.type}" value="${String(val).replace(/"/g, '&quot;')}" required />`;
    fieldsEl.appendChild(wrap);
  }
}

function resetCrudForm() {
  editingItemId = null;
  renderCrudForm(null);
}

async function loadCrudList() {
  const cfg = CRUD_CONFIG[currentCrudSvc];
  const thead = document.getElementById('crud-thead');
  const tbody = document.getElementById('crud-tbody');

  thead.innerHTML = `<tr>${cfg.columns.map((c) => `<th>${c}</th>`).join('')}<th>Actions</th></tr>`;
  tbody.innerHTML = '<tr><td colspan="10">Chargement...</td></tr>';

  const res = await callApi('GET', cfg.endpoint, `CRUD LIST ${currentCrudSvc}`);
  if (!res.ok || !Array.isArray(res.data)) {
    tbody.innerHTML = `<tr><td colspan="10" class="err">HTTP ${res.status} — Connectez-vous avec Keycloak en haut à droite.</td></tr>`;
    return;
  }

  crudRowsCache = res.data;
  tbody.innerHTML = '';
  if (res.data.length === 0) {
    tbody.innerHTML = '<tr><td colspan="10">Aucun enregistrement.</td></tr>';
    return;
  }

  for (const row of res.data) {
    const tr = document.createElement('tr');
    const cells = cfg.columns.map((c) => `<td>${row[c] !== undefined && row[c] !== null ? String(row[c]) : '-'}</td>`).join('');
    tr.innerHTML = `${cells}<td class="crud-actions-cell">
      <button class="btn-mini btn-edit" onclick="startEditCrud('${row.id}')">✏️ Modifier</button>
      <button class="btn-mini btn-del" onclick="deleteCrudItem('${row.id}')">🗑️ Suppr.</button>
    </td>`;
    tbody.appendChild(tr);
  }
}

function startEditCrud(id) {
  const row = crudRowsCache.find((r) => String(r.id) === String(id));
  if (!row) return;
  editingItemId = id;
  renderCrudForm(row);
}

async function submitCrudForm(event) {
  event.preventDefault();
  const cfg = CRUD_CONFIG[currentCrudSvc];
  const formData = new FormData(event.target);
  const payload = {};
  for (const f of cfg.fields) {
    const raw = formData.get(f.name);
    payload[f.name] = f.type === 'number' ? Number(raw) : raw;
  }

  const isEdit = editingItemId !== null;
  const method = isEdit ? 'PUT' : 'POST';
  const path = isEdit ? `${cfg.endpoint}/${editingItemId}` : cfg.endpoint;

  const res = await callApi(method, path, `CRUD ${method} ${currentCrudSvc}`, payload);
  if (res.ok) {
    addCommLog(`SYNCHRONE (${method} ${path})`, `${cfg.label} · ${cfg.feignNote}`, false);
    if (!isEdit && cfg.rabbitEvent) {
      addCommLog('RABBITMQ (oral.events)', `Événement publié : <code>${cfg.rabbitEvent}</code>`, true);
      setTimeout(async () => {
        const notifRes = await callApi('GET', '/api/notifications', 'notification-service (RabbitMQ)');
        if (notifRes.ok && Array.isArray(notifRes.data) && notifRes.data.length > 0) {
          document.getElementById('notif-badge').textContent = notifRes.data.length;
          const last = notifRes.data[notifRes.data.length - 1];
          addCommLog(
            'NOTIFICATION REÇUE',
            `#${last.id} pour userId=${last.userId} : <strong>${last.titre}</strong> — ${last.contenu}`,
            true
          );
        }
        refreshDashboardKpis();
      }, 1200);
    }
    resetCrudForm();
    loadCrudList();
  }
}

async function deleteCrudItem(id) {
  const cfg = CRUD_CONFIG[currentCrudSvc];
  const res = await callApi('DELETE', `${cfg.endpoint}/${id}`, `CRUD DELETE ${currentCrudSvc}/${id}`);
  if (res.ok) {
    addCommLog(`SYNCHRONE (DELETE ${cfg.endpoint}/${id})`, `Élément #${id} supprimé.`, false);
    loadCrudList();
    refreshDashboardKpis();
  }
}

window.addEventListener('DOMContentLoaded', () => {
  updateAuthUi();
  switchView('dashboard');
});
