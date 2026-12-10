package com.example.data.remote.server

object LanWebPageHtml {
    fun buildHtml(): String = """
<!DOCTYPE html>
<html lang="pt-BR">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Smart Deck Beta 0.0.02 · Painel Web Fácil</title>
  <style>
    :root {
      --bg: #060b14;
      --surface: rgba(16, 25, 43, 0.94);
      --surface-2: rgba(24, 36, 60, 0.85);
      --border: rgba(148, 163, 184, 0.22);
      --text: #f8fafc;
      --muted: #94a3b8;
      --accent: #38bdf8;
      --success: #34d399;
      --warn: #fbbf24;
      --danger: #f87171;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
      background: radial-gradient(circle at 12% 10%, rgba(56, 189, 248, 0.16), transparent 42%),
                  radial-gradient(circle at 88% 85%, rgba(52, 211, 153, 0.12), transparent 40%),
                  var(--bg);
      color: var(--text);
      padding: 18px 16px 108px;
      min-height: 100vh;
    }
    .container { max-width: 1180px; margin: 0 auto; }
    .topbar {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 14px;
      padding: 18px 22px;
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 20px;
      margin-bottom: 14px;
    }
    .brand h1 { margin: 0; font-size: 22px; display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
    .beta-badge {
      font-size: 11.5px;
      padding: 3px 10px;
      border-radius: 999px;
      background: rgba(56, 189, 248, 0.2);
      color: var(--accent);
      border: 1px solid rgba(56, 189, 248, 0.45);
      font-weight: 700;
    }
    .brand p { margin: 5px 0 0; color: var(--muted); font-size: 13px; }
    .telemetry { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
    .pill {
      display: inline-flex; align-items: center; gap: 7px;
      padding: 7px 13px; border-radius: 999px;
      background: rgba(255, 255, 255, 0.06);
      border: 1px solid var(--border);
      font-size: 13px;
    }
    .dot { width: 9px; height: 9px; border-radius: 50%; background: var(--success); box-shadow: 0 0 8px var(--success); }

    .confirm-banner {
      display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between;
      gap: 12px; padding: 15px 20px; border-radius: 16px; margin-bottom: 16px;
      border: 1px solid rgba(52, 211, 153, 0.4); background: rgba(16, 185, 129, 0.12);
    }
    .confirm-banner.pending {
      border-color: rgba(251, 191, 36, 0.65); background: rgba(251, 191, 36, 0.14);
    }

    .tabs {
      display: flex; flex-wrap: wrap; gap: 8px;
      margin-bottom: 16px;
      background: var(--surface);
      padding: 8px;
      border-radius: 16px;
      border: 1px solid var(--border);
    }
    .tab-btn {
      flex: 1 1 180px;
      padding: 11px 14px;
      border-radius: 12px;
      border: 1px solid transparent;
      background: transparent;
      color: var(--muted);
      font-size: 14px;
      font-weight: 600;
      cursor: pointer;
      transition: all 0.15s;
    }
    .tab-btn:hover { background: rgba(255, 255, 255, 0.05); color: var(--text); }
    .tab-btn.active {
      background: rgba(56, 189, 248, 0.18);
      border-color: rgba(56, 189, 248, 0.45);
      color: var(--accent);
    }

    .tab-panel { display: none; }
    .tab-panel.active { display: block; }

    .card {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 18px;
      padding: 18px;
      margin-bottom: 16px;
    }
    .card h2 { margin: 0 0 6px; font-size: 16.5px; display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; }
    .sub { margin: 0 0 14px; color: var(--muted); font-size: 13px; line-height: 1.45; }

    .slides-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(330px, 1fr));
      gap: 14px;
    }
    .slide-card {
      border: 1px solid var(--border);
      border-radius: 16px;
      padding: 15px;
      background: rgba(11, 19, 34, 0.72);
      transition: border-color 0.2s;
    }
    .slide-card.enabled {
      border-color: rgba(56, 189, 248, 0.5);
      background: rgba(18, 32, 56, 0.85);
    }
    .slide-head {
      display: flex; align-items: center; justify-content: space-between; gap: 8px;
      padding-bottom: 10px; margin-bottom: 10px;
      border-bottom: 1px solid var(--border);
    }

    .grid-2 { display: grid; grid-template-columns: repeat(auto-fit, minmax(320px, 1fr)); gap: 16px; }
    .row-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }

    label.field-label {
      display: block; font-size: 12px; color: var(--muted);
      margin: 10px 0 6px; font-weight: 600;
    }
    select, input[type="text"], input[type="password"], input[type="number"], input[type="date"], input[type="time"] {
      width: 100%; padding: 10px 12px; border-radius: 10px;
      border: 1px solid var(--border); background: rgba(9, 15, 28, 0.9);
      color: var(--text); font-size: 13.5px; outline: none;
    }
    select:focus, input:focus { border-color: var(--accent); }

    .chip-row { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 6px; }
    .chip {
      padding: 6px 11px; border-radius: 999px;
      border: 1px solid var(--border);
      background: rgba(255, 255, 255, 0.04);
      color: var(--text); font-size: 12px; cursor: pointer;
      user-select: none;
    }
    .chip.active {
      border-color: var(--accent);
      background: rgba(56, 189, 248, 0.2);
      color: var(--accent);
      font-weight: 700;
    }

    .layout-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 10px; }
    .layout-card {
      padding: 13px; border-radius: 14px; border: 1px solid var(--border);
      background: rgba(255, 255, 255, 0.03); cursor: pointer; text-align: left;
      color: var(--text);
    }
    .layout-card.active {
      border-color: var(--accent); background: rgba(56, 189, 248, 0.16);
      box-shadow: 0 0 0 1px var(--accent);
    }
    .layout-card strong { display: block; font-size: 14px; margin-bottom: 3px; }
    .layout-card span { font-size: 12px; color: var(--muted); }

    .pos-grid {
      display: grid; grid-template-columns: repeat(4, 1fr); gap: 6px; margin-top: 6px;
    }
    .pos-btn {
      padding: 7px 6px; border-radius: 9px; border: 1px solid var(--border);
      background: rgba(255, 255, 255, 0.04); color: var(--text);
      font-size: 11.5px; cursor: pointer; text-align: center;
    }
    .pos-btn.active {
      border-color: var(--accent); background: rgba(56, 189, 248, 0.22);
      color: var(--accent); font-weight: 700;
    }

    .switch-row {
      display: flex; align-items: center; justify-content: space-between;
      padding: 10px 12px; border-radius: 11px;
      background: rgba(255, 255, 255, 0.03); margin-bottom: 7px; font-size: 13.5px;
    }
    .switch-row input[type="checkbox"] { width: 18px; height: 18px; accent-color: var(--accent); cursor: pointer; }

    .btn {
      border: none; border-radius: 10px; padding: 9px 14px;
      font-size: 13px; font-weight: 600; cursor: pointer;
      color: #031521; background: var(--accent);
    }
    .btn:hover { opacity: 0.92; }
    .btn-success { background: var(--success); color: #022014; }
    .btn-secondary { background: rgba(255, 255, 255, 0.09); color: var(--text); border: 1px solid var(--border); }
    .btn-danger { background: rgba(248, 113, 113, 0.16); color: var(--danger); border: 1px solid rgba(248, 113, 113, 0.3); }
    .btn-sm { padding: 6px 10px; font-size: 12px; border-radius: 8px; }

    .list-row {
      display: flex; justify-content: space-between; align-items: center; gap: 8px;
      padding: 9px 12px; border-radius: 11px;
      background: rgba(255, 255, 255, 0.03); border: 1px solid var(--border);
      margin-bottom: 7px; font-size: 13px;
    }
    .action-bar {
      position: fixed; left: 0; right: 0; bottom: 0;
      padding: 12px 20px; background: rgba(6, 11, 20, 0.95);
      backdrop-filter: blur(12px); border-top: 1px solid var(--border);
      display: flex; justify-content: center; align-items: center; gap: 12px; flex-wrap: wrap; z-index: 50;
    }
    .btn-save {
      padding: 12px 26px; font-size: 15px;
      background: linear-gradient(135deg, #38bdf8, #34d399);
      color: #03151e; box-shadow: 0 6px 24px rgba(56, 189, 248, 0.28);
    }
    #toast { font-size: 13.5px; color: var(--success); font-weight: 600; }
  </style>
</head>
<body>
  <div class="container">
    <div class="topbar">
      <div class="brand">
        <h1>Smart Deck <span class="beta-badge">Beta 0.0.02</span></h1>
        <p id="serverUrlLabel">Configuração 100% Web LAN · No celular não é possível alterar nada</p>
      </div>
      <div class="telemetry">
        <div class="pill"><span class="dot"></span><span id="liveClock">--:--</span></div>
        <div class="pill" id="liveWeatherPill">Clima 1 min: carregando...</div>
        <button class="btn btn-secondary btn-sm" onclick="refreshWeather()">Atualizar Clima</button>
      </div>
    </div>

    <div id="confirmBanner" class="confirm-banner pending">
      <div>
        <strong id="confirmBannerTitle">Confirme aqui para liberar a tela no celular</strong>
        <div style="font-size:12.5px; color:var(--muted); margin-top:3px;">
          Beta 0.0.02: as telas mudam sozinhas no celular de forma lenta e suave. Tudo é ajustado facilmente por estas 4 abas.
        </div>
      </div>
      <button class="btn btn-success" onclick="confirmSession()">Confirmar &amp; Abrir Painel</button>
    </div>

    <div class="tabs">
      <button class="tab-btn active" onclick="openTab('tabSlides', this)">1. Telas &amp; Rotação (5)</button>
      <button class="tab-btn" onclick="openTab('tabLook', this)">2. Visual, Brilho &amp; Bateria</button>
      <button class="tab-btn" onclick="openTab('tabWeatherCal', this)">3. Clima &amp; Calendário</button>
      <button class="tab-btn" onclick="openTab('tabAlexa', this)">4. Alexa &amp; Conta Amazon</button>
    </div>

    <!-- ABA 1: TELAS ROTATIVAS -->
    <div id="tabSlides" class="tab-panel active">
      <div class="card">
        <h2>
          Telas que passam automaticamente no celular
          <label style="display:flex;align-items:center;gap:8px;font-size:13.5px;font-weight:500;cursor:pointer;">
            <input type="checkbox" id="slideshowAutoRotate" style="width:18px;height:18px;accent-color:var(--accent);" />
            Trocar telas automaticamente (transição suave)
          </label>
        </h2>
        <p class="sub">
          Ative até <strong>5 telas</strong>. Escolha o conteúdo de cada tela, quanto tempo ela fica visível, o estilo do relógio e até 3 gadgets na posição desejada.
          Clique em <em>"Testar no celular"</em> para ver a tela na hora!
        </p>
        <div id="slidesContainer" class="slides-grid"></div>
      </div>
    </div>

    <!-- ABA 2: VISUAL E BATERIA -->
    <div id="tabLook" class="tab-panel">
      <div class="grid-2">
        <div class="card">
          <h2>Estilo Visual da Tela Inicial</h2>
          <p class="sub">Toque em um dos 4 layouts para mudar a aparência do painel.</p>
          <div id="layoutCardsGrid" class="layout-grid"></div>

          <label class="field-label">Cor de Destaque</label>
          <div id="accentPaletteChips" class="chip-row">
            <span class="chip" data-accent="cyan" onclick="selectAccent('cyan')">Ciano</span>
            <span class="chip" data-accent="emerald" onclick="selectAccent('emerald')">Esmeralda</span>
            <span class="chip" data-accent="amber" onclick="selectAccent('amber')">Âmbar</span>
            <span class="chip" data-accent="violet" onclick="selectAccent('violet')">Violeta</span>
            <span class="chip" data-accent="rose" onclick="selectAccent('rose')">Rosa</span>
          </div>

          <label class="field-label">Orientação do Aparelho</label>
          <select id="orientationMode"></select>
        </div>

        <div class="card">
          <h2>Energia, Brilho &amp; Tela Cheia</h2>
          <p class="sub">Ajustado para economizar o máximo de bateria enquanto fica ligado 24h.</p>

          <label class="field-label">Atualização do Clima</label>
          <select id="refreshIntervalMinutes">
            <option value="1">A cada 1 minuto (Recomendado)</option>
            <option value="5">A cada 5 minutos</option>
            <option value="15">A cada 15 minutos (Mais economia)</option>
            <option value="30">A cada 30 minutos</option>
          </select>

          <label class="field-label">Brilho da Tela (<span id="brightnessLabel">Automático</span>)</label>
          <input type="range" id="brightnessSlider" min="0" max="100" value="0" style="width:100%" oninput="updateBrightnessLabel()" />

          <div style="margin-top:12px;">
            <label class="switch-row"><span>Não desligar a tela do celular</span><input type="checkbox" id="keepScreenOn"></label>
            <label class="switch-row"><span>Tela cheia sem barras do Android</span><input type="checkbox" id="hideSystemBars"></label>
            <label class="switch-row"><span>Modo noturno automático à noite</span><input type="checkbox" id="autoNightMode"></label>
            <label class="switch-row"><span>Proteção anti burn-in OLED</span><input type="checkbox" id="burnInProtection"></label>
            <label class="switch-row"><span>Mostrar segundos no relógio (gasta mais bateria)</span><input type="checkbox" id="showSecondsInClock"></label>
          </div>
        </div>
      </div>
    </div>

    <!-- ABA 3: CLIMA & AGENDA -->
    <div id="tabWeatherCal" class="tab-panel">
      <div class="grid-2">
        <div class="card">
          <h2>Cidade &amp; Clima em Tempo Real</h2>
          <p class="sub">Internet obrigatória. A previsão é salva automaticamente no celular ao fechar o app.</p>
          <div id="weatherStatusBox" class="list-row" style="margin-bottom:10px;">Carregando clima...</div>

          <label class="field-label">Pesquisar e definir cidade</label>
          <div style="display:flex; gap:8px;">
            <input type="text" id="cityQuery" placeholder="Digite sua cidade (ex: São Paulo, Belo Horizonte)" />
            <button class="btn" onclick="searchCity()">Buscar</button>
          </div>
          <div id="citySearchResults" style="margin-top:8px;"></div>

          <label class="field-label">Cidades Favoritas</label>
          <div id="favoriteCitiesList"></div>
        </div>

        <div class="card">
          <h2>Compromissos do Calendário</h2>
          <p class="sub">Tudo que você adicionar aqui aparece na tela de Calendário e no gadget de próximos eventos.</p>
          <div style="display:grid; gap:8px; margin-bottom:14px; padding:12px; border-radius:12px; background:rgba(255,255,255,0.03); border:1px solid var(--border);">
            <input type="text" id="newEventTitle" placeholder="Nome do compromisso (ex: Reunião, Médico)" />
            <div class="row-2">
              <input type="date" id="newEventDate" />
              <input type="time" id="newEventTime" value="09:00" />
            </div>
            <button class="btn" onclick="addEvent()">+ Adicionar ao Calendário</button>
          </div>
          <div id="eventsList"></div>
        </div>
      </div>
    </div>

    <!-- ABA 4: ALEXA & CONTA AMAZON -->
    <div id="tabAlexa" class="tab-panel">
      <div class="grid-2">
        <div class="card">
          <h2>Conectar Conta Amazon &amp; Alexa</h2>
          <p class="sub">Informe o token Login with Amazon (LWA) para puxar automaticamente os dados da sua conta Amazon e o endpoint Smart Home.</p>
          <div id="amazonProfileBox" class="list-row" style="margin-bottom:12px;">Conta Amazon ainda não vinculada.</div>

          <label class="field-label">Token Amazon LWA (puxa nome e e-mail automaticamente)</label>
          <input type="password" id="alexaAccessToken" placeholder="Atza|... (deixe vazio para manter o atual)" />

          <label class="field-label">URL do Endpoint Alexa Smart Home</label>
          <input type="text" id="alexaApiBaseUrl" placeholder="https://seu-gateway-alexa.com/api/" />

          <label class="field-label">Amazon LWA Client ID (Opcional)</label>
          <input type="text" id="alexaClientId" placeholder="amzn1.application-oa2-client...." />

          <button class="btn" style="margin-top:12px; width:100%;" onclick="saveAlexaConfig()">Vincular Conta Amazon &amp; Atualizar Dispositivos</button>
        </div>

        <div class="card">
          <h2>Dispositivos Alexa Ativos</h2>
          <p class="sub">Controle seus dispositivos inteligentes direto por aqui e visualize o status na Tela 5 do celular.</p>
          <div id="alexaDevicesList"></div>
        </div>
      </div>
    </div>
  </div>

  <div class="action-bar">
    <button class="btn btn-success" onclick="confirmSession()">Confirmar Acesso</button>
    <button class="btn btn-save" onclick="sendChangesToPhone()">Salvar Tudo no Celular</button>
    <button class="btn btn-secondary" onclick="loadState()">Recarregar</button>
    <span id="toast">Pronto para configurar Beta 0.0.02.</span>
  </div>

  <script>
    let currentState = null;
    let selectedLayout = 'escura';
    let selectedAccent = 'cyan';

    function openTab(tabId, btnEl) {
      document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('active'));
      document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
      document.getElementById(tabId).classList.add('active');
      btnEl.classList.add('active');
    }

    function setToast(msg, isError) {
      const el = document.getElementById('toast');
      el.textContent = msg;
      el.style.color = isError ? 'var(--danger)' : 'var(--success)';
    }

    function updateBrightnessLabel() {
      const v = parseInt(document.getElementById('brightnessSlider').value, 10);
      document.getElementById('brightnessLabel').textContent = v <= 0 ? 'Automático' : v + '%';
    }

    async function confirmSession() {
      setToast('Confirmando acesso...', false);
      const res = await fetch('/api/confirm', { method: 'POST' });
      const out = await res.json();
      setToast(out.message || 'Painel liberado no celular!', !out.ok);
      loadState();
    }

    async function loadState() {
      try {
        const res = await fetch('/api/state', { cache: 'no-store' });
        const data = await res.json();
        currentState = data;
        renderState(data);
      } catch (e) {
        setToast('Erro ao comunicar com o celular: ' + e.message, true);
      }
    }

    function renderState(data) {
      document.getElementById('serverUrlLabel').textContent =
        'Conectado no celular · ' + (data.serverUrl || window.location.origin) + ' · ' + (data.appVersion || 'Beta 0.0.02');
      document.getElementById('liveClock').textContent =
        (data.clock?.timeHm || '--:--') + ' · ' + (data.clock?.fullDate || '');

      const banner = document.getElementById('confirmBanner');
      if (data.webSessionConfirmed) {
        banner.classList.remove('pending');
        document.getElementById('confirmBannerTitle').textContent = 'Sessão confirmada · Painel rodando suavemente no celular';
      } else {
        banner.classList.add('pending');
        document.getElementById('confirmBannerTitle').textContent = 'Clique em "Confirmar & Abrir Painel" para liberar a tela no celular';
      }

      const w = data.weather;
      if (w && w.cityName) {
        document.getElementById('liveWeatherPill').textContent =
          w.cityName + ' · ' + Math.round(w.currentTempC) + '°C (' + (w.condition || '') + ')';
        document.getElementById('weatherStatusBox').innerHTML =
          '<div><strong>' + w.cityName + '</strong> — ' + Math.round(w.currentTempC) + '°C · ' + (w.condition || '') +
          '<br><span style="color:var(--muted);font-size:12px;">Umidade ' + w.humidityPercent + '% · Vento ' +
          Math.round(w.windSpeedKmh) + ' km/h · Atualizado: ' + (w.updatedAtLabel || '--') + '</span></div>';
      }

      const s = data.settings;
      selectedLayout = s.dashboardLayout || 'escura';
      selectedAccent = s.accentPaletteId || 'cyan';
      renderLayoutCards(data.layoutOptions || []);
      renderAccentChips();

      const oriSel = document.getElementById('orientationMode');
      oriSel.innerHTML = '';
      (data.orientationOptions || []).forEach(opt => {
        const o = document.createElement('option');
        o.value = opt.id; o.textContent = opt.label;
        if (opt.id === s.orientationMode) o.selected = true;
        oriSel.appendChild(o);
      });

      document.getElementById('refreshIntervalMinutes').value = String(s.refreshIntervalMinutes || 1);
      document.getElementById('brightnessSlider').value = s.brightnessLevel < 0 ? 0 : Math.round(s.brightnessLevel * 100);
      updateBrightnessLabel();

      document.getElementById('slideshowAutoRotate').checked = !!s.slideshowAutoRotate;
      document.getElementById('showSecondsInClock').checked = !!s.showSecondsInClock;
      document.getElementById('keepScreenOn').checked = !!s.keepScreenOn;
      document.getElementById('hideSystemBars').checked = !!s.hideSystemBars;
      document.getElementById('autoNightMode').checked = !!s.autoNightMode;
      document.getElementById('burnInProtection').checked = !!s.burnInProtection;

      document.getElementById('alexaApiBaseUrl').value = s.alexaApiBaseUrl || '';
      document.getElementById('alexaClientId').value = s.alexaClientId || '';

      const pBox = document.getElementById('amazonProfileBox');
      if (s.amazonAccountName || s.amazonAccountEmail) {
        pBox.innerHTML = '<div><strong>Conta Amazon Conectada: ' + (s.amazonAccountName || 'Usuário') +
          '</strong><br><span style="color:var(--muted);font-size:12px;">' + (s.amazonAccountEmail || '') + '</span></div>';
      } else {
        pBox.textContent = s.hasAlexaToken ? 'Token salvo · Informe o Endpoint Smart Home para carregar dispositivos.' : 'Conta Amazon ainda não vinculada.';
      }

      renderSlides(data);
      renderCities(data.cities || []);
      renderEvents(data.events || []);
      renderAlexaDevices(data.alexaDevices || []);
    }

    function renderLayoutCards(options) {
      const descriptions = {
        clara: 'Visual claro, leve e bem iluminado para o dia.',
        escura: 'Fundo preto OLED com máxima economia de bateria.',
        moderna: 'Cartões translúcidos com brilho moderno em neon.',
        modificada: 'Visual personalizado adaptável ao seu estilo.'
      };
      const box = document.getElementById('layoutCardsGrid');
      box.innerHTML = '';
      options.forEach(opt => {
        const btn = document.createElement('button');
        btn.className = 'layout-card' + (opt.id === selectedLayout ? ' active' : '');
        btn.innerHTML = `<strong>${'$'}{opt.label}</strong><span>${'$'}{descriptions[opt.id] || ''}</span>`;
        btn.onclick = () => {
          selectedLayout = opt.id;
          renderLayoutCards(options);
        };
        box.appendChild(btn);
      });
    }

    function selectAccent(id) {
      selectedAccent = id;
      renderAccentChips();
    }

    function renderAccentChips() {
      document.querySelectorAll('#accentPaletteChips .chip').forEach(ch => {
        ch.classList.toggle('active', ch.getAttribute('data-accent') === selectedAccent);
      });
    }

    function renderSlides(data) {
      const box = document.getElementById('slidesContainer');
      box.innerHTML = '';
      const slides = (data.settings.slideConfigs || []).slice().sort((a, b) => a.slot - b.slot);
      currentState.settings.slideConfigs = slides;

      const screenTypes = data.slideScreenTypes || [];
      const clockStyles = data.clockStyles || [];
      const gadgetOptions = data.gadgetOptions || [];
      const durations = [15, 30, 60, 120, 300];

      slides.forEach((slide, idx) => {
        const card = document.createElement('div');
        card.className = 'slide-card' + (slide.enabled ? ' enabled' : '');

        const typeOpts = screenTypes.map(t => `<option value="${'$'}{t.id}" ${'$'}{t.id === slide.screenType ? 'selected' : ''}>${'$'}{t.label}</option>`).join('');
        const clockOpts = clockStyles.map(c => `<option value="${'$'}{c.id}" ${'$'}{c.id === slide.clockStyle ? 'selected' : ''}>${'$'}{c.label}</option>`).join('');

        const durChips = durations.map(sec => {
          const label = sec >= 60 ? (sec / 60) + 'm' : sec + 's';
          return `<span class="chip ${'$'}{slide.durationSeconds === sec ? 'active' : ''}" onclick="setSlideDuration(${'$'}{idx}, ${'$'}{sec})">${'$'}{label}</span>`;
        }).join('');

        const selectedCount = (slide.gadgetIds || []).length;
        const gadgetChips = gadgetOptions.map(g => {
          const checked = (slide.gadgetIds || []).includes(g.id);
          return `<span class="chip ${'$'}{checked ? 'active' : ''}" onclick="toggleSlideGadget(${'$'}{idx}, '${'$'}{g.id}')">${'$'}{checked ? '✓ ' : ''}${'$'}{g.label}</span>`;
        }).join('');

        const positions = [
          { id: 'top', label: '⬆ Topo' },
          { id: 'left', label: '⬅ Esq' },
          { id: 'right', label: '➡ Dir' },
          { id: 'bottom', label: '⬇ Baixo' }
        ];
        const posButtons = positions.map(p =>
          `<button type="button" class="pos-btn ${'$'}{slide.gadgetPosition === p.id ? 'active' : ''}" onclick="updateSlideField(${'$'}{idx}, 'gadgetPosition', '${'$'}{p.id}')">${'$'}{p.label}</button>`
        ).join('');

        const mediaBlock = slide.screenType === 'photo_gif' ? `
          <label class="field-label">Foto ou GIF desta tela</label>
          <input type="text" value="${'$'}{slide.mediaUrl || ''}" placeholder="Cole uma URL ou envie arquivo abaixo"
                 onchange="updateSlideField(${'$'}{idx}, 'mediaUrl', this.value)" />
          <div style="margin-top:8px;">
            <input type="file" accept="image/*,.gif" style="font-size:12px;" onchange="uploadSlideMedia(${'$'}{slide.slot}, ${'$'}{idx}, this)" />
          </div>
        ` : '';

        card.innerHTML = `
          <div class="slide-head">
            <div style="display:flex;align-items:center;gap:8px;">
              <strong>Tela ${'$'}{slide.slot}</strong>
              <button type="button" class="btn btn-secondary btn-sm" onclick="focusSlideOnPhone(${'$'}{slide.slot})">Ver no celular</button>
            </div>
            <label style="display:flex;align-items:center;gap:6px;font-size:13px;cursor:pointer;">
              <input type="checkbox" style="width:17px;height:17px;accent-color:var(--accent);" ${'$'}{slide.enabled ? 'checked' : ''} onchange="updateSlideField(${'$'}{idx}, 'enabled', this.checked)" />
              ${'$'}{slide.enabled ? 'Ativa' : 'Oculta'}
            </label>
          </div>

          <label class="field-label">O que exibir nesta tela</label>
          <select onchange="onSlideTypeChange(${'$'}{idx}, this.value)">${'$'}{typeOpts}</select>

          <label class="field-label">Tempo na tela (${'$'}{slide.durationSeconds} segundos)</label>
          <div class="chip-row">${'$'}{durChips}
            <input type="number" min="10" max="3600" value="${'$'}{slide.durationSeconds}" style="width:82px;padding:4px 8px;"
                   onchange="setSlideDuration(${'$'}{idx}, parseInt(this.value || '60', 10))" />
          </div>

          <label class="field-label">Estilo do Relógio</label>
          <select onchange="updateSlideField(${'$'}{idx}, 'clockStyle', this.value)">${'$'}{clockOpts}</select>

          <label class="field-label">Gadgets Extras (${'$'}{selectedCount}/3 escolhidos)</label>
          <div class="chip-row">${'$'}{gadgetChips}</div>

          <label class="field-label">Onde os gadgets ficam na tela</label>
          <div class="pos-grid">${'$'}{posButtons}</div>
          ${'$'}{mediaBlock}
        `;
        box.appendChild(card);
      });
    }

    function setSlideDuration(idx, seconds) {
      currentState.settings.slideConfigs[idx].durationSeconds = Math.max(10, Math.min(3600, seconds || 60));
      renderSlides(currentState);
    }

    function onSlideTypeChange(idx, value) {
      currentState.settings.slideConfigs[idx].screenType = value;
      renderSlides(currentState);
    }

    function updateSlideField(idx, field, value) {
      currentState.settings.slideConfigs[idx][field] = value;
      renderSlides(currentState);
    }

    function toggleSlideGadget(idx, gadgetId) {
      const list = currentState.settings.slideConfigs[idx].gadgetIds || [];
      const pos = list.indexOf(gadgetId);
      if (pos >= 0) {
        list.splice(pos, 1);
      } else {
        if (list.length >= 3) {
          setToast('Máximo de 3 gadgets por tela para manter o visual limpo.', true);
          return;
        }
        list.push(gadgetId);
      }
      currentState.settings.slideConfigs[idx].gadgetIds = list;
      renderSlides(currentState);
    }

    async function focusSlideOnPhone(slot) {
      setToast('Mostrando Tela ' + slot + ' no celular...', false);
      await fetch('/api/slide/focus', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ slot })
      });
      setToast('Tela ' + slot + ' em exibição no celular!', false);
    }

    function uploadSlideMedia(slot, idx, inputEl) {
      const file = inputEl.files && inputEl.files[0];
      if (!file) return;
      if (file.size > 5.5 * 1024 * 1024) {
        setToast('Arquivo acima de 5 MB. Escolha um menor.', true);
        return;
      }
      setToast('Enviando Foto/GIF para o celular...', false);
      const reader = new FileReader();
      reader.onload = async () => {
        const res = await fetch('/api/media/upload', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ slot: slot, fileName: file.name, dataBase64: reader.result })
        });
        const out = await res.json();
        if (out.ok) {
          currentState.settings.slideConfigs[idx].mediaUrl = out.mediaUrl;
          setToast(out.message || 'Mídia salva!', false);
          renderSlides(currentState);
        } else {
          setToast(out.error || 'Falha ao enviar mídia.', true);
        }
      };
      reader.readAsDataURL(file);
    }

    async function sendChangesToPhone() {
      if (!currentState) return;
      const bVal = parseInt(document.getElementById('brightnessSlider').value, 10);
      const payload = {
        activeScreen: 'dashboard',
        dashboardLayout: selectedLayout,
        accentPaletteId: selectedAccent,
        orientationMode: document.getElementById('orientationMode').value,
        refreshIntervalMinutes: parseInt(document.getElementById('refreshIntervalMinutes').value, 10),
        brightnessLevel: bVal <= 0 ? -1.0 : (Math.max(5, bVal) / 100.0),
        slideshowAutoRotate: document.getElementById('slideshowAutoRotate').checked,
        showSecondsInClock: document.getElementById('showSecondsInClock').checked,
        keepScreenOn: document.getElementById('keepScreenOn').checked,
        hideSystemBars: document.getElementById('hideSystemBars').checked,
        autoNightMode: document.getElementById('autoNightMode').checked,
        burnInProtection: document.getElementById('burnInProtection').checked,
        slideConfigs: currentState.settings.slideConfigs
      };

      setToast('Salvando configurações no celular...', false);
      try {
        const res = await fetch('/api/apply', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload)
        });
        const out = await res.json();
        setToast(out.message || 'Tudo salvo no celular!', !out.ok);
        loadState();
      } catch (e) {
        setToast('Erro ao salvar: ' + e.message, true);
      }
    }

    async function refreshWeather() {
      setToast('Atualizando previsão do tempo...', false);
      await fetch('/api/weather/refresh', { method: 'POST' });
      setTimeout(loadState, 1200);
    }

    async function searchCity() {
      const q = document.getElementById('cityQuery').value.trim();
      if (q.length < 2) return;
      const res = await fetch('/api/weather/search?q=' + encodeURIComponent(q));
      const list = await res.json();
      const box = document.getElementById('citySearchResults');
      box.innerHTML = '';
      list.forEach(c => {
        const row = document.createElement('div');
        row.className = 'list-row';
        row.innerHTML = `<span>${'$'}{c.name} (${'$'}{c.admin1 || ''}, ${'$'}{c.country || ''})</span>`;
        const btn = document.createElement('button');
        btn.className = 'btn btn-sm';
        btn.textContent = 'Selecionar';
        btn.onclick = async () => {
          await fetch('/api/weather/city', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(c)
          });
          box.innerHTML = '';
          setToast('Cidade atualizada no celular!', false);
          setTimeout(loadState, 1000);
        };
        row.appendChild(btn);
        box.appendChild(row);
      });
    }

    function renderCities(cities) {
      const box = document.getElementById('favoriteCitiesList');
      box.innerHTML = '';
      cities.forEach(c => {
        const row = document.createElement('div');
        row.className = 'list-row';
        row.innerHTML = `<span>${'$'}{c.name} ${'$'}{c.isSelected ? '★ Ativa' : ''}</span>`;
        const actions = document.createElement('div');
        actions.style.display = 'flex'; actions.style.gap = '6px';
        if (!c.isSelected) {
          const btn = document.createElement('button');
          btn.className = 'btn btn-secondary btn-sm';
          btn.textContent = 'Ativar';
          btn.onclick = async () => {
            await fetch('/api/weather/select', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ id: c.id }) });
            setTimeout(loadState, 800);
          };
          actions.appendChild(btn);
        }
        if (cities.length > 1) {
          const del = document.createElement('button');
          del.className = 'btn btn-danger btn-sm';
          del.textContent = 'Excluir';
          del.onclick = async () => {
            await fetch('/api/weather/delete', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ id: c.id }) });
            setTimeout(loadState, 600);
          };
          actions.appendChild(del);
        }
        row.appendChild(actions);
        box.appendChild(row);
      });
    }

    function renderEvents(events) {
      const box = document.getElementById('eventsList');
      box.innerHTML = events.length ? '' : '<p class="sub">Nenhum compromisso salvo.</p>';
      events.forEach(ev => {
        const row = document.createElement('div');
        row.className = 'list-row';
        row.innerHTML = `<div><strong>${'$'}{ev.title}</strong><br><span style="color:var(--muted);font-size:11.5px;">${'$'}{ev.dateLabel} · ${'$'}{ev.startTime}</span></div>`;
        const delBtn = document.createElement('button');
        delBtn.className = 'btn btn-danger btn-sm';
        delBtn.textContent = 'Excluir';
        delBtn.onclick = async () => {
          await fetch('/api/calendar/delete', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ id: ev.id }) });
          loadState();
        };
        row.appendChild(delBtn);
        box.appendChild(row);
      });
    }

    async function addEvent() {
      const title = document.getElementById('newEventTitle').value.trim();
      if (!title) return setToast('Informe o nome do compromisso.', true);
      await fetch('/api/calendar', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          title,
          date: document.getElementById('newEventDate').value,
          startTime: document.getElementById('newEventTime').value || '09:00'
        })
      });
      document.getElementById('newEventTitle').value = '';
      setToast('Evento salvo no calendário do celular!', false);
      loadState();
    }

    async function saveAlexaConfig() {
      const res = await fetch('/api/alexa', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          alexaApiBaseUrl: document.getElementById('alexaApiBaseUrl').value.trim(),
          alexaClientId: document.getElementById('alexaClientId').value.trim(),
          alexaAccessToken: document.getElementById('alexaAccessToken').value.trim()
        })
      });
      const out = await res.json();
      document.getElementById('alexaAccessToken').value = '';
      setToast(out.amazonName ? ('Conta Amazon vinculada: ' + out.amazonName) : 'Dados Alexa salvos no celular!', false);
      setTimeout(loadState, 800);
    }

    function renderAlexaDevices(devices) {
      const box = document.getElementById('alexaDevicesList');
      if (!devices.length) {
        box.innerHTML = '<p class="sub">Nenhum dispositivo Alexa listado. Vincule sua conta Amazon ao lado com a URL do endpoint Smart Home.</p>';
        return;
      }
      box.innerHTML = '';
      devices.forEach(dev => {
        const row = document.createElement('div');
        row.className = 'list-row';
        row.innerHTML = `<div><strong>${'$'}{dev.name}</strong><br><span style="color:var(--muted);font-size:11.5px;">${'$'}{dev.room} · ${'$'}{dev.isOn ? 'LIGADO' : 'DESLIGADO'}</span></div>`;
        if (dev.supportsPowerControl) {
          const btn = document.createElement('button');
          btn.className = dev.isOn ? 'btn btn-success btn-sm' : 'btn btn-secondary btn-sm';
          btn.textContent = dev.isOn ? 'Desligar' : 'Ligar';
          btn.onclick = async () => {
            await fetch('/api/alexa/toggle', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ id: dev.id }) });
            setTimeout(loadState, 600);
          };
          row.appendChild(btn);
        }
        box.appendChild(row);
      });
    }

    loadState();
    setInterval(() => {
      fetch('/api/state', { cache: 'no-store' })
        .then(r => r.json())
        .then(d => {
          document.getElementById('liveClock').textContent =
            (d.clock?.timeHm || '--:--') + ' · ' + (d.clock?.fullDate || '');
        }).catch(() => {});
    }, 5000);
  </script>
</body>
</html>
""".trimIndent()
}
