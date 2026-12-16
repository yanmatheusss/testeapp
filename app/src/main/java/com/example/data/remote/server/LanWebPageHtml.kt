package com.example.data.remote.server

object LanWebPageHtml {
    fun buildHtml(): String = """
<!DOCTYPE html>
<html lang="pt-BR">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Smart Deck Beta 1.5.1 · Painel Web</title>
  <style>
    :root {
      --bg: #070b14;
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
      background: radial-gradient(circle at 12% 10%, rgba(56, 189, 248, 0.14), transparent 42%),
                  radial-gradient(circle at 88% 85%, rgba(52, 211, 153, 0.10), transparent 40%),
                  var(--bg);
      color: var(--text);
      padding: 14px 12px 98px;
      min-height: 100vh;
    }
    .container { max-width: 1080px; margin: 0 auto; }
    .topbar {
      display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center;
      gap: 12px; padding: 16px 18px;
      background: var(--surface); border: 1px solid var(--border);
      border-radius: 18px; margin-bottom: 14px;
    }
    .brand h1 { margin: 0; font-size: 20px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
    .beta-badge {
      font-size: 11px; padding: 3px 9px; border-radius: 999px;
      background: rgba(56, 189, 248, 0.2); color: var(--accent);
      border: 1px solid rgba(56, 189, 248, 0.45); font-weight: 700;
    }
    .brand p { margin: 4px 0 0; color: var(--muted); font-size: 13px; }
    .telemetry { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
    .pill {
      display: inline-flex; align-items: center; gap: 6px;
      padding: 6px 12px; border-radius: 999px;
      background: rgba(255, 255, 255, 0.06); border: 1px solid var(--border); font-size: 13px;
    }
    .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--success); box-shadow: 0 0 8px var(--success); }

    .tabs {
      display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px;
      margin-bottom: 14px; background: var(--surface); padding: 7px;
      border-radius: 16px; border: 1px solid var(--border);
    }
    .tab-btn {
      padding: 11px 12px; border-radius: 11px; border: 1px solid transparent;
      background: transparent; color: var(--muted); font-size: 14px; font-weight: 600;
      cursor: pointer; transition: all 0.15s; min-height: 44px; text-align: center;
    }
    .tab-btn:hover { background: rgba(255, 255, 255, 0.05); color: var(--text); }
    .tab-btn.active {
      background: rgba(56, 189, 248, 0.18); border-color: rgba(56, 189, 248, 0.45); color: var(--accent);
    }
    .tab-panel { display: none; }
    .tab-panel.active { display: block; }

    .card {
      background: var(--surface); border: 1px solid var(--border);
      border-radius: 18px; padding: 16px; margin-bottom: 14px;
    }
    .card h2 {
      margin: 0 0 6px; font-size: 16px; display: flex;
      justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px;
    }
    .sub { margin: 0 0 12px; color: var(--muted); font-size: 13px; line-height: 1.45; }

    .slides-grid {
      display: grid; grid-template-columns: repeat(auto-fit, minmax(305px, 1fr)); gap: 12px;
    }
    .slide-card {
      border: 1px solid var(--border); border-radius: 15px; padding: 14px;
      background: rgba(11, 19, 34, 0.72);
    }
    .slide-card.enabled { border-color: rgba(56, 189, 248, 0.48); }
    .slide-head {
      display: flex; justify-content: space-between; align-items: center;
      margin-bottom: 10px; gap: 8px;
    }
    .grid-2 { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; }
    .grid-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
    .row { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }

    label { display: block; font-size: 12.5px; color: var(--muted); margin-bottom: 5px; margin-top: 9px; }
    input[type="text"], input[type="number"], input[type="date"], select, textarea {
      width: 100%; background: var(--surface-2); color: var(--text);
      border: 1px solid var(--border); border-radius: 10px; padding: 10px 11px;
      font-size: 14px; outline: none; font-family: inherit;
    }
    textarea { min-height: 76px; resize: vertical; }
    input:focus, select:focus, textarea:focus { border-color: var(--accent); }

    .toggle {
      display: flex; align-items: center; justify-content: space-between; gap: 12px;
      padding: 10px 12px; background: rgba(255,255,255,0.03);
      border: 1px solid var(--border); border-radius: 12px; margin-top: 8px;
      font-size: 14px; cursor: pointer;
    }
    input[type="checkbox"] { width: 18px; height: 18px; accent-color: var(--accent); cursor: pointer; }

    .segmented {
      display: inline-flex; border-radius: 10px; overflow: hidden;
      border: 1px solid var(--border); background: rgba(255,255,255,0.04);
    }
    .seg-btn {
      border: none; background: transparent; color: var(--muted);
      padding: 7px 12px; font-size: 12.5px; font-weight: 700; cursor: pointer;
    }
    .seg-btn.active {
      background: rgba(56, 189, 248, 0.24); color: var(--accent);
    }
    .time-box {
      padding: 10px 11px; border-radius: 12px;
      background: rgba(255,255,255,0.03); border: 1px solid var(--border);
    }
    .time-box-head {
      display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 7px;
    }
    .time-box-head label { margin: 0; font-weight: 600; color: var(--text); }
    .time-controls {
      display: flex; gap: 6px; align-items: center; flex-wrap: wrap;
    }
    .time-controls select { flex: 1; min-width: 64px; padding: 8px 9px; }

    .chips { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 6px; }
    .chip {
      padding: 7px 11px; border-radius: 999px; border: 1px solid var(--border);
      background: rgba(255,255,255,0.04); font-size: 12.5px; cursor: pointer; user-select: none;
    }
    .chip.selected {
      background: rgba(56, 189, 248, 0.22); border-color: var(--accent);
      color: var(--accent); font-weight: 600;
    }

    .btn {
      padding: 10px 14px; border-radius: 10px; border: 1px solid var(--border);
      background: rgba(56, 189, 248, 0.16); color: var(--accent);
      font-weight: 600; cursor: pointer; font-size: 13.5px; min-height: 42px;
    }
    .btn:hover { background: rgba(56, 189, 248, 0.28); }
    .btn-sm { padding: 7px 11px; font-size: 12px; min-height: 36px; }
    .btn-success { background: rgba(52, 211, 153, 0.18); color: var(--success); border-color: rgba(52, 211, 153, 0.45); }
    .btn-warn { background: rgba(251, 191, 36, 0.18); color: var(--warn); border-color: rgba(251, 191, 36, 0.45); }
    .btn-danger { background: rgba(248, 113, 113, 0.16); color: var(--danger); border-color: rgba(248, 113, 113, 0.35); }

    .thumbs-row { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 8px; }
    .thumb-item {
      position: relative; width: 68px; height: 50px; border-radius: 8px;
      overflow: hidden; border: 1px solid var(--border); background: #000;
    }
    .thumb-item img { width: 100%; height: 100%; object-fit: cover; }
    .thumb-del {
      position: absolute; top: 2px; right: 2px; width: 20px; height: 20px; border-radius: 50%;
      border: none; background: rgba(220, 38, 38, 0.9); color: #fff; font-size: 12px; cursor: pointer;
    }

    .color-row { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; margin-top: 8px; }
    .color-box {
      display: flex; align-items: center; gap: 6px; padding: 6px 10px;
      border-radius: 10px; background: rgba(255,255,255,0.04); border: 1px solid var(--border);
    }
    input[type="color"] {
      width: 36px; height: 32px; border: none; border-radius: 8px;
      background: transparent; cursor: pointer; padding: 0;
    }

    .list-item {
      display: flex; justify-content: space-between; align-items: center; gap: 10px;
      padding: 10px 12px; border-radius: 12px;
      background: rgba(255,255,255,0.03); border: 1px solid var(--border); margin-top: 8px;
    }
    .news-preview-item {
      display: flex; gap: 10px; align-items: flex-start;
      padding: 10px; border-radius: 12px;
      background: rgba(255,255,255,0.03); border: 1px solid var(--border); margin-top: 8px;
    }
    .news-preview-img {
      width: 72px; height: 54px; border-radius: 8px; object-fit: cover; flex-shrink: 0; background: #111827;
    }

    .save-bar {
      position: fixed; left: 0; right: 0; bottom: 0; z-index: 40;
      padding: 12px 16px; background: rgba(7, 11, 20, 0.94);
      backdrop-filter: blur(12px); border-top: 1px solid var(--border);
      display: flex; justify-content: center; align-items: center; gap: 12px;
    }
    .btn-primary {
      background: linear-gradient(135deg, #38bdf8, #0284c7); color: #05111d;
      border: none; padding: 12px 28px; border-radius: 12px;
      font-size: 15px; font-weight: 700; cursor: pointer; min-height: 46px;
    }
    .toast { font-size: 13px; color: var(--success); font-weight: 600; }

    @media (max-width: 720px) {
      .tabs { grid-template-columns: 1fr; }
      .grid-2, .grid-3 { grid-template-columns: 1fr; }
      .save-bar { flex-direction: column; gap: 8px; }
      .btn-primary { width: 100%; }
    }
  </style>
</head>
<body>
  <div class="container">
    <div class="topbar">
      <div class="brand">
        <h1>Smart Deck <span class="beta-badge">Beta 1.5.1</span></h1>
        <p id="serverUrlLabel">Painel simples para configurar seu Smart Display pela rede local</p>
      </div>
      <div class="telemetry">
        <div class="pill"><span class="dot"></span><span id="clockPill">--:--</span></div>
        <div class="pill" id="weatherPill">Clima: --°C</div>
        <div class="pill" id="touchLockPill" style="display:none;color:var(--warn);">Cadeado Ativo (5 toques)</div>
        <div class="pill" id="sleepStatusPill" style="display:none;color:var(--warn);">Modo Dormir Ativo</div>
      </div>
    </div>

    <div class="tabs">
      <button class="tab-btn active" onclick="switchTab('telas', this)">1. Telas &amp; Gadgets</button>
      <button class="tab-btn" onclick="switchTab('aparencia', this)">2. Hora, Dormir &amp; Cores</button>
      <button class="tab-btn" onclick="switchTab('dados', this)">3. Clima, Notícias &amp; Agenda</button>
    </div>

    <!-- ABA 1: TELAS & GADGETS -->
    <div id="tab-telas" class="tab-panel active">
      <div class="card">
        <h2>
          <span>Suas Telas Rotativas (até 6)</span>
          <div class="row" style="gap:8px;">
            <div class="segmented" title="Formato da Hora no Painel">
              <button type="button" class="seg-btn" id="globalFmt24Top" onclick="setGlobalHourFormat(true)">24h</button>
              <button type="button" class="seg-btn" id="globalFmt12Top" onclick="setGlobalHourFormat(false)">12h (AM/PM)</button>
            </div>
            <label class="toggle" style="margin:0; padding:6px 12px;">
              <span style="margin-right:8px;">Alternar telas sozinho</span>
              <input type="checkbox" id="slideshowAutoRotate" />
            </label>
          </div>
        </h2>
        <p class="sub">
          Ative apenas as telas que desejar. A tela principal entra primeiro e os <b>Gadgets Extras</b> (como <i>Hora / Relógio</i> e <i>Animação do Tempo</i>) surgem suavemente em seguida. Escolha <b>24h</b> ou <b>12h</b> (exibe <i>"AM"</i> ou <i>"PM"</i>).
        </p>
        <div id="slidesContainer" class="slides-grid"></div>
      </div>
    </div>

    <!-- ABA 2: FORMATO DA HORA, CORES & MODO DORMIR -->
    <div id="tab-aparencia" class="tab-panel">
      <div class="card">
        <h2>Formato da Hora</h2>
        <p class="sub">
          Alterne o painel entre <b>24 horas</b> e <b>12 horas</b> (com rótulos padrão <i>"AM"</i> e <i>"PM"</i>).
        </p>
        <div class="time-box">
          <div class="time-box-head">
            <label>Formato da Hora no Celular</label>
            <div class="segmented">
              <button type="button" class="seg-btn" id="globalFmt24Tab" onclick="setGlobalHourFormat(true)">24h</button>
              <button type="button" class="seg-btn" id="globalFmt12Tab" onclick="setGlobalHourFormat(false)">12h (AM/PM)</button>
            </div>
          </div>
          <p class="sub" id="hourFormatPreview" style="margin:0;">Exemplo agora: 14:30 (modo 24h)</p>
        </div>
      </div>

      <div class="card">
        <h2>Estilo Visual &amp; Cores em Movimento</h2>
        <p class="sub">Escolha um tema pronto ou ative <b>Cores em Movimento</b> para criar um fundo vivo animado com as cores que você escolher.</p>
        <div class="grid-3">
          <div>
            <label>Modo de Tela / Aparência</label>
            <select id="dashboardLayout" onchange="toggleAppearancePanels()"></select>
          </div>
          <div>
            <label>Orientação da Tela</label>
            <select id="orientationMode"></select>
          </div>
          <div>
            <label>Tela Exibida no Celular</label>
            <select id="activeScreen"></select>
          </div>
        </div>

        <div id="dynamicColorsCard" style="display:none; margin-top:14px; padding:12px; border-radius:14px; background:rgba(56,189,248,0.08); border:1px solid rgba(56,189,248,0.28);">
          <strong style="font-size:14px;">Cores em Movimento Personalizadas</strong>
          <p class="sub" style="margin-top:4px; margin-bottom:8px;">Escolha de 2 a 4 cores para se moverem suavemente atrás do painel, ou clique em uma paleta pronta:</p>
          <div class="color-row">
            <div class="color-box"><span>Cor 1</span><input type="color" id="dynColor0" value="#0EA5E9" /></div>
            <div class="color-box"><span>Cor 2</span><input type="color" id="dynColor1" value="#7C3AED" /></div>
            <div class="color-box"><span>Cor 3</span><input type="color" id="dynColor2" value="#EC4899" /></div>
            <div class="color-box"><span>Cor 4 (opcional)</span><input type="color" id="dynColor3" value="#0F172A" /></div>
            <div style="min-width:150px;">
              <label style="margin-top:0;">Velocidade</label>
              <select id="dynamicBgSpeed">
                <option value="lenta">Lenta (Relaxante)</option>
                <option value="suave">Suave (Padrão)</option>
                <option value="vibrante">Vibrante</option>
              </select>
            </div>
          </div>
          <div class="chips" style="margin-top:10px;">
            <span class="chip" onclick="applyDynamicPreset(['#0EA5E9','#7C3AED','#EC4899','#0F172A'])">Aurora Neon</span>
            <span class="chip" onclick="applyDynamicPreset(['#F97316','#E11D48','#7C3AED','#1E1B4B'])">Pôr do Sol</span>
            <span class="chip" onclick="applyDynamicPreset(['#10B981','#0EA5E9','#064E3B','#0F172A'])">Oceano Esmeralda</span>
            <span class="chip" onclick="applyDynamicPreset(['#38BDF8','#FDE047','#FB7185','#F8FAFC'])">Dia Vibrante</span>
          </div>
        </div>

        <div id="wallpaperGlassCard" style="display:none; margin-top:14px; padding:12px; border-radius:14px; background:rgba(148,163,184,0.08); border:1px solid rgba(203,213,225,0.28);">
          <strong style="font-size:14px;">Modo Vidro (Estilo iPhone) · Foto Personalizada</strong>
          <p class="sub" style="margin-top:4px; margin-bottom:8px;">Envie uma foto de fundo. O Smart Deck extrai automaticamente a cor dominante e adapta textos e ícones para contraste ideal.</p>
          <div class="row" style="align-items:center;">
            <input type="file" id="wallpaperFileInput" accept="image/*" onchange="uploadWallpaperPhoto(this.files)" style="flex:1; min-width:220px;" />
            <button type="button" class="btn btn-sm btn-danger" onclick="clearWallpaperPhoto()">Remover Foto</button>
          </div>
          <div id="wallpaperPreviewInfo" class="row" style="margin-top:8px; align-items:center;"></div>
        </div>

        <div class="grid-3" style="margin-top:10px;">
          <label class="toggle"><span>Mostrar segundos no relógio</span><input type="checkbox" id="showSecondsInClock" /></label>
          <label class="toggle"><span>Manter tela sempre acesa (24h)</span><input type="checkbox" id="keepScreenOn" /></label>
          <label class="toggle"><span>Tela cheia (ocultar barras)</span><input type="checkbox" id="hideSystemBars" /></label>
        </div>
        <div class="grid-2" style="margin-top:8px;">
          <label class="toggle">
            <span>Remover barra translúcida do fundo de todas as telas</span>
            <input type="checkbox" id="hideAllCardBackdrops" onchange="syncSlideBackdropLock()" />
          </label>
          <label class="toggle">
            <span>Cadeado da barra superior (exige 5 toques na tela para abrir)</span>
            <input type="checkbox" id="touchLockEnabled" />
          </label>
        </div>
        <div style="margin-top:8px;">
          <label class="toggle">
            <span>Proteção anti-burn-in OLED (deslocamento sutil automático a cada ~2,5 min)</span>
            <input type="checkbox" id="burnInProtection" />
          </label>
        </div>
      </div>

      <div class="card">
        <h2>
          <span>Modo Dormir Noturno</span>
          <button class="btn btn-warn" id="btnToggleSleepNow" onclick="toggleSleepNow()">Ativar Modo Dormir Agora</button>
        </h2>
        <p class="sub">
          Reduz automaticamente o brilho e adapta todos os gadgets (incluindo Satélite, Clima e Pôr do Sol) para tons escuros suaves sem brilho incômodo à noite.
        </p>
        <label class="toggle">
          <span>Ativar automaticamente no horário programado</span>
          <input type="checkbox" id="sleepScheduleEnabled" />
        </label>
        <div class="grid-3" style="margin-top:10px;">
          <div id="pickerSleepStart"></div>
          <div id="pickerSleepEnd"></div>
          <div class="time-box">
            <div class="time-box-head">
              <label>Brilho noturno (<span id="sleepBrightnessLabel">2%</span>)</label>
            </div>
            <input type="range" id="sleepBrightness" min="1" max="25" value="2" style="width:100%; margin-top:10px;" oninput="document.getElementById('sleepBrightnessLabel').textContent=this.value+'%'" />
          </div>
        </div>
      </div>

      <div class="card">
        <h2>
          <span>Modo Automático de Iluminação <span class="beta-badge">Modo Teste</span></span>
        </h2>
        <p class="sub">
          Usa o sensor de luz do aparelho para ajustar o tema claro/escuro e brilho conforme o ambiente. Pode ficar ativado sempre: durante o <b>Modo Dormir Noturno</b> ele fica em pausa e retoma automaticamente ao fim do horário programado.
        </p>
        <label class="toggle">
          <span>Deixar ajuste automático de luz ambiente ativo (pausa no Modo Dormir)</span>
          <input type="checkbox" id="autoAmbientLightingTest" />
        </label>
        <p class="sub" id="autoAmbientNote" style="margin:6px 0 0;"></p>
      </div>

      <div class="card">
        <h2>Alertas Sonoros Suaves &amp; Economia Inteligente de Energia</h2>
        <p class="sub">
          Sons opcionais curtos para alertas severos da Defesa Civil ou lembretes da agenda (automaticamente silenciados durante o Modo Dormir), além de economia inteligente quando estiver fora do carregador.
        </p>
        <div class="grid-3">
          <label class="toggle"><span>Sons suaves ativos</span><input type="checkbox" id="alertSoundsEnabled" /></label>
          <label class="toggle"><span>Som Defesa Civil</span><input type="checkbox" id="civilDefenseSoundEnabled" /></label>
          <label class="toggle"><span>Som Agenda</span><input type="checkbox" id="calendarSoundEnabled" /></label>
        </div>
        <div class="grid-2" style="margin-top:8px;">
          <label class="toggle">
            <span>Economizar energia se bateria baixa fora do carregador</span>
            <input type="checkbox" id="batterySaverEnabled" />
          </label>
          <div class="time-box">
            <div class="time-box-head">
              <label>Limite para reduzir satélite/notícias</label>
              <span id="batteryThresholdLabel" style="font-weight:700; color:var(--accent);">20%</span>
            </div>
            <input type="range" id="batterySaverThresholdPercent" min="5" max="50" value="20" style="width:100%;" oninput="document.getElementById('batteryThresholdLabel').textContent=this.value+'%'" />
          </div>
        </div>
      </div>

      <div class="card">
        <h2>
          <span>Perfis por Horário &amp; Dia da Semana</span>
          <button type="button" class="btn btn-sm" onclick="addTimeProfile()">+ Novo Perfil</button>
        </h2>
        <p class="sub">
          Alterne automaticamente aparência e quais telas rotacionam em dias úteis, fins de semana ou madrugadas.
        </p>
        <label class="toggle">
          <span>Ativar troca automática por perfis</span>
          <input type="checkbox" id="profilesEnabled" />
        </label>
        <div id="profilesContainer" style="margin-top:10px;"></div>
      </div>

      <div class="card">
        <h2>
          <span>Hospedagem Remota <span class="beta-badge">Modo Teste</span></span>
          <span id="remoteStatusBadge" class="pill" style="font-size:12px;">Desativado</span>
        </h2>
        <p class="sub">
          A rede local (LAN) continua sendo o acesso principal mais rápido (com QR Code na tela de IP). Ao ativar o modo teste remoto, o aparelho abre um túnel HTTPS com token e PIN opcional anti-bloqueio (5 tentativas erradas bloqueiam por 5 min).
        </p>
        <div class="grid-2">
          <label class="toggle">
            <span>Ativar acesso remoto fora da LAN (Teste)</span>
            <input type="checkbox" id="remoteHostingTestEnabled" />
          </label>
          <label class="toggle">
            <span>Tentar abrir porta automática via UPnP no roteador</span>
            <input type="checkbox" id="remoteUpnpEnabled" />
          </label>
        </div>
        <div style="margin-top:8px;">
          <label style="margin-top:0;">PIN Numérico Remoto (opcional, 4 a 8 dígitos — protege contra acesso indevido)</label>
          <input type="text" id="remotePinCode" maxlength="8" placeholder="Deixe vazio para não exigir PIN ou digite ex.: 1234" />
        </div>
        <div id="remoteDetailsBox" style="margin-top:10px; padding:12px; border-radius:12px; background:rgba(255,255,255,0.03); border:1px solid var(--border); display:none;">
          <div class="grid-2">
            <div><label style="margin-top:0;">Tópico Seguro</label><input type="text" id="remoteTopicVal" readonly /></div>
            <div><label style="margin-top:0;">Token de Acesso</label><input type="text" id="remoteTokenVal" readonly /></div>
          </div>
          <div class="row" style="margin-top:10px;">
            <button type="button" class="btn btn-sm" onclick="openRemoteClient()">Abrir Painel Remoto</button>
            <button type="button" class="btn btn-sm btn-warn" onclick="regenerateRemoteCreds()">Gerar Novo Token</button>
          </div>
          <p class="sub" id="remoteUrlsNote" style="margin:8px 0 0;"></p>
        </div>
      </div>

      <div class="card">
        <h2>Backup &amp; Restauração (JSON)</h2>
        <p class="sub">
          Exporte um arquivo único com suas 6 telas, cidades, chaves API, perfis e horários, ou restaure um backup salvo caso troque de aparelho.
        </p>
        <div class="row" style="align-items:center;">
          <button type="button" class="btn btn-success" onclick="exportBackupJson()">Exportar Backup (.json)</button>
          <label class="btn" style="margin:0; display:inline-flex; align-items:center; gap:6px; cursor:pointer;">
            <span>Importar Backup (.json)</span>
            <input type="file" id="backupRestoreInput" accept=".json,application/json" style="display:none;" onchange="importBackupJson(this.files)" />
          </label>
        </div>
      </div>
    </div>

    <!-- ABA 3: CLIMA, NOTÍCIAS & AGENDA -->
    <div id="tab-dados" class="tab-panel">
      <div class="card">
        <h2>Clima</h2>
        <p class="sub">Busque sua cidade ou informe coordenadas exatas para o clima, índices do tempo diários, tendência térmica, avisos da Defesa Civil / INMET, satélite infravermelho ao vivo (minuto a minuto) e API Windy.</p>
        <div class="row">
          <input type="text" id="citySearchInput" placeholder="Buscar cidade (ex.: São Paulo, Curitiba, Belo Horizonte)..." style="flex:1; min-width:220px;" />
          <button class="btn" onclick="searchCities()">Buscar Cidade</button>
          <button class="btn btn-success" onclick="refreshWeatherNow()">Atualizar Clima Agora</button>
        </div>
        <div id="citySearchResults"></div>
        <label>Cidades Salvas</label>
        <div id="savedCitiesList"></div>

        <div style="margin-top:14px; padding:12px; border-radius:14px; background:rgba(56,189,248,0.06); border:1px solid var(--border);">
          <strong style="font-size:14px;">Local Exato do Satélite &amp; Clima (Latitude / Longitude)</strong>
          <p class="sub" style="margin:4px 0 8px;">O pino pulsante do satélite infravermelho e a previsão Windy apontam exatamente para esta posição:</p>
          <div class="grid-3">
            <div><label style="margin-top:0;">Nome do Local</label><input type="text" id="coordLabel" placeholder="Ex.: Minha Casa" /></div>
            <div><label style="margin-top:0;">Latitude</label><input type="text" id="coordLat" placeholder="Ex.: -23.5505" /></div>
            <div><label style="margin-top:0;">Longitude</label><input type="text" id="coordLon" placeholder="Ex.: -46.6333" /></div>
          </div>
          <div style="margin-top:10px;">
            <button type="button" class="btn btn-sm" onclick="saveExactCoords()">Aplicar Coordenada Exata</button>
          </div>
        </div>

        <div style="margin-top:14px; padding:12px; border-radius:14px; background:rgba(148,163,184,0.08); border:1px solid rgba(203,213,225,0.28);">
          <div class="row" style="justify-content:space-between; align-items:center;">
            <strong style="font-size:14px;">Satélite Infravermelho Ao Vivo (Somente visualização · Atualiza minuto a minuto)</strong>
            <button type="button" class="btn btn-sm" onclick="refreshSatelliteNow()">Atualizar Satélite Agora</button>
          </div>
          <p class="sub" id="satelliteStatusLine" style="margin:4px 0 8px;">Imagens reais GOES-East / Global IR no padrão Infra (nuvens colorizadas + mapa cinza com cidades), animando com os horários reais em tela fixa.</p>
          <div class="grid-2">
            <div>
              <label style="margin-top:0;">Modo do Satélite</label>
              <select id="satelliteMapStyle">
                <option value="infra">Satélite Infra (Nuvens Colorizadas)</option>
                <option value="ir_mono">Nuvens IR (Escala Cinza)</option>
              </select>
            </div>
            <div>
              <label style="margin-top:0;">Zoom do Mapa</label>
              <select id="satelliteZoomLevel">
                <option value="4">Zoom 4x (País / Região)</option>
                <option value="5">Zoom 5x (Macrorregião)</option>
                <option value="6">Zoom 6x (Estado)</option>
                <option value="7">Zoom 7x (Padrão)</option>
                <option value="8">Zoom 8x (Região Metropolitana)</option>
                <option value="9">Zoom 9x (Cidade &amp; Entorno)</option>
                <option value="10">Zoom 10x (Cidade Local)</option>
                <option value="11">Zoom 11x (Cidade Detalhada)</option>
                <option value="12">Zoom 12x (Bairros &amp; Avenidas)</option>
                <option value="13">Zoom 13x (Ruas &amp; Local Exato)</option>
              </select>
            </div>
          </div>
        </div>

        <div style="margin-top:14px; padding:12px; border-radius:14px; background:rgba(251,191,36,0.07); border:1px solid rgba(251,191,36,0.28);">
          <div class="row" style="justify-content:space-between; align-items:center;">
            <strong style="font-size:14px;">API Windy (Point Forecast v2 - Opcional)</strong>
            <span id="windyStatusBadge" class="pill" style="font-size:11.5px; padding:3px 9px;">Sem chave configurada</span>
          </div>
          <p class="sub" style="margin:4px 0 8px;">Cole sua chave gratuita de <b>Point Forecast</b> da conta Windy para enriquecer vento, rajadas, nuvens e pressão.</p>
          <div class="grid-2">
            <div>
              <label style="margin-top:0;">Chave da API Windy</label>
              <input type="text" id="windyApiKey" placeholder="Cole aqui sua Point Forecast API Key..." />
            </div>
            <div>
              <label style="margin-top:0;">Modelo Meteorológico Windy</label>
              <select id="windyModel">
                <option value="gfs">GFS (Global / Brasil - Recomendado)</option>
                <option value="icon">ICON (Global)</option>
                <option value="iconEu">ICON-EU (Europa)</option>
                <option value="arome">AROME (França)</option>
                <option value="namConus">NAM CONUS (EUA)</option>
              </select>
            </div>
          </div>
        </div>
      </div>

      <div class="card">
        <h2>Notícias Locais (Bloco com 5 Manchetes, Fotos e Resumo)</h2>
        <p class="sub">Informe sua cidade, estado ou assunto (ou deixe vazio para usar a cidade do clima). As 5 notícias rodam continuamente com foto e resumo.</p>
        <div class="row">
          <input type="text" id="newsRegionQuery" placeholder="Ex.: Curitiba, Rio de Janeiro, Tecnologia (vazio = cidade do clima)" style="flex:1; min-width:220px;" />
          <button class="btn" onclick="refreshNewsNow()">Buscar Notícias Agora</button>
        </div>
        <div id="newsArticlesPreview" style="margin-top:8px;"></div>
      </div>

      <div class="card">
        <h2>Compromissos do Calendário</h2>
        <div class="grid-3">
          <div><label>Título</label><input type="text" id="eventTitle" placeholder="Ex.: Consulta, Reunião..." /></div>
          <div><label>Data</label><input type="date" id="eventDate" /></div>
          <div id="pickerEventTime"></div>
        </div>
        <div style="margin-top:10px;">
          <button class="btn" onclick="addCalendarEvent()">+ Adicionar Evento no Celular</button>
        </div>
        <div id="eventsList" style="margin-top:8px;"></div>
      </div>
    </div>
  </div>

  <div class="save-bar">
    <button class="btn-primary" onclick="saveAllToPhone()">Salvar Tudo no Celular</button>
    <span class="toast" id="saveStatus"></span>
  </div>

  <script>
    let appState = null;
    let globalUse24h = true;

    const timePickers = {
      sleepStart: { containerId: 'pickerSleepStart', label: 'Início (Hora de dormir)', hm24: '23:00', use24h: true },
      sleepEnd: { containerId: 'pickerSleepEnd', label: 'Fim (Hora de acordar)', hm24: '06:30', use24h: true },
      eventTime: { containerId: 'pickerEventTime', label: 'Horário do Evento', hm24: '09:00', use24h: true }
    };

    function pad2(n) {
      return String(n).padStart(2, '0');
    }

    function parseHm24(hm) {
      const parts = String(hm || '00:00').split(':');
      const h = Math.max(0, Math.min(23, parseInt(parts[0], 10) || 0));
      const m = Math.max(0, Math.min(59, parseInt(parts[1], 10) || 0));
      return { h, m };
    }

    function periodFromH24(h24) {
      return h24 < 12 ? 'AM' : 'PM';
    }

    function h12AndPeriodToH24(h12, period) {
      const clean12 = ((h12 - 1) % 12) + 1;
      if (period === 'PM') {
        return clean12 === 12 ? 12 : (clean12 + 12);
      }
      return clean12 === 12 ? 0 : clean12;
    }

    function renderTimePicker(key) {
      const cfg = timePickers[key];
      const host = document.getElementById(cfg.containerId);
      if (!host) return;
      const { h, m } = parseHm24(cfg.hm24);

      let minuteOpts = '';
      for (let mm = 0; mm < 60; mm++) {
        minuteOpts += '<option value="' + pad2(mm) + '"' + (mm === m ? ' selected' : '') + '>' + pad2(mm) + 'm</option>';
      }

      let hourHtml = '';
      let periodHtml = '';
      if (cfg.use24h) {
        let hourOpts = '';
        for (let hh = 0; hh < 24; hh++) {
          hourOpts += '<option value="' + hh + '"' + (hh === h ? ' selected' : '') + '>' + pad2(hh) + 'h</option>';
        }
        hourHtml = '<select onchange="onTimePickerChange(\'' + key + '\')" id="tp_h_' + key + '">' + hourOpts + '</select>';
      } else {
        const curPeriod = periodFromH24(h);
        const h12 = (h % 12 === 0) ? 12 : (h % 12);
        const allowedHours = [12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11];
        let hourOpts = '';
        allowedHours.forEach(hh => {
          hourOpts += '<option value="' + hh + '"' + (hh === h12 ? ' selected' : '') + '>' + pad2(hh) + '</option>';
        });
        hourHtml = '<select onchange="onTimePickerChange(\'' + key + '\')" id="tp_h_' + key + '">' + hourOpts + '</select>';
        periodHtml =
          '<select onchange="onTimePickerPeriodChange(\'' + key + '\')" id="tp_p_' + key + '" style="min-width:86px;">' +
            '<option value="AM"' + (curPeriod === 'AM' ? ' selected' : '') + '>AM</option>' +
            '<option value="PM"' + (curPeriod === 'PM' ? ' selected' : '') + '>PM</option>' +
          '</select>';
      }

      host.innerHTML =
        '<div class="time-box">' +
          '<div class="time-box-head">' +
            '<label>' + escapeHtml(cfg.label) + '</label>' +
            '<div class="segmented">' +
              '<button type="button" class="seg-btn ' + (cfg.use24h ? 'active' : '') + '" onclick="setPickerFormat(\'' + key + '\', true)">24h</button>' +
              '<button type="button" class="seg-btn ' + (!cfg.use24h ? 'active' : '') + '" onclick="setPickerFormat(\'' + key + '\', false)">12h</button>' +
            '</div>' +
          '</div>' +
          '<div class="time-controls">' +
            hourHtml +
            '<span style="color:var(--muted);font-weight:700;">:</span>' +
            '<select onchange="onTimePickerChange(\'' + key + '\')" id="tp_m_' + key + '">' + minuteOpts + '</select>' +
            periodHtml +
          '</div>' +
        '</div>';
    }

    function setPickerFormat(key, use24) {
      timePickers[key].use24h = !!use24;
      renderTimePicker(key);
    }

    function onTimePickerPeriodChange(key) {
      const cfg = timePickers[key];
      const pEl = document.getElementById('tp_p_' + key);
      const mEl = document.getElementById('tp_m_' + key);
      const hEl = document.getElementById('tp_h_' + key);
      if (!pEl || !mEl || !hEl) return;
      const newH24 = h12AndPeriodToH24(parseInt(hEl.value, 10) || 12, pEl.value);
      cfg.hm24 = pad2(newH24) + ':' + mEl.value;
      renderTimePicker(key);
    }

    function onTimePickerChange(key) {
      const cfg = timePickers[key];
      const hEl = document.getElementById('tp_h_' + key);
      const mEl = document.getElementById('tp_m_' + key);
      if (!hEl || !mEl) return;
      let h24 = parseInt(hEl.value, 10) || 0;
      if (!cfg.use24h) {
        const pEl = document.getElementById('tp_p_' + key);
        h24 = h12AndPeriodToH24(h24, pEl ? pEl.value : 'AM');
      }
      cfg.hm24 = pad2(h24) + ':' + mEl.value;
    }

    function setGlobalHourFormat(use24) {
      globalUse24h = !!use24;
      Object.keys(timePickers).forEach(k => {
        timePickers[k].use24h = globalUse24h;
        renderTimePicker(k);
      });
      updateGlobalHourFormatUi();
      if (appState && appState.settings) {
        renderSlides(appState.settings.slideConfigs || []);
      }
    }

    function updateGlobalHourFormatUi() {
      const b24Top = document.getElementById('globalFmt24Top');
      const b12Top = document.getElementById('globalFmt12Top');
      const b24Tab = document.getElementById('globalFmt24Tab');
      const b12Tab = document.getElementById('globalFmt12Tab');
      if (b24Top) b24Top.classList.toggle('active', globalUse24h);
      if (b12Top) b12Top.classList.toggle('active', !globalUse24h);
      if (b24Tab) b24Tab.classList.toggle('active', globalUse24h);
      if (b12Tab) b12Tab.classList.toggle('active', !globalUse24h);

      const preview = document.getElementById('hourFormatPreview');
      if (preview) {
        preview.textContent = globalUse24h
          ? 'Exemplo agora: 14:30 e 21:15 (formato 24 horas)'
          : 'Exemplo agora: 02:30 PM e 09:15 PM (formato 12 horas)';
      }
    }

    function switchTab(name, btn) {
      document.querySelectorAll('.tab-panel').forEach(p => p.classList.remove('active'));
      document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
      document.getElementById('tab-' + name).classList.add('active');
      if (btn) btn.classList.add('active');
    }

    function escapeHtml(s) {
      return String(s || '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
    }

    function optionsHtml(list, selectedId) {
      return (list || []).map(item =>
        '<option value="' + item.id + '" ' + (item.id === selectedId ? 'selected' : '') + '>' + escapeHtml(item.label) + '</option>'
      ).join('');
    }

    function toggleAppearancePanels() {
      const val = document.getElementById('dashboardLayout').value;
      document.getElementById('dynamicColorsCard').style.display = (val === 'cores_dinamicas') ? 'block' : 'none';
      const wpCard = document.getElementById('wallpaperGlassCard');
      if (wpCard) wpCard.style.display = (val === 'vidro_iphone') ? 'block' : 'none';
    }

    function syncSlideBackdropLock() {
      const globalLocked = !!document.getElementById('hideAllCardBackdrops').checked;
      document.querySelectorAll('.slide-hide-backdrop').forEach(el => {
        el.disabled = globalLocked;
        if (globalLocked) el.checked = true;
      });
      document.querySelectorAll('.slide-backdrop-note').forEach(el => {
        el.textContent = globalLocked ? ' (Bloqueado pela opção global)' : '';
      });
    }

    function applyDynamicPreset(colors) {
      for (let i = 0; i < 4; i++) {
        const el = document.getElementById('dynColor' + i);
        if (el && colors[i]) el.value = colors[i];
      }
    }

    async function loadState() {
      const res = await fetch('/api/state');
      appState = await res.json();
      renderAll();
    }

    function renderAll() {
      const s = appState.settings;
      globalUse24h = s.use24HourFormat !== false;

      document.getElementById('serverUrlLabel').textContent = 'Conectado ao celular via ' + appState.serverUrl;
      const clockPeriod = (appState.clock && appState.clock.periodLabel) ? (' ' + appState.clock.periodLabel) : '';
      document.getElementById('clockPill').textContent = appState.clock
        ? (appState.clock.timeHm + clockPeriod + ' · ' + appState.clock.fullDate)
        : '--:--';
      document.getElementById('weatherPill').textContent = appState.weather
        ? ('Clima: ' + Math.round(appState.weather.currentTempC) + '°C · ' + appState.weather.cityName + (appState.weather.civilDefenseAlertTitle ? ' · Defesa Civil Ativa' : ''))
        : 'Clima: carregando...';

      const sleepPill = document.getElementById('sleepStatusPill');
      const btnSleep = document.getElementById('btnToggleSleepNow');
      if (appState.sleepModeActiveNow) {
        sleepPill.style.display = 'inline-flex';
        btnSleep.textContent = s.sleepModeManualActive ? 'Desativar Modo Dormir Manual' : 'Modo Dormir Ativo (Horário)';
      } else {
        sleepPill.style.display = 'none';
        btnSleep.textContent = 'Ativar Modo Dormir Agora';
      }

      const lockPill = document.getElementById('touchLockPill');
      if (lockPill) lockPill.style.display = s.touchLockEnabled ? 'inline-flex' : 'none';

      document.getElementById('slideshowAutoRotate').checked = !!s.slideshowAutoRotate;
      document.getElementById('activeScreen').innerHTML = optionsHtml(appState.screenOptions, s.activeScreenRoute);
      document.getElementById('dashboardLayout').innerHTML = optionsHtml(appState.layoutOptions, s.dashboardLayout);
      document.getElementById('orientationMode').innerHTML = optionsHtml(appState.orientationOptions, s.orientationMode);

      const dyn = s.dynamicBgColors || ['#0EA5E9', '#7C3AED', '#EC4899'];
      for (let i = 0; i < 4; i++) {
        const el = document.getElementById('dynColor' + i);
        if (el && dyn[i]) el.value = dyn[i];
      }
      document.getElementById('dynamicBgSpeed').value = s.dynamicBgSpeed || 'suave';
      toggleAppearancePanels();

      const wpInfo = document.getElementById('wallpaperPreviewInfo');
      if (wpInfo) {
        if (s.wallpaperUrl) {
          wpInfo.innerHTML =
            '<img src="' + escapeHtml(s.wallpaperUrl) + '" style="width:54px;height:54px;object-fit:cover;border-radius:10px;border:1px solid var(--border);" />' +
            '<span style="display:inline-block;width:18px;height:18px;border-radius:50%;background:' + escapeHtml(s.wallpaperDominantHex || '#38BDF8') + ';border:1px solid #fff;"></span>' +
            '<span style="font-size:12.5px;color:var(--muted);">Cor extraída: <b>' + escapeHtml(s.wallpaperDominantHex || '#38BDF8') + '</b> · Contraste ' + (s.wallpaperIsLight ? 'Claro' : 'Escuro') + '</span>';
        } else {
          wpInfo.innerHTML = '<span style="font-size:12.5px;color:var(--muted);">Nenhuma foto aplicada ainda.</span>';
        }
      }

      document.getElementById('showSecondsInClock').checked = !!s.showSecondsInClock;
      document.getElementById('keepScreenOn').checked = !!s.keepScreenOn;
      document.getElementById('hideSystemBars').checked = !!s.hideSystemBars;
      document.getElementById('hideAllCardBackdrops').checked = !!s.hideAllCardBackdrops;
      document.getElementById('touchLockEnabled').checked = !!s.touchLockEnabled;
      document.getElementById('burnInProtection').checked = s.burnInProtection !== false;

      document.getElementById('sleepScheduleEnabled').checked = !!s.sleepScheduleEnabled;
      timePickers.sleepStart.hm24 = s.sleepStartTime || '23:00';
      timePickers.sleepEnd.hm24 = s.sleepEndTime || '06:30';
      Object.keys(timePickers).forEach(k => {
        timePickers[k].use24h = globalUse24h;
        renderTimePicker(k);
      });
      updateGlobalHourFormatUi();

      const pct = Math.round((s.sleepBrightness || 0.02) * 100);
      document.getElementById('sleepBrightness').value = pct;
      document.getElementById('sleepBrightnessLabel').textContent = pct + '%';

      const ambCheck = document.getElementById('autoAmbientLightingTest');
      const ambNote = document.getElementById('autoAmbientNote');
      if (ambCheck) {
        const sleepBlocked = !!appState.sleepModeActiveNow || !!s.sleepModeManualActive;
        ambCheck.disabled = false;
        ambCheck.checked = !!s.autoAmbientLightingTest;
        if (ambNote) {
          ambNote.textContent = sleepBlocked
            ? (s.autoAmbientLightingTest ? 'Ativo na preferência · Pausado automaticamente enquanto o Modo Dormir Noturno está ativo (retoma ao fim).' : 'Modo Dormir ativo no momento. Se você ativar agora, começará a funcionar assim que o Modo Dormir terminar.')
            : (s.autoAmbientLightingTest ? 'Funcionando agora via sensor de luz ambiente.' : 'Desativado. Ative para acompanhar a iluminação do ambiente.');
        }
      }

      document.getElementById('alertSoundsEnabled').checked = s.alertSoundsEnabled !== false;
      document.getElementById('civilDefenseSoundEnabled').checked = s.civilDefenseSoundEnabled !== false;
      document.getElementById('calendarSoundEnabled').checked = s.calendarSoundEnabled !== false;
      document.getElementById('batterySaverEnabled').checked = s.batterySaverEnabled !== false;
      const batThresh = s.batterySaverThresholdPercent || 20;
      document.getElementById('batterySaverThresholdPercent').value = batThresh;
      document.getElementById('batteryThresholdLabel').textContent = batThresh + '%';

      document.getElementById('profilesEnabled').checked = !!s.profilesEnabled;
      renderProfiles(s.timeProfiles || []);

      const rCheck = document.getElementById('remoteHostingTestEnabled');
      const rUpnp = document.getElementById('remoteUpnpEnabled');
      const rPin = document.getElementById('remotePinCode');
      const rBadge = document.getElementById('remoteStatusBadge');
      const rBox = document.getElementById('remoteDetailsBox');
      if (rCheck) rCheck.checked = !!s.remoteHostingTestEnabled;
      if (rUpnp) rUpnp.checked = !!s.remoteUpnpEnabled;
      if (rPin) rPin.value = s.remotePinCode || '';
      if (rBadge && appState.remote) {
        rBadge.textContent = appState.remote.statusText || (s.remoteHostingTestEnabled ? 'Iniciando...' : 'Desativado');
      }
      if (rBox) {
        rBox.style.display = s.remoteHostingTestEnabled ? 'block' : 'none';
        document.getElementById('remoteTopicVal').value = s.remoteRelayTopic || '';
        document.getElementById('remoteTokenVal').value = s.remoteAccessToken || '';
        const notes = [];
        if (appState.remote && appState.remote.publicUrl) notes.push('UPnP Público: ' + appState.remote.publicUrl);
        if (appState.remote && appState.remote.relayUrl) notes.push('Relay: ' + appState.remote.relayUrl);
        if (appState.remote && appState.remote.pinProtected) notes.push('Protegido por PIN');
        document.getElementById('remoteUrlsNote').textContent = notes.join(' · ') || 'Salve para iniciar o túnel remoto.';
      }

      document.getElementById('newsRegionQuery').value = s.newsRegionQuery || '';

      document.getElementById('windyApiKey').value = s.windyApiKey || '';
      document.getElementById('windyModel').value = s.windyModel || 'gfs';
      document.getElementById('satelliteZoomLevel').value = String(s.satelliteZoomLevel || 7);
      if (appState.satelliteMapStyles) {
        document.getElementById('satelliteMapStyle').innerHTML = optionsHtml(appState.satelliteMapStyles, s.satelliteMapStyle || 'infra');
      } else {
        document.getElementById('satelliteMapStyle').value = s.satelliteMapStyle || 'infra';
      }

      const activeCity = (appState.cities || []).find(c => c.isSelected);
      if (activeCity) {
        document.getElementById('coordLabel').value = activeCity.name || '';
        document.getElementById('coordLat').value = activeCity.latitude != null ? String(activeCity.latitude) : '';
        document.getElementById('coordLon').value = activeCity.longitude != null ? String(activeCity.longitude) : '';
      }

      const windyBadge = document.getElementById('windyStatusBadge');
      if (windyBadge) {
        windyBadge.textContent = appState.windyStatus || (s.windyApiKey ? 'Chave salva · aguardando atualização' : 'Opcional (sem chave)');
      }
      const satLine = document.getElementById('satelliteStatusLine');
      if (satLine && appState.satellite) {
        const cloudInfo = appState.satellite.currentCloudCoverPercent != null ? (' · ' + appState.satellite.currentCloudCoverPercent + '% nuvens') : '';
        const prod = appState.satellite.productId ? (' · ' + appState.satellite.productId) : '';
        satLine.textContent = 'Satélite Infra ativo em ' + appState.satellite.cityName + prod + cloudInfo + ' (' + appState.satellite.frameCount + ' quadros animados · atualizado ' + appState.satellite.updatedAtLabel + ')';
      }

      renderSlides(s.slideConfigs || []);
      renderCities();
      renderNews();
      renderEvents();
    }

    function renderSlides(slides) {
      const container = document.getElementById('slidesContainer');
      container.innerHTML = slides.map(slide => {
        const type = slide.screenType;
        const showClockField = (type === 'clock_weather' || type === 'clock_only');
        const hasAnyHourReadout = showClockField || type === 'weather_only' || type === 'weather_indices' || type === 'calendar' || type === 'news_local' || type === 'photo_gif' || type === 'text_reminder' || type === 'solar_live' || type === 'satellite_live' || type === 'civil_defense' || (slide.gadgetIds || []).includes('clock_mini') || (slide.gadgetIds || []).includes('hourly_mini') || (slide.gadgetIds || []).includes('sun_uv') || (slide.gadgetIds || []).includes('calendar_upcoming');
        const showWeatherField = (type === 'clock_weather' || type === 'weather_only' || type === 'solar_live' || type === 'satellite_live' || type === 'civil_defense');
        const showPhotoField = (type === 'photo_gif');
        const showTextField = (type === 'text_reminder');

        const allowedGadgets = (appState.gadgetOptions || []).filter(g => !g.civilDefenseOnly || type === 'civil_defense');
        const gadgetChips = allowedGadgets.map(g => {
          const sel = (slide.gadgetIds || []).includes(g.id) ? 'selected' : '';
          const badge = g.civilDefenseOnly ? ' ★' : '';
          return '<span class="chip ' + sel + '" onclick="toggleSlideGadget(' + slide.slot + ', \'' + g.id + '\')">' + escapeHtml(g.label + badge) + '</span>';
        }).join('');

        const mediaUrls = slide.mediaUrls || (slide.mediaUrl ? [slide.mediaUrl] : []);
        const thumbsHtml = mediaUrls.map((u, mIdx) => {
          const fname = u.split('/').pop();
          const src = u.startsWith('/') ? ('/media/' + encodeURIComponent(fname)) : u;
          return '<div class="thumb-item"><img src="' + escapeHtml(src) + '" /><button class="thumb-del" title="Remover" onclick="removeSlideMedia(' + slide.slot + ', ' + mIdx + ')">×</button></div>';
        }).join('');

        const slotTitle = 'Tela ' + slide.slot;

        return '<div class="slide-card ' + (slide.enabled ? 'enabled' : '') + '">' +
          '<div class="slide-head">' +
            '<strong>' + slotTitle + '</strong>' +
            '<div class="row" style="gap:6px;">' +
              '<button class="btn btn-sm" onclick="focusSlide(' + slide.slot + ')">Mostrar Agora</button>' +
              '<label class="row" style="margin:0; gap:4px; cursor:pointer;">' +
                '<input type="checkbox" data-slot="' + slide.slot + '" class="slide-enabled" ' + (slide.enabled ? 'checked' : '') + ' />' +
                '<span style="font-size:12.5px;">Ativa</span>' +
              '</label>' +
            '</div>' +
          '</div>' +
          '<div class="grid-2">' +
            '<div>' +
              '<label>Conteúdo Principal</label>' +
              '<select class="slide-type" data-slot="' + slide.slot + '" onchange="onSlideTypeChanged(' + slide.slot + ', this.value)">' + optionsHtml(appState.slideScreenTypes, type) + '</select>' +
            '</div>' +
            '<div>' +
              '<label>Tempo na Tela (seg)</label>' +
              '<input type="number" class="slide-duration" data-slot="' + slide.slot + '" min="10" max="3600" value="' + (slide.durationSeconds || 60) + '" />' +
            '</div>' +
          '</div>' +
          '<div class="grid-2">' +
            '<div>' +
              '<label>Animação de Transição</label>' +
              '<select class="slide-transition" data-slot="' + slide.slot + '">' + optionsHtml(appState.transitionStyles, slide.transitionStyle || 'smooth_slide') + '</select>' +
            '</div>' +
            '<div>' +
              '<label>Posição dos Gadgets Extras</label>' +
              '<select class="slide-gpos" data-slot="' + slide.slot + '">' + optionsHtml(appState.gadgetPositions, slide.gadgetPosition) + '</select>' +
            '</div>' +
          '</div>' +
          (hasAnyHourReadout ? (
            '<div class="time-box-head" style="margin-top:10px; padding:8px 10px; border-radius:10px; background:rgba(255,255,255,0.03); border:1px solid var(--border);">' +
              '<span style="font-size:12.5px; color:var(--muted);">Formato da Hora nesta tela</span>' +
              '<div class="segmented">' +
                '<button type="button" class="seg-btn ' + (globalUse24h ? 'active' : '') + '" onclick="setGlobalHourFormat(true)">24h</button>' +
                '<button type="button" class="seg-btn ' + (!globalUse24h ? 'active' : '') + '" onclick="setGlobalHourFormat(false)">12h</button>' +
              '</div>' +
            '</div>'
          ) : '') +
          (showClockField ? (
            '<div><label>Modelo do Relógio</label><select class="slide-clock" data-slot="' + slide.slot + '">' + optionsHtml(appState.clockStyles, slide.clockStyle) + '</select></div>'
          ) : '') +
          (showWeatherField ? (
            '<label class="toggle" style="margin-top:8px;"><span>Clima / Satélite Animado</span><input type="checkbox" class="slide-weather-anim" data-slot="' + slide.slot + '" ' + (slide.weatherAnimated !== false ? 'checked' : '') + ' /></label>'
          ) : '') +
          '<label class="toggle" style="margin-top:8px;"><span>Remover barra translúcida do fundo<span class="slide-backdrop-note" style="color:var(--warn);font-size:11.5px;"></span></span><input type="checkbox" class="slide-hide-backdrop" data-slot="' + slide.slot + '" ' + (slide.hideCardBackdrop ? 'checked' : '') + ' /></label>' +
          (showPhotoField ? (
            '<div style="margin-top:10px; padding:10px; border-radius:12px; background:rgba(255,255,255,0.03); border:1px solid var(--border);">' +
              '<label style="margin-top:0;">Enquadramento da Foto</label>' +
              '<select class="slide-imgfit" data-slot="' + slide.slot + '">' + optionsHtml(appState.imageFitModes, slide.imageFitMode || 'fit') + '</select>' +
              '<label>Enviar Fotos ou GIF (sem cortes)</label>' +
              '<input type="file" multiple accept="image/*,.gif" onchange="uploadSlideMedia(' + slide.slot + ', this.files)" />' +
              '<div class="thumbs-row">' + (thumbsHtml || '<span style="font-size:12px;color:var(--muted);">Nenhuma mídia ainda.</span>') + '</div>' +
            '</div>'
          ) : '') +
          (showTextField ? (
            '<div style="margin-top:10px; padding:10px; border-radius:12px; background:rgba(255,255,255,0.03); border:1px solid var(--border);">' +
              '<label style="margin-top:0;">Lembrete</label>' +
              '<textarea class="slide-reminder" data-slot="' + slide.slot + '">' + escapeHtml(slide.reminderText || '') + '</textarea>' +
              '<label>Efeito de Entrada do Texto</label>' +
              '<select class="slide-reminder-anim" data-slot="' + slide.slot + '">' + optionsHtml(appState.textAnimStyles, slide.reminderAnimStyle || 'apple_words') + '</select>' +
            '</div>'
          ) : '') +
          '<label>Gadgets Extras (surgem em sequência, máx. 3)</label>' +
          '<div class="chips">' + gadgetChips + '</div>' +
        '</div>';
      }).join('');
      syncSlideBackdropLock();
    }

    function onSlideTypeChanged(slot, newType) {
      const slide = (appState.settings.slideConfigs || []).find(s => s.slot === slot);
      if (slide) {
        slide.screenType = newType;
        if (newType !== 'civil_defense') {
          const cdIds = new Set((appState.gadgetOptions || []).filter(g => g.civilDefenseOnly).map(g => g.id));
          slide.gadgetIds = (slide.gadgetIds || []).filter(id => !cdIds.has(id));
        }
        renderSlides(appState.settings.slideConfigs);
      }
    }

    function toggleSlideGadget(slot, gadgetId) {
      const slide = (appState.settings.slideConfigs || []).find(s => s.slot === slot);
      if (!slide) return;
      slide.gadgetIds = slide.gadgetIds || [];
      const idx = slide.gadgetIds.indexOf(gadgetId);
      if (idx >= 0) {
        slide.gadgetIds.splice(idx, 1);
      } else {
        if (slide.gadgetIds.length >= 3) slide.gadgetIds.shift();
        slide.gadgetIds.push(gadgetId);
      }
      renderSlides(appState.settings.slideConfigs);
    }

    async function uploadSlideMedia(slot, files) {
      if (!files || !files.length) return;
      document.getElementById('saveStatus').textContent = 'Enviando mídia para o celular...';
      for (let i = 0; i < files.length; i++) {
        const file = files[i];
        const b64 = await new Promise((resolve, reject) => {
          const r = new FileReader();
          r.onload = () => resolve(r.result);
          r.onerror = reject;
          r.readAsDataURL(file);
        });
        const res = await fetch('/api/media/upload', {
          method: 'POST',
          headers: {'Content-Type': 'application/json'},
          body: JSON.stringify({ slot: slot, fileName: file.name, dataBase64: b64 })
        });
        const data = await res.json();
        if (data.ok) {
          const slide = (appState.settings.slideConfigs || []).find(s => s.slot === slot);
          if (slide) slide.mediaUrls = data.mediaUrls || [];
        }
      }
      renderSlides(appState.settings.slideConfigs);
      document.getElementById('saveStatus').textContent = 'Fotos salvas no celular!';
    }

    async function removeSlideMedia(slot, mediaIdx) {
      const slide = (appState.settings.slideConfigs || []).find(s => s.slot === slot);
      const list = slide ? (slide.mediaUrls || []) : [];
      const mediaUrl = list[mediaIdx];
      if (!mediaUrl) return;
      const res = await fetch('/api/media/remove', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({ slot: slot, mediaUrl: mediaUrl })
      });
      const data = await res.json();
      if (data.ok) {
        if (slide) slide.mediaUrls = data.mediaUrls || [];
        renderSlides(appState.settings.slideConfigs);
      }
    }

    async function focusSlide(slot) {
      await saveAllToPhone(true);
      await fetch('/api/slide/focus', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({ slot: slot })
      });
      document.getElementById('saveStatus').textContent = 'Exibindo Tela ' + slot + ' no celular!';
    }

    async function toggleSleepNow() {
      const res = await fetch('/api/sleep/toggle', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: '{}' });
      const data = await res.json();
      document.getElementById('saveStatus').textContent = data.message || '';
      await loadState();
    }

    function collectSlideConfigs() {
      return (appState.settings.slideConfigs || []).map(slide => {
        const slot = slide.slot;
        const enabledEl = document.querySelector('.slide-enabled[data-slot="' + slot + '"]');
        const typeEl = document.querySelector('.slide-type[data-slot="' + slot + '"]');
        const durEl = document.querySelector('.slide-duration[data-slot="' + slot + '"]');
        const clockEl = document.querySelector('.slide-clock[data-slot="' + slot + '"]');
        const gposEl = document.querySelector('.slide-gpos[data-slot="' + slot + '"]');
        const transEl = document.querySelector('.slide-transition[data-slot="' + slot + '"]');
        const imgFitEl = document.querySelector('.slide-imgfit[data-slot="' + slot + '"]');
        const wAnimEl = document.querySelector('.slide-weather-anim[data-slot="' + slot + '"]');
        const remEl = document.querySelector('.slide-reminder[data-slot="' + slot + '"]');
        const remAnimEl = document.querySelector('.slide-reminder-anim[data-slot="' + slot + '"]');
        const hideBackdropEl = document.querySelector('.slide-hide-backdrop[data-slot="' + slot + '"]');

        return {
          slot: slot,
          enabled: enabledEl ? enabledEl.checked : slide.enabled,
          screenType: typeEl ? typeEl.value : slide.screenType,
          durationSeconds: parseInt(durEl ? durEl.value : slide.durationSeconds, 10) || 60,
          clockStyle: clockEl ? clockEl.value : slide.clockStyle,
          gadgetIds: slide.gadgetIds || [],
          gadgetPosition: gposEl ? gposEl.value : slide.gadgetPosition,
          mediaUrls: slide.mediaUrls || [],
          imageFitMode: imgFitEl ? imgFitEl.value : (slide.imageFitMode || 'fit'),
          weatherAnimated: wAnimEl ? wAnimEl.checked : (slide.weatherAnimated !== false),
          transitionStyle: transEl ? transEl.value : (slide.transitionStyle || 'smooth_slide'),
          reminderText: remEl ? remEl.value : (slide.reminderText || ''),
          reminderAnimStyle: remAnimEl ? remAnimEl.value : (slide.reminderAnimStyle || 'apple_words'),
          hideCardBackdrop: hideBackdropEl ? hideBackdropEl.checked : !!slide.hideCardBackdrop
        };
      });
    }

    const dayLabels = [{d:1,l:'Dom'},{d:2,l:'Seg'},{d:3,l:'Ter'},{d:4,l:'Qua'},{d:5,l:'Qui'},{d:6,l:'Sex'},{d:7,l:'Sáb'}];

    function renderProfiles(profiles) {
      const host = document.getElementById('profilesContainer');
      if (!host) return;
      if (!profiles.length) {
        host.innerHTML = '<p class="sub">Nenhum perfil configurado. Clique em "+ Novo Perfil" para criar.</p>';
        return;
      }
      host.innerHTML = profiles.map((p, idx) => {
        const dayChips = dayLabels.map(item => {
          const sel = (p.daysOfWeek || []).includes(item.d) ? 'selected' : '';
          return '<span class="chip ' + sel + '" onclick="toggleProfileDay(' + idx + ',' + item.d + ')">' + item.l + '</span>';
        }).join('');
        const slotChips = [1,2,3,4,5,6].map(slot => {
          const sel = (p.enabledSlots || []).includes(slot) ? 'selected' : '';
          return '<span class="chip ' + sel + '" onclick="toggleProfileSlot(' + idx + ',' + slot + ')">Tela ' + slot + '</span>';
        }).join('');
        return '<div class="time-box" style="margin-top:8px;">' +
          '<div class="time-box-head">' +
            '<input type="text" value="' + escapeHtml(p.name) + '" onchange="updateProfileField(' + idx + ',\'name\',this.value)" style="max-width:220px;" />' +
            '<div class="row" style="gap:6px;">' +
              '<label class="row" style="margin:0;gap:4px;cursor:pointer;"><input type="checkbox" ' + (p.enabled ? 'checked' : '') + ' onchange="updateProfileField(' + idx + ',\'enabled\',this.checked)" /><span>Ativo</span></label>' +
              '<button type="button" class="btn btn-sm btn-danger" onclick="removeTimeProfile(' + idx + ')">Remover</button>' +
            '</div>' +
          '</div>' +
          '<div class="grid-3">' +
            '<div><label style="margin-top:0;">Início (HH:MM)</label><input type="text" value="' + escapeHtml(p.startTime || '07:00') + '" onchange="updateProfileField(' + idx + ',\'startTime\',this.value)" /></div>' +
            '<div><label style="margin-top:0;">Fim (HH:MM)</label><input type="text" value="' + escapeHtml(p.endTime || '18:00') + '" onchange="updateProfileField(' + idx + ',\'endTime\',this.value)" /></div>' +
            '<div><label style="margin-top:0;">Aparência</label><select onchange="updateProfileField(' + idx + ',\'dashboardLayout\',this.value)">' + optionsHtml([{id:'',label:'(Manter atual)'}].concat(appState.layoutOptions || []), p.dashboardLayout || '') + '</select></div>' +
          '</div>' +
          '<label>Dias da semana</label><div class="chips">' + dayChips + '</div>' +
          '<label>Telas que rodam neste perfil (vazio = padrão)</label><div class="chips">' + slotChips + '</div>' +
        '</div>';
      }).join('');
    }

    function addTimeProfile() {
      appState.settings.timeProfiles = appState.settings.timeProfiles || [];
      appState.settings.timeProfiles.push({
        id: 'profile_' + Date.now(),
        name: 'Novo Perfil',
        enabled: true,
        daysOfWeek: [2,3,4,5,6],
        startTime: '08:00',
        endTime: '18:00',
        dashboardLayout: '',
        enabledSlots: [1,2]
      });
      renderProfiles(appState.settings.timeProfiles);
    }

    function removeTimeProfile(idx) {
      appState.settings.timeProfiles.splice(idx, 1);
      renderProfiles(appState.settings.timeProfiles);
    }

    function updateProfileField(idx, field, val) {
      const p = (appState.settings.timeProfiles || [])[idx];
      if (p) p[field] = val;
    }

    function toggleProfileDay(idx, d) {
      const p = (appState.settings.timeProfiles || [])[idx];
      if (!p) return;
      p.daysOfWeek = p.daysOfWeek || [];
      const i = p.daysOfWeek.indexOf(d);
      if (i >= 0) p.daysOfWeek.splice(i, 1); else p.daysOfWeek.push(d);
      renderProfiles(appState.settings.timeProfiles);
    }

    function toggleProfileSlot(idx, slot) {
      const p = (appState.settings.timeProfiles || [])[idx];
      if (!p) return;
      p.enabledSlots = p.enabledSlots || [];
      const i = p.enabledSlots.indexOf(slot);
      if (i >= 0) p.enabledSlots.splice(i, 1); else p.enabledSlots.push(slot);
      renderProfiles(appState.settings.timeProfiles);
    }

    async function exportBackupJson() {
      const res = await fetch('/api/backup');
      const text = await res.text();
      const blob = new Blob([text], { type: 'application/json' });
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = 'smart-deck-backup-1.5.1.json';
      a.click();
      document.getElementById('saveStatus').textContent = 'Backup exportado com sucesso!';
    }

    async function importBackupJson(files) {
      if (!files || !files.length) return;
      const text = await files[0].text();
      document.getElementById('saveStatus').textContent = 'Restaurando backup...';
      const res = await fetch('/api/restore', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: text
      });
      const data = await res.json();
      document.getElementById('saveStatus').textContent = data.message || data.error || 'Backup restaurado!';
      await loadState();
    }

    async function saveAllToPhone(silent) {
      const dynColors = [
        document.getElementById('dynColor0').value,
        document.getElementById('dynColor1').value,
        document.getElementById('dynColor2').value,
        document.getElementById('dynColor3').value
      ];
      const payload = {
        activeScreen: document.getElementById('activeScreen').value,
        dashboardLayout: document.getElementById('dashboardLayout').value,
        dynamicBgColors: dynColors,
        dynamicBgSpeed: document.getElementById('dynamicBgSpeed').value,
        orientationMode: document.getElementById('orientationMode').value,
        use24HourFormat: globalUse24h,
        showSecondsInClock: document.getElementById('showSecondsInClock').checked,
        keepScreenOn: document.getElementById('keepScreenOn').checked,
        hideSystemBars: document.getElementById('hideSystemBars').checked,
        hideAllCardBackdrops: document.getElementById('hideAllCardBackdrops').checked,
        touchLockEnabled: document.getElementById('touchLockEnabled').checked,
        burnInProtection: document.getElementById('burnInProtection').checked,
        slideshowAutoRotate: document.getElementById('slideshowAutoRotate').checked,
        sleepScheduleEnabled: document.getElementById('sleepScheduleEnabled').checked,
        sleepStartTime: timePickers.sleepStart.hm24,
        sleepEndTime: timePickers.sleepEnd.hm24,
        sleepBrightness: (parseInt(document.getElementById('sleepBrightness').value, 10) || 2) / 100.0,
        autoAmbientLightingTest: document.getElementById('autoAmbientLightingTest') ? document.getElementById('autoAmbientLightingTest').checked : false,
        alertSoundsEnabled: document.getElementById('alertSoundsEnabled').checked,
        civilDefenseSoundEnabled: document.getElementById('civilDefenseSoundEnabled').checked,
        calendarSoundEnabled: document.getElementById('calendarSoundEnabled').checked,
        batterySaverEnabled: document.getElementById('batterySaverEnabled').checked,
        batterySaverThresholdPercent: parseInt(document.getElementById('batterySaverThresholdPercent').value, 10) || 20,
        profilesEnabled: document.getElementById('profilesEnabled').checked,
        timeProfiles: (appState && appState.settings && appState.settings.timeProfiles) ? appState.settings.timeProfiles : [],
        remoteHostingTestEnabled: document.getElementById('remoteHostingTestEnabled') ? document.getElementById('remoteHostingTestEnabled').checked : false,
        remoteUpnpEnabled: document.getElementById('remoteUpnpEnabled') ? document.getElementById('remoteUpnpEnabled').checked : false,
        remotePinCode: document.getElementById('remotePinCode') ? document.getElementById('remotePinCode').value.trim() : '',
        newsRegionQuery: document.getElementById('newsRegionQuery').value,
        windyApiKey: document.getElementById('windyApiKey').value.trim(),
        windyModel: document.getElementById('windyModel').value,
        satelliteZoomLevel: parseInt(document.getElementById('satelliteZoomLevel').value, 10) || 7,
        satelliteMapStyle: document.getElementById('satelliteMapStyle').value,
        slideConfigs: collectSlideConfigs()
      };

      const res = await fetch('/api/apply', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify(payload)
      });
      const data = await res.json();
      if (!silent) {
        document.getElementById('saveStatus').textContent = data.message || data.error || 'Salvo!';
        await loadState();
      }
    }

    async function uploadWallpaperPhoto(files) {
      if (!files || !files.length) return;
      const file = files[0];
      document.getElementById('saveStatus').textContent = 'Analisando cores da foto...';
      const b64 = await new Promise((resolve, reject) => {
        const r = new FileReader();
        r.onload = () => resolve(r.result);
        r.onerror = reject;
        r.readAsDataURL(file);
      });
      const res = await fetch('/api/wallpaper/upload', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({ fileName: file.name, dataBase64: b64 })
      });
      const data = await res.json();
      document.getElementById('saveStatus').textContent = data.message || data.error || 'Foto atualizada!';
      await loadState();
    }

    async function clearWallpaperPhoto() {
      await fetch('/api/wallpaper/clear', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: '{}' });
      document.getElementById('saveStatus').textContent = 'Foto removida.';
      await loadState();
    }

    async function regenerateRemoteCreds() {
      const res = await fetch('/api/remote/regenerate', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: '{}' });
      const data = await res.json();
      if (data.ok) {
        document.getElementById('saveStatus').textContent = 'Novo token remoto gerado!';
        await loadState();
      }
    }

    function openRemoteClient() {
      const t = document.getElementById('remoteTopicVal').value;
      const k = document.getElementById('remoteTokenVal').value;
      window.open('/remote-client.html#topic=' + encodeURIComponent(t) + '&token=' + encodeURIComponent(k), '_blank');
    }

    function renderCities() {
      const list = appState.cities || [];
      document.getElementById('savedCitiesList').innerHTML = list.map(c =>
        '<div class="list-item">' +
          '<span><b>' + escapeHtml(c.name) + '</b> ' + (c.isSelected ? ' · <span style="color:var(--success)">Ativa</span>' : '') + '</span>' +
          '<div class="row">' +
            (!c.isSelected ? '<button class="btn btn-sm" onclick="selectCity(' + c.id + ')">Ativar</button>' : '') +
            (list.length > 1 ? '<button class="btn btn-sm btn-danger" onclick="deleteCity(' + c.id + ')">Remover</button>' : '') +
          '</div>' +
        '</div>'
      ).join('');
    }

    async function searchCities() {
      const q = document.getElementById('citySearchInput').value.trim();
      if (!q) return;
      const res = await fetch('/api/weather/search?q=' + encodeURIComponent(q));
      const results = await res.json();
      document.getElementById('citySearchResults').innerHTML = results.map(r =>
        '<div class="list-item">' +
          '<span>' + escapeHtml(r.name) + ' (' + escapeHtml(r.admin1 || r.country) + ')</span>' +
          '<button class="btn btn-sm btn-success" onclick=\'addCity(' + JSON.stringify(r) + ')\'>Usar Cidade</button>' +
        '</div>'
      ).join('');
    }

    async function addCity(city) {
      await fetch('/api/weather/city', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify(city) });
      document.getElementById('citySearchResults').innerHTML = '';
      await loadState();
    }

    async function selectCity(id) {
      await fetch('/api/weather/select', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({id}) });
      await loadState();
    }

    async function deleteCity(id) {
      await fetch('/api/weather/delete', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({id}) });
      await loadState();
    }

    async function refreshWeatherNow() {
      await saveAllToPhone(true);
      await fetch('/api/weather/refresh', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: '{}' });
      document.getElementById('saveStatus').textContent = 'Clima, Windy e Defesa Civil atualizados!';
      setTimeout(loadState, 1400);
    }

    async function refreshSatelliteNow() {
      await saveAllToPhone(true);
      const res = await fetch('/api/satellite/refresh', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: '{}' });
      const data = await res.json();
      document.getElementById('saveStatus').textContent = data.message || 'Atualizando satélite...';
      setTimeout(loadState, 1600);
    }

    async function saveExactCoords() {
      const name = document.getElementById('coordLabel').value.trim();
      const lat = parseFloat(String(document.getElementById('coordLat').value).replace(',', '.'));
      const lon = parseFloat(String(document.getElementById('coordLon').value).replace(',', '.'));
      if (Number.isNaN(lat) || Number.isNaN(lon)) {
        document.getElementById('saveStatus').textContent = 'Informe latitude e longitude válidas.';
        return;
      }
      const res = await fetch('/api/weather/coords', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({ name: name, latitude: lat, longitude: lon })
      });
      const data = await res.json();
      document.getElementById('saveStatus').textContent = data.message || data.error || 'Coordenadas salvas!';
      setTimeout(loadState, 1400);
    }

    function renderNews() {
      const items = appState.newsArticles || [];
      document.getElementById('newsArticlesPreview').innerHTML = items.length
        ? items.map((n, i) =>
            '<div class="news-preview-item">' +
              (n.imageUrl ? '<img class="news-preview-img" src="' + escapeHtml(n.imageUrl) + '" />' : '') +
              '<div style="flex:1;">' +
                '<div><b>' + (i + 1) + '. ' + escapeHtml(n.title) + '</b></div>' +
                (n.description ? '<div style="font-size:12.5px; color:var(--muted); margin-top:3px;">' + escapeHtml(n.description) + '</div>' : '') +
                '<div style="font-size:11.5px; color:var(--accent); margin-top:4px;">' + escapeHtml(n.source) + ' · ' + escapeHtml(n.pubDate) + '</div>' +
              '</div>' +
            '</div>'
          ).join('')
        : '<p class="sub">Clique em "Buscar Notícias Agora" para puxar 5 manchetes locais com fotos.</p>';
    }

    async function refreshNewsNow() {
      const regionQuery = document.getElementById('newsRegionQuery').value.trim();
      document.getElementById('saveStatus').textContent = 'Buscando notícias atualizadas...';
      await fetch('/api/news/refresh', {
        method: 'POST',
        headers: {'Content-Type': 'application/json'},
        body: JSON.stringify({ regionQuery: regionQuery })
      });
      setTimeout(loadState, 1800);
    }

    function renderEvents() {
      const list = appState.events || [];
      document.getElementById('eventsList').innerHTML = list.length
        ? list.map(ev =>
            '<div class="list-item">' +
              '<span><b>' + escapeHtml(ev.title) + '</b> · ' + escapeHtml(ev.dateLabel) + ' às ' + escapeHtml(ev.displayTime || ev.startTime) + '</span>' +
              '<button class="btn btn-sm btn-danger" onclick="deleteEvent(' + ev.id + ')">Excluir</button>' +
            '</div>'
          ).join('')
        : '<p class="sub">Nenhum evento cadastrado.</p>';
    }

    async function addCalendarEvent() {
      const title = document.getElementById('eventTitle').value.trim();
      if (!title) return;
      const date = document.getElementById('eventDate').value;
      const startTime = timePickers.eventTime.hm24 || '09:00';
      await fetch('/api/calendar', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({ title, date, startTime }) });
      document.getElementById('eventTitle').value = '';
      await loadState();
    }

    async function deleteEvent(id) {
      await fetch('/api/calendar/delete', { method: 'POST', headers: {'Content-Type': 'application/json'}, body: JSON.stringify({id}) });
      await loadState();
    }

    document.getElementById('eventDate').valueAsDate = new Date();
    loadState();
  </script>
</body>
</html>
    """.trimIndent()

    fun buildRemoteClientHtml(): String = """
<!DOCTYPE html>
<html lang="pt-BR">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Smart Deck Beta 1.5.1 · Controle Remoto</title>
  <style>
    body { margin:0; font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif; background:#060a12; color:#f8fafc; padding:16px; }
    .box { max-width:560px; margin:0 auto; background:#0f172a; border:1px solid rgba(148,163,184,0.22); border-radius:16px; padding:18px; }
    h1 { margin:0 0 6px; font-size:20px; }
    .sub { color:#94a3b8; font-size:13px; margin:0 0 14px; }
    label { display:block; font-size:12px; color:#94a3b8; margin-top:10px; margin-bottom:4px; }
    input { width:100%; box-sizing:border-box; padding:10px; border-radius:10px; border:1px solid rgba(148,163,184,0.25); background:#1e293b; color:#f8fafc; }
    .row { display:flex; flex-wrap:wrap; gap:8px; margin-top:12px; }
    button { padding:10px 14px; border-radius:10px; border:1px solid rgba(56,189,248,0.4); background:rgba(56,189,248,0.18); color:#38bdf8; font-weight:700; cursor:pointer; }
    .status { margin-top:12px; padding:10px; border-radius:10px; background:rgba(255,255,255,0.04); font-size:13px; }
  </style>
</head>
<body>
  <div class="box">
    <h1>Smart Deck Remoto (Beta 1.5.1)</h1>
    <p class="sub">Controle o painel mesmo fora da rede Wi-Fi local usando Tópico, Token e PIN (se configurado).</p>
    <label>Tópico</label><input id="topic" type="text" placeholder="smartdeck-..." />
    <label>Token</label><input id="token" type="password" placeholder="Token secreto" />
    <label>PIN de Segurança (opcional)</label><input id="pin" type="password" inputmode="numeric" maxlength="8" placeholder="Digite o PIN se ativo no aparelho" />
    <div class="row">
      <button onclick="connectRemote()">Conectar</button>
      <button onclick="sendCmd('get_state')">Atualizar Status</button>
      <button onclick="sendCmd('sleep_toggle')">Alternar Dormir</button>
      <button onclick="sendCmd('touch_lock_toggle')">Alternar Cadeado</button>
      <button onclick="sendCmd('refresh_weather')">Atualizar Clima</button>
    </div>
    <div class="row">
      <button onclick="sendCmd('slide_focus', {slot:1})">Tela 1</button>
      <button onclick="sendCmd('slide_focus', {slot:2})">Tela 2</button>
      <button onclick="sendCmd('slide_focus', {slot:3})">Tela 3</button>
      <button onclick="sendCmd('slide_focus', {slot:4})">Tela 4</button>
      <button onclick="sendCmd('slide_focus', {slot:5})">Tela 5</button>
      <button onclick="sendCmd('slide_focus', {slot:6})">Tela 6</button>
    </div>
    <div class="status" id="statusOut">Aguardando conexão...</div>
  </div>
  <script>
    let es = null;
    function readHash() {
      const h = (location.hash || '').replace(/^#/, '');
      const p = new URLSearchParams(h);
      if (p.get('topic')) document.getElementById('topic').value = p.get('topic');
      if (p.get('token')) document.getElementById('token').value = p.get('token');
    }
    function connectRemote() {
      const t = document.getElementById('topic').value.trim();
      if (!t) return;
      if (es) es.close();
      es = new EventSource('https://ntfy.sh/' + encodeURIComponent(t + '_resp') + '/sse');
      es.onmessage = (ev) => {
        try {
          const outer = JSON.parse(ev.data);
          const inner = JSON.parse(outer.message || '{}');
          if (inner.ok === false && inner.error) {
            document.getElementById('statusOut').textContent = 'Erro: ' + inner.error;
          } else if (inner.state && inner.state.weather) {
            const w = inner.state.weather;
            document.getElementById('statusOut').textContent = w.cityName + ': ' + Math.round(w.currentTempC) + '°C (' + w.condition + ') · Dormir: ' + (inner.state.sleepModeActiveNow ? 'Sim' : 'Não');
          } else {
            document.getElementById('statusOut').textContent = 'Resposta: ' + (inner.action || inner.type || 'OK');
          }
        } catch (e) {}
      };
      sendCmd('get_state');
    }
    async function sendCmd(action, payload) {
      const t = document.getElementById('topic').value.trim();
      const k = document.getElementById('token').value.trim();
      const pin = document.getElementById('pin').value.trim();
      if (!t || !k) { document.getElementById('statusOut').textContent = 'Informe tópico e token.'; return; }
      const id = String(Date.now());
      await fetch('https://ntfy.sh/' + encodeURIComponent(t), {
        method: 'POST',
        body: JSON.stringify({ id: id, token: k, pin: pin, action: action, payload: payload || {} })
      });
      document.getElementById('statusOut').textContent = 'Comando enviado: ' + action;
    }
    readHash();
    if (document.getElementById('topic').value && document.getElementById('token').value) connectRemote();
  </script>
</body>
</html>
    """.trimIndent()
}
