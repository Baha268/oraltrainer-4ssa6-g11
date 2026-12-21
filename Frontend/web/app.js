const GATEWAY_URL = 'http://localhost:8090';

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
