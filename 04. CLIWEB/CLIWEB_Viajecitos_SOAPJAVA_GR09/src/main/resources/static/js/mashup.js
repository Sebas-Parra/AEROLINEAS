/*
 * Mashup de Viajecitos SA: cambio de moneda (Frankfurter, con registro de pagos y conversiones), mapa de rutas (mapa_rutas.html: Leaflet + OpenStreetMap + OSRM)
 * y pagos con código QR (qrcode-generator + html5-qrcode). Los datos de vuelos y cobros vienen de Aerolíneas Cóndor.
 */
window.Mashup = (function () {
  'use strict';
  const MONEDAS = ['EUR', 'PEN', 'COP', 'MXN', 'BRL', 'GBP', 'CAD', 'CHF', 'JPY'];
  const PREFIJO = 'CONDOR|PAY|';
  const tasas = {};
  let u, reloj = null, lector = null;

  // ---------------------------------------------------------------- cambio de moneda
  const formato = (n, m) => new Intl.NumberFormat('es-EC', { style: 'currency', currency: m }).format(n);
  async function tasa(moneda) {
    if (tasas[moneda]) return tasas[moneda];
    let datos;
    try {
      const r = await fetch(`https://api.frankfurter.dev/v2/rates?base=USD&quotes=${moneda}`);
      if (!r.ok) throw 0;
      datos = await r.json();
    } catch { throw new Error('No se pudo consultar la tasa de cambio en Frankfurter. Revisa tu conexión a internet e inténtalo de nuevo.'); }
    const fila = Array.isArray(datos) && datos.find((x) => x.quote === moneda);
    if (!fila) throw new Error(`Frankfurter no tiene tasa para ${moneda}.`);
    return (tasas[moneda] = fila);
  }

  // ---------------------------------------------------------------- moneda de pago
  // El viajero elige al pagar en qué moneda se le cobra. La tasa la da Aerolíneas Cóndor por SOAP (getTasaCambio),
  // que la consulta en Frankfurter: así el monto que se ve aquí es exactamente el que se registra en la compra.
  const DOLAR = 'USD';
  let monedaPago = sessionStorage.getItem('monedaPago') || DOLAR;
  const tasasPago = {};
  const convertir = (usd, t) => Math.round(Number(usd) * t * 100 + 1e-6) / 100;
  // Importe en dólares expresado en la moneda de cobro. Si la moneda es USD (o no hay tasa) se muestra en dólares.
  const enMoneda = (usd, moneda, t) => (!moneda || moneda === DOLAR || !t ? u.dinero(usd) : formato(convertir(usd, t), moneda));

  async function tasaPago(moneda) {
    if (moneda === DOLAR) return { moneda: DOLAR, tasa: 1, fecha: '' };
    if (tasasPago[moneda]) return tasasPago[moneda];
    const t = await u.api('/tasa?moneda=' + encodeURIComponent(moneda));
    if (t.codigo !== 1) throw new Error(t.mensaje);
    return (tasasPago[moneda] = t);
  }

  const selectorMoneda = () => `<div class="monedaPago"><label style="margin-block:14px 6px">Moneda de pago<select name="moneda">
      <option value="${DOLAR}" ${monedaPago === DOLAR ? 'selected' : ''}>Dólares (USD)</option>${MONEDAS.map((m) => `<option ${m === monedaPago ? 'selected' : ''}>${m}</option>`).join('')}</select></label>
      <div class="suave" aria-live="polite"></div></div>`;

  // Activa el selector dentro de el. alCambiar({ moneda, tasa }) recibe tasa null mientras se consulta o si falla.
  function activarMoneda(el, alCambiar) {
    const caja = u.$('.monedaPago', el), lista = u.$('select', caja), zona = u.$('div', caja);
    const calcular = async () => {
      const m = monedaPago = lista.value;
      sessionStorage.setItem('monedaPago', m);
      zona.textContent = m === DOLAR ? '' : 'Consultando la tasa de cambio…';
      alCambiar({ moneda: m, tasa: m === DOLAR ? 1 : null });
      try {
        const t = await tasaPago(m);
        if (lista.value !== m) return; // cambió mientras se consultaba
        zona.textContent = m === DOLAR ? '' : `1 USD = ${t.tasa} ${m}, tasa de Frankfurter del ${u.fecha(t.fecha)}. Se te cobrará en ${m}.`;
        alCambiar({ moneda: m, tasa: t.tasa });
      } catch (err) {
        if (lista.value !== m) return;
        zona.innerHTML = u.aviso(err.message, 'error');
      }
    };
    lista.addEventListener('change', (e) => { e.stopPropagation(); calcular(); });
    calcular();
  }

  // Conversor de moneda: la conversión la hace Aerolíneas Cóndor por SOAP (convertirMoneda, tasas de Frankfurter)
  // y queda guardada en el registro de actividad.
  function abrirMoneda(el) {
    const todas = [DOLAR, ...MONEDAS];
    const opciones = (sel) => todas.map((m) => `<option ${m === sel ? 'selected' : ''}>${m}</option>`).join('');
    el.innerHTML = `<div class="encabezado"><h1>Cambio de moneda</h1></div><div class="tarjeta"><p class="suave">Convierte un monto entre dos monedas. La tasa la da Aerolíneas Cóndor (Frankfurter) y cada conversión queda en tu <a href="#registro">registro</a>. Al pagar en el carrito puedes elegir la moneda en que se te cobra.</p>
      <form id="monedaForm"><div class="campos"><label>Monto<input name="monto" type="number" min="0.01" max="999999999" step="0.01" required value="${(u.carritoTotal() || 100).toFixed(2)}"></label><label>De<select name="origen">${opciones(DOLAR)}</select></label><label>A<select name="destino">${opciones('EUR')}</select></label></div><button class="btn">Convertir</button></form><div id="monedaResultado" aria-live="polite" style="margin-top:22px"></div></div>`;
    u.$('#monedaForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const f = e.target, zona = u.$('#monedaResultado');
      await u.ocupado(u.$('button', f), 'Convirtiendo…', async () => {
        try {
          const c = await u.api('/moneda/convertir', { origen: f.origen.value, destino: f.destino.value, monto: Number(f.monto.value) });
          zona.innerHTML = `<p>${u.esc(formato(c.monto, c.monedaOrigen))} equivalen a</p><p class="conversion">${u.esc(formato(c.resultado, c.monedaDestino))}</p><p class="suave">1 ${u.esc(c.monedaOrigen)} = ${u.esc(String(c.tasa))} ${u.esc(c.monedaDestino)}. Guardada en el registro como CNV-${String(c.idConversion).padStart(6, '0')}.</p>`;
        } catch (err) { zona.innerHTML = u.aviso(err.message, 'error'); }
      });
    });
  }

  // ---------------------------------------------------------------- registro (log)
  // Pagos hechos (compras al contado, a crédito y pagos QR) y conversiones de moneda, con la moneda y la tasa usadas.
  async function abrirRegistro(el) {
    const lista = await u.api('/registro');
    const tasaTxt = (t) => (t == null ? '-' : String(Number(t)));
    el.innerHTML = `<div class="encabezado"><h1>Registro de pagos y cambios de moneda</h1></div>
      <div class="tarjeta"><p class="suave">Tus compras, pagos con código QR y conversiones de moneda, de la más reciente a la más antigua. El importe en dólares es lo que registra Aerolíneas Cóndor; la columna Moneda es lo que se cobró o convirtió con la tasa indicada.</p>
      ${lista.length ? `<div class="tabla"><table><thead><tr><th>Fecha</th><th>Tipo</th><th>Referencia</th><th>Detalle</th><th>USD</th><th>Moneda</th><th>Tasa</th><th>Estado</th></tr></thead><tbody>
      ${lista.map((r) => `<tr><td>${u.fechaHora(r.fecha)}</td><td>${u.esc(r.tipo)}</td><td>${u.esc(r.referencia)}</td><td>${u.esc(r.detalle)}</td><td class="num">${r.importeUsd == null ? '-' : u.dinero(r.importeUsd)}</td><td class="num"><b>${u.esc(formato(r.importeMoneda, r.moneda))}</b></td><td class="num">${tasaTxt(r.tasaCambio)}</td><td><span class="estado ${u.esc(r.estado)}">${u.esc(r.estado[0] + r.estado.slice(1).toLowerCase())}</span></td></tr>`).join('')}
      </tbody></table></div>` : '<p>Todavía no hay pagos ni conversiones registrados.</p>'}
      <div class="acciones"><a class="btn" href="#moneda">Convertir moneda</a><button class="btn claro" id="recargarRegistro">Actualizar</button></div></div>`;
    u.$('#recargarRegistro').addEventListener('click', () => abrirRegistro(el).catch((err) => { el.innerHTML = u.aviso(err.message, 'error'); }));
  }

  // ---------------------------------------------------------------- mapa de rutas
  async function abrirMapa(el) {
    if (u.$('iframe', el)) return;
    const [ciudades, rutas] = await Promise.all([u.api('/ciudades'), u.api('/rutas')]);
    const marco = document.createElement('iframe');
    marco.title = 'Mapa de rutas de Aerolíneas Cóndor'; marco.src = '/mapa_rutas.html'; marco.allow = 'geolocation';
    marco.onload = () => marco.contentWindow.iniciar(ciudades, rutas, null, null, u.buscarRuta);
    el.replaceChildren(marco);
  }

  // ---------------------------------------------------------------- cobro de una compra con QR
  function dibujarQr(texto) { const g = window.qrcode(0, 'M'); g.addData(texto); g.make(); return g.createSvgTag({ cellSize: 6, margin: 12, scalable: true }); }

  async function cobro(el, token) {
    const [v, billeteras] = await Promise.all([u.api('/qr?token=' + encodeURIComponent(token || '')), u.api('/billeteras')]);
    if (v.estado === 'PAGADO') { location.hash = 'factura/' + v.concepto.split('#')[1]; return; }
    if (v.codigo !== 1) { el.innerHTML = u.aviso(v.mensaje + '. Vuelve a comprar el vuelo para generar otro código.', 'error') + '<a class="btn" href="#vuelos">Buscar vuelos</a>'; return; }
    el.innerHTML = `<div class="encabezado"><h1>Paga con código QR</h1><p id="restante" class="num" role="timer"></p></div><div class="dos">
      <div class="tarjeta centro"><div class="codigo">${dibujarQr(PREFIJO + v.token)}</div><p style="margin-top:12px">Escanéalo con la app móvil de Viajecitos o desde Pagos QR en otro equipo. Esta página avanza sola cuando se confirme el pago.</p><p class="token suave" style="margin-top:8px">${u.esc(v.token)}</p></div>
      <div class="tarjeta"><h2>Pagar aquí mismo</h2>${formularioPago(v, billeteras)}</div></div>`;
    activarPago(el, v);
    const vence = Date.parse(v.expira);
    let turno = 0;
    reloj = setInterval(async () => {
      const s = Math.max(0, Math.round((vence - Date.now()) / 1000));
      if (u.$('#restante')) u.$('#restante').textContent = `Reserva vigente: ${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`;
      if (++turno % 4 && s) return;
      const actual = reloj;
      try {
        const n = await u.api('/qr?token=' + v.token);
        if (n.estado !== 'PENDIENTE' && reloj === actual && actual) { salir(); await cobro(el, token); }
      } catch { /* se reintenta en el siguiente turno */ }
    }, 1000);
  }

  // Importe a la vista en la moneda elegida al comprar; la billetera es en dólares y se debita su equivalente.
  const importeCobro = (x) => (x.moneda && x.moneda !== DOLAR && x.importeMoneda != null ? formato(x.importeMoneda, x.moneda) : u.dinero(x.importe));
  const notaDebito = (x) => (x.moneda && x.moneda !== DOLAR ? `<p class="suave">Moneda de pago: ${u.esc(x.moneda)}. Tu billetera es en dólares: se debitan ${u.dinero(x.importe)}.</p>` : '');

  const formularioPago = (v, billeteras) => `<p style="margin-top:10px">Pagas a <b>${u.esc(v.beneficiario)}</b> por ${u.esc(v.concepto.toLowerCase())}</p><p class="conversion">${importeCobro(v)}</p>${notaDebito(v)}
    <form class="pagoQr"><label style="margin-block:14px">Billetera<select name="billetera" required>${billeteras.map((b) => `<option value="${u.esc(b.numero)}">${u.esc(b.numero)}, saldo ${u.dinero(b.saldo)}</option>`).join('')}</select></label><div class="resultado"></div><button class="btn" ${billeteras.length ? '' : 'disabled'}>Pagar ${importeCobro(v)}</button></form>`;

  function activarPago(el, v) {
    u.$('.pagoQr', el).addEventListener('submit', async (e) => {
      e.preventDefault();
      const f = e.target;
      await u.ocupado(u.$('button', f), 'Procesando…', async () => {
        try {
          const r = await u.api('/qr/pagar', { billetera: f.billetera.value, token: v.token });
          if (r.codigo !== 1) { u.$('.resultado', f).innerHTML = u.aviso(r.mensaje, 'error'); return; }
          salir();
          el.innerHTML = `<div class="tarjeta">${u.aviso(r.mensaje, 'ok')}<h2>Comprobante de pago</h2><p class="conversion">${importeCobro(r)}</p>${notaDebito(r)}<p>Pagado a ${u.esc(r.beneficiario)} desde la billetera ${u.esc(r.billetera)}, ${u.fechaHora(r.fecha)}.</p><p class="token suave" style="margin:8px 0 18px">${u.esc(r.referencia)}</p><div class="acciones"><a class="btn" href="#factura/${v.concepto.split('#')[1]}">Ver factura</a><a class="btn claro" href="#compras">Mis compras</a></div></div>`;
        } catch (err) { u.$('.resultado', f).innerHTML = u.aviso(err.message, 'error'); }
      });
    });
  }

  // ---------------------------------------------------------------- pagos QR: escanear e historial
  async function abrirQr(el) {
    const pagos = await u.api('/qr/pagos');
    el.innerHTML = `<div class="encabezado"><h1>Pagos con código QR</h1></div><div id="qrPago" class="tarjeta"><h2 style="margin-bottom:16px">Escanear un código</h2><div class="dos"><div><div id="lector">La cámara está apagada</div><div class="acciones" style="margin-top:12px"><button type="button" id="camara" class="btn">Escanear con la cámara</button></div></div>
        <form id="tokenForm"><label>O pega el contenido del código<input name="token" required autocomplete="off" spellcheck="false" placeholder="CONDOR|PAY|…"></label><button class="btn claro" style="margin-top:12px">Buscar cobro</button></form></div><div id="qrAviso" style="margin-top:16px"></div></div>
      <div class="tarjeta"><h2 style="margin-bottom:12px">Historial de pagos</h2>${pagos.length ? `<div class="tabla"><table><thead><tr><th>Fecha</th><th>Concepto</th><th>Billetera</th><th>Importe</th><th>Referencia</th></tr></thead><tbody>${pagos.map((p) => `<tr><td class="num">${u.fechaHora(p.fecha)}</td><td>${u.esc(p.concepto)}</td><td>${u.esc(p.billetera)}</td><td class="num">${u.dinero(p.importe)}</td><td class="token">${u.esc(p.referencia)}</td></tr>`).join('')}</tbody></table></div>` : '<p class="suave">Aún no has pagado con QR. Elige «Código QR» al confirmar una compra.</p>'}</div>`;
    const validar = async (texto) => {
      const zona = u.$('#qrAviso');
      try {
        const [v, billeteras] = await Promise.all([u.api('/qr?token=' + encodeURIComponent(texto)), u.api('/billeteras')]);
        if (v.codigo !== 1) { zona.innerHTML = u.aviso(v.mensaje, 'error'); return; }
        const tarjeta = u.$('#qrPago'); tarjeta.innerHTML = '<h2>Confirmar pago</h2>' + formularioPago(v, billeteras); activarPago(tarjeta, v);
      } catch (e) { zona.innerHTML = u.aviso(e.message, 'error'); }
    };
    u.$('#tokenForm').addEventListener('submit', (e) => { e.preventDefault(); validar(e.target.token.value); });
    u.$('#camara').addEventListener('click', async (e) => {
      if (lector) { apagar(); return; }
      e.target.disabled = true;
      try {
        await cargar('/lib/html5-qrcode.min.js');
        u.$('#lector').textContent = '';
        lector = new window.Html5Qrcode('lector');
        await lector.start({ facingMode: 'environment' }, { fps: 10, qrbox: { width: 220, height: 220 } }, (texto) => { apagar(); validar(texto); }, () => {});
        e.target.textContent = 'Apagar cámara';
      } catch { lector = null; u.$('#lector').textContent = 'La cámara está apagada'; u.$('#qrAviso').innerHTML = u.aviso('No se pudo abrir la cámara. Permite su uso en el navegador o pega el contenido del código.', 'error'); }
      e.target.disabled = false;
    });
  }
  const cargar = (src) => document.querySelector(`script[src="${src}"]`) ? Promise.resolve() : new Promise((ok, mal) => { const s = document.createElement('script'); s.src = src; s.onload = ok; s.onerror = () => { s.remove(); mal(); }; document.head.append(s); });
  function apagar() {
    const actual = lector; lector = null;
    if (actual) actual.stop().catch(() => {}).finally(() => { if (u.$('#lector')) { u.$('#lector').textContent = 'La cámara está apagada'; u.$('#camara').textContent = 'Escanear con la cámara'; } });
  }

  function salir() { clearInterval(reloj); reloj = null; apagar(); }
  const abrir = (id, el) => ({ moneda: abrirMoneda, mapa: abrirMapa, qr: abrirQr, registro: abrirRegistro })[id](el);
  return { MONEDAS, init: (utilidades) => { u = utilidades; }, tasa, formato, convertir, enMoneda, selectorMoneda, activarMoneda, abrir, cobro, salir };
})();
