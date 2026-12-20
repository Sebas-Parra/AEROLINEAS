/* Viajecitos SA: búsqueda, carrito, asientos, pago, facturas y créditos. El mashup está en mashup.js. */
(function () {
  'use strict';
  const $ = (s, r = document) => r.querySelector(s);
  const $$ = (s, r = document) => [...r.querySelectorAll(s)];
  const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  const dinero = (n) => new Intl.NumberFormat('es-EC', { style: 'currency', currency: 'USD' }).format(Number(n || 0));
  const fecha = (iso) => iso.slice(0, 10).split('-').reverse().join('/');
  const fechaHora = (iso) => `${fecha(iso)} ${iso.slice(11, 16)}`;
  const aviso = (texto, tipo = '') => `<div class="aviso ${tipo}" role="${tipo.includes('error') ? 'alert' : 'status'}">${esc(texto)}</div>`;
  const uuid = () => crypto.randomUUID ? crypto.randomUUID() : [...crypto.getRandomValues(new Uint8Array(16))].map((b) => b.toString(16).padStart(2, '0')).join('');
  const centavos = (n) => Math.round(n * 100 + 1e-6) / 100;
  const NOMBRE_METODO = { CONTADO: 'Contado', CREDITO: 'Crédito', QR: 'Código QR', EFECTIVO: 'Efectivo' };

  async function api(ruta, cuerpo) {
    let r;
    try {
      r = await fetch('/api' + ruta, cuerpo === undefined ? {} : { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(cuerpo) });
    } catch { throw new Error('No hay conexión con Viajecitos SA. Comprueba que el servidor web esté encendido.'); }
    const texto = await r.text();
    let datos = null;
    try { datos = texto ? JSON.parse(texto) : null; } catch { /* respuesta sin JSON */ }
    if (r.status === 401) { mostrarLogin(datos?.mensaje); throw new Error(datos?.mensaje); }
    if (!r.ok) throw new Error(datos?.mensaje || 'La solicitud no es válida. Revisa los datos.');
    return datos;
  }

  // ---------------------------------------------------------------- sesión y navegación
  let usuario = JSON.parse(sessionStorage.getItem('usuario') || 'null');
  let carrito = JSON.parse(sessionStorage.getItem('carrito') || '{"items":[],"clave":null}');
  let ciudades = [];
  const guardarCarrito = () => {
    carrito.clave = null; // cambió el contenido: es otra compra
    sessionStorage.setItem('carrito', JSON.stringify(carrito)); pintarGlobo();
  };
  const pintarGlobo = () => { const g = $('#carritoTotal'); g.hidden = !carrito.items.length; g.textContent = carrito.items.length; };

  function mostrarLogin(mensaje) {
    usuario = null; sessionStorage.clear(); carrito = { items: [], clave: null };
    if ($('#dialogo').open) $('#dialogo').close();
    $('#appView').hidden = true; $('#loginView').hidden = false;
    $('#loginAviso').hidden = !mensaje; $('#loginAviso').textContent = mensaje || '';
  }

  async function entrar() {
    $('#loginView').hidden = true; $('#appView').hidden = false;
    pintarGlobo(); navegar();
    try {
      ciudades = await api('/ciudades');
      $('#ciudades').innerHTML = ciudades.map((c) => `<option value="${c.codigo}">${esc(c.nombre)}, ${esc(c.pais)}</option>`).join('');
    } catch (e) { if (usuario) $('#resultados').innerHTML = aviso(e.message, 'error'); }
  }

  const VISTAS = { carrito: verCarrito, cobro: verCobro, compras: verCompras, factura: verFactura, amortizacion: verAmortizacion, orden: verOrden, caja: verCaja };
  function navegar() {
    if (!usuario) return;
    const [id, param] = (location.hash.slice(1) || 'vuelos').split('/');
    const vista = $$('.vista').some((v) => v.id === id) ? id : 'vuelos';
    $$('.vista').forEach((v) => { v.hidden = v.id !== vista; });
    $$('nav a').forEach((a) => a.getAttribute('href') === '#' + vista ? a.setAttribute('aria-current', 'page') : a.removeAttribute('aria-current'));
    window.scrollTo(0, 0);
    window.Mashup.salir();
    const el = $('#' + vista);
    if (VISTAS[vista]) intentar(el, () => VISTAS[vista](el, param));
    else if (vista !== 'vuelos') intentar(el, () => window.Mashup.abrir(vista, el, param));
  }
  async function intentar(el, accion) {
    if (!el.innerHTML) el.innerHTML = '<p class="suave">Cargando…</p>';
    try { await accion(); } catch (e) { if (usuario) el.innerHTML = aviso(e.message, 'error'); }
  }
  async function ocupado(boton, texto, accion) {
    const antes = boton.textContent; boton.disabled = true; boton.textContent = texto;
    try { return await accion(); } finally { boton.disabled = false; boton.textContent = antes; }
  }

  // ---------------------------------------------------------------- búsqueda
  const campoFecha = $('#buscarForm').fecha;
  const local = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  const hoy = new Date(); campoFecha.min = local(hoy);
  campoFecha.value = local(new Date(hoy.getFullYear(), hoy.getMonth(), hoy.getDate() + 1));
  const nombreCiudad = (c) => ciudades.find((x) => x.codigo === c)?.nombre || c;
  let vuelos = [];

  async function buscar(e) {
    e?.preventDefault();
    const f = $('#buscarForm'), zona = $('#resultados');
    const q = new URLSearchParams({ origen: f.origen.value.trim().toUpperCase(), destino: f.destino.value.trim().toUpperCase(), fecha: f.fecha.value });
    await ocupado($('button', f), 'Buscando…', async () => {
      try {
        const [mayor, lista] = await Promise.all([api('/vuelos/mayor?' + q), api('/vuelos?' + q)]);
        vuelos = lista;
        if (!mayor) { zona.innerHTML = '<div class="aviso grande" role="status"><b>Vuelo no Disponible</b><br>Prueba con otra fecha o revisa los destinos en el <a href="#mapa">mapa de rutas</a>.</div>'; return; }
        zona.innerHTML = `
          <div class="tarjeta"><div class="encabezado"><h2><span class="estrella" aria-hidden="true">★</span> Vuelo de mayor valor</h2><button class="btn" data-comprar="${mayor.idVuelo}" ${mayor.disponibles ? '' : 'disabled'}>Comprar</button></div>
            <div class="datos"><div class="dato"><span>Origen</span><b>${esc(nombreCiudad(mayor.ciudadOrigen))} (${esc(mayor.ciudadOrigen)})</b></div><div class="dato"><span>Destino</span><b>${esc(nombreCiudad(mayor.ciudadDestino))} (${esc(mayor.ciudadDestino)})</b></div>
            <div class="dato"><span>Fecha y hora</span><b>${fechaHora(mayor.horaSalida)}</b></div><div class="dato"><span>Valor</span><b>${dinero(mayor.valor)}</b><span class="equiv" data-usd="${mayor.valor}"></span></div></div></div>
          <div class="tarjeta"><div class="encabezado"><h2>Vuelos disponibles</h2><label class="acciones">Ver también en <select id="verMoneda" style="width:auto"><option value="">Solo dólares</option>${window.Mashup.MONEDAS.map((m) => `<option>${m}</option>`).join('')}</select></label></div>
            <div class="tabla"><table><thead><tr><th>Vuelo</th><th>Origen</th><th>Destino</th><th>Fecha y hora</th><th>Valor</th><th>Asientos</th><th>Acciones</th></tr></thead><tbody>
            ${lista.map((v) => `<tr><td>${esc(v.numeroVuelo)}</td><td>${esc(v.ciudadOrigen)}</td><td>${esc(v.ciudadDestino)}</td><td class="num">${fechaHora(v.horaSalida)}</td><td class="num">${dinero(v.valor)}<span class="equiv" data-usd="${v.valor}"></span></td><td class="num">${v.disponibles} / ${v.capacidad}</td>
              <td><button class="btn mini" data-comprar="${v.idVuelo}" ${v.disponibles ? '' : 'disabled'}>${v.disponibles ? 'Comprar' : 'Agotado'}</button></td></tr>`).join('')}</tbody></table></div><p id="notaMoneda" class="suave"></p></div>`;
      } catch (err) { if (usuario) zona.innerHTML = aviso(err.message, 'error'); }
    });
  }
  async function verEnMoneda(moneda) {
    const celdas = $$('[data-usd]', $('#resultados')), nota = $('#notaMoneda');
    celdas.forEach((c) => { c.textContent = ''; }); nota.textContent = '';
    if (!moneda) return;
    try {
      const t = await window.Mashup.tasa(moneda);
      celdas.forEach((c) => { c.textContent = '≈ ' + window.Mashup.formato(c.dataset.usd * t.rate, moneda); });
      nota.textContent = `Valor referencial con la tasa de Frankfurter del ${fecha(t.date)}. El cobro se hace en dólares.`;
    } catch (e) { nota.textContent = e.message; }
  }

  // ---------------------------------------------------------------- diálogos
  const dialogo = $('#dialogo');
  function abrirDialogo(titulo, cuerpo, pie, chico) {
    dialogo.className = chico ? 'chico' : '';
    dialogo.innerHTML = `<div class="d-cabeza"><h2 id="dialogoTitulo">${esc(titulo)}</h2><button type="button" class="cerrar" data-cerrar aria-label="Cerrar">×</button></div>${cuerpo}${pie}`;
    if (!dialogo.open) dialogo.showModal();
  }
  dialogo.addEventListener('click', (e) => { if (e.target === dialogo || e.target.closest('[data-cerrar]')) dialogo.close(); });

  function registrarCompra(v) {
    const max = Math.min(9, v.disponibles);
    abrirDialogo('Registrar compra', `<form id="pasajeroForm" class="d-cuerpo">
        <label>Nombre del pasajero<input name="pasajero" required minlength="3" maxlength="100" autocomplete="name" value="${esc(carrito.pasajero || usuario.nombre)}"></label>
        <label>Email del pasajero<input name="email" type="email" required maxlength="120" autocomplete="email" value="${esc(carrito.email || usuario.email)}"></label>
        <label>Cantidad de asientos<input name="cantidad" type="number" min="1" max="${max}" value="1" required></label>
        <div class="datos"><div class="dato"><span>Origen</span><b>${esc(v.ciudadOrigen)}</b></div><div class="dato"><span>Destino</span><b>${esc(v.ciudadDestino)}</b></div><div class="dato"><span>Fecha</span><b>${fechaHora(v.horaSalida)}</b></div><div class="dato"><span>Valor</span><b>${dinero(v.valor)}</b></div></div></form>`,
      '<div class="d-pie acciones fin"><button type="button" class="btn claro" data-cerrar>Cancelar</button><button class="btn" form="pasajeroForm">Agregar al carrito</button></div>', true);
    $('#pasajeroForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const f = e.target;
      carrito.pasajero = f.pasajero.value.trim(); carrito.email = f.email.value.trim();
      carrito.items = carrito.items.filter((i) => i.vuelo.idVuelo !== v.idVuelo);
      if (carrito.items.length >= 5) { dialogo.close(); location.hash = 'carrito'; return; }
      const item = { vuelo: v, cantidad: Number(f.cantidad.value), asientos: [] };
      carrito.items.push(item); guardarCarrito(); location.hash = 'carrito'; elegirAsientos(item);
    });
  }

  async function elegirAsientos(item) {
    const v = item.vuelo;
    abrirDialogo('Seleccionar asientos', '<div class="d-cuerpo"><p>Cargando asientos…</p></div>', '');
    let lista;
    try { lista = await api(`/vuelos/${v.idVuelo}/asientos`); } catch (e) { if (dialogo.open) $('.d-cuerpo', dialogo).innerHTML = aviso(e.message, 'error'); return; }
    if (!dialogo.open) return;
    const libres = new Set(lista.filter((a) => a.estado === 'DISPONIBLE').map((a) => a.asiento));
    let elegidos = item.asientos.filter((a) => libres.has(a));
    const filas = []; for (let i = 0; i < lista.length; i += 6) filas.push(lista.slice(i, i + 6));
    abrirDialogo('Seleccionar asientos', `<div class="d-cuerpo"><div class="aviso">${esc(v.ciudadOrigen)} a ${esc(v.ciudadDestino)}, ${fechaHora(v.horaSalida)}. Elige ${item.cantidad} ${item.cantidad === 1 ? 'asiento' : 'asientos'}.</div>
      <div class="leyenda"><span><i class="asiento muestra"></i>Disponible</span><span><i class="asiento muestra" aria-pressed="true"></i>Seleccionado</span><span><i class="asiento muestra PENDIENTE"></i>Pendiente de pago</span><span><i class="asiento muestra OCUPADO"></i>Ocupado</span></div>
      <div class="cabina">${filas.map((f, i) => `<div class="fila"><span>${i + 1}</span>${f.map((a) => `<button type="button" class="asiento ${a.estado}" data-asiento="${a.asiento}" aria-pressed="false" aria-label="Asiento ${a.asiento}, ${a.estado.toLowerCase()}" ${a.estado === 'DISPONIBLE' ? '' : 'disabled'}>${a.asiento}</button>`).join('')}</div>`).join('')}</div></div>`,
      '<div class="d-pie encabezado" style="margin:0"><span id="conteo" aria-live="polite"></span><span class="acciones"><button type="button" class="btn claro" id="limpiar">Limpiar</button><button type="button" class="btn" id="confirmarAsientos">Confirmar asientos</button></span></div>');
    const pintar = () => {
      $$('[data-asiento]', dialogo).forEach((b) => b.setAttribute('aria-pressed', elegidos.includes(b.dataset.asiento)));
      $('#conteo').textContent = `Asientos seleccionados: ${elegidos.length} / ${item.cantidad}`;
      $('#confirmarAsientos').disabled = elegidos.length !== item.cantidad;
    };
    $('.cabina', dialogo).addEventListener('click', (e) => {
      const a = e.target.closest('[data-asiento]')?.dataset.asiento;
      if (!a) return;
      if (elegidos.includes(a)) elegidos = elegidos.filter((x) => x !== a);
      else { elegidos.push(a); if (elegidos.length > item.cantidad) elegidos.shift(); }
      pintar();
    });
    $('#limpiar').onclick = () => { elegidos = []; pintar(); };
    $('#confirmarAsientos').onclick = () => { item.asientos = elegidos; guardarCarrito(); dialogo.close(); verCarrito($('#carrito')); };
    pintar();
  }

  // ---------------------------------------------------------------- carrito y pago
  let metodo = 'CONTADO', cuotas = 6;
  let pago = { moneda: 'USD', tasa: 1 }; // moneda de cobro elegida en el carrito y su tasa (1 USD = tasa)
  function totales() {
    const subtotal = centavos(carrito.items.reduce((s, i) => s + i.vuelo.valor * i.cantidad, 0)), iva = centavos(subtotal * 0.15);
    return { subtotal, iva, total: centavos(subtotal + iva) };
  }
  // Subtotal, IVA y total en la moneda de cobro. El total coincide con el que calcula Aerolíneas Cóndor
  // (total en dólares × tasa) y el IVA absorbe el redondeo para que la suma cuadre.
  function totalesEn(t, moneda, tasa, totalMoneda) {
    if (!moneda || moneda === 'USD') return { subtotal: t.subtotal, iva: t.iva, total: t.total, f: dinero };
    const total = totalMoneda ?? window.Mashup.convertir(t.total, tasa), subtotal = window.Mashup.convertir(t.subtotal, tasa);
    return { subtotal, iva: centavos(total - subtotal), total, f: (n) => window.Mashup.formato(n, moneda) };
  }
  const bloqueTotales = (x) => `<div class="totales"><div><span>Subtotal</span><span class="num">${x.f(x.subtotal)}</span></div><div><span>IVA (15%)</span><span class="num">${x.f(x.iva)}</span></div><div class="total"><span>Total</span><span class="num">${x.f(x.total)}</span></div></div>`;
  const equivalencia = (moneda, tasa, totalUsd) => (moneda && moneda !== 'USD' ? `<p class="suave" style="margin-top:6px">Equivale a ${dinero(totalUsd)} (1 USD = ${tasa} ${esc(moneda)}).</p>` : '');

  function verCarrito(el) {
    if (!carrito.items.length) { el.innerHTML = '<div class="tarjeta centro"><h2>Tu carrito está vacío</h2><p class="suave" style="margin:8px 0 18px">Busca un vuelo y agrégalo para elegir tus asientos.</p><a class="btn" href="#vuelos">Buscar vuelos</a></div>'; return; }
    const faltan = carrito.items.some((i) => i.asientos.length !== i.cantidad), t = totales();
    el.innerHTML = `<div class="encabezado"><h1>Carrito de compras</h1><a href="#vuelos">Agregar otro vuelo</a></div><div class="dos">
      <div class="tarjeta"><h2>Vuelos</h2>${carrito.items.map((i, n) => `<div class="item"><div><b>${esc(i.vuelo.numeroVuelo)}: ${esc(nombreCiudad(i.vuelo.ciudadOrigen))} a ${esc(nombreCiudad(i.vuelo.ciudadDestino))}</b>
          <p class="suave">${fechaHora(i.vuelo.horaSalida)}, ${i.cantidad} × ${dinero(i.vuelo.valor)}</p><p>${i.asientos.length === i.cantidad ? 'Asientos: ' + i.asientos.map(esc).join(', ') : '<span style="color:var(--rojo)">Falta seleccionar los asientos</span>'}</p></div>
          <div class="acciones"><button class="btn mini ${i.asientos.length ? 'claro' : ''}" data-asientos="${n}">${i.asientos.length ? 'Cambiar asientos' : 'Seleccionar asientos'}</button><button class="btn mini claro" data-quitar="${n}">Quitar</button></div></div>`).join('')}
        <p style="margin-top:16px">Pasajero: <b>${esc(carrito.pasajero)}</b>, ${esc(carrito.email)}</p></div>
      <form id="pagoForm" class="tarjeta"><h2>Pago</h2><fieldset class="metodos"><legend>Método de pago</legend>
          ${[['CONTADO', 'Contado', 'Emite la factura al instante'], ['CREDITO', 'Crédito', '2 a 24 cuotas, 12% anual'], ['QR', 'Código QR', 'Reserva 10 minutos mientras pagas'], ['EFECTIVO', 'Efectivo en caja', 'Reserva 24 horas; pagas en Viajecitos SA']].map(([v, n, d]) => `<label class="metodo"><input type="radio" name="metodo" value="${v}" ${v === metodo ? 'checked' : ''}><span><b>${n}</b><span class="suave">${d}</span></span></label>`).join('')}</fieldset>
        ${window.Mashup.selectorMoneda()}
        <div id="zonaCuotas" hidden><label>Número de cuotas<select name="cuotas">${Array.from({ length: 23 }, (_, k) => k + 2).map((k) => `<option ${k === cuotas ? 'selected' : ''}>${k}</option>`).join('')}</select></label><p id="cuotaEstimada" class="suave" style="margin:8px 0" aria-live="polite"></p></div>
        <div id="totalesPago" aria-live="polite"></div><div id="pagoAviso"></div><button id="botonPagar" class="btn" style="width:100%;margin-top:14px" disabled>Confirmar compra</button></form></div>`;
    const f = $('#pagoForm'), boton = $('#botonPagar');
    const enPago = (usd) => window.Mashup.enMoneda(usd, pago.moneda, pago.tasa);
    const pintar = () => {
      const listo = pago.tasa != null;
      $('#totalesPago').innerHTML = listo ? bloqueTotales(totalesEn(t, pago.moneda, pago.tasa)) + equivalencia(pago.moneda, pago.tasa, t.total) : bloqueTotales(totalesEn(t));
      boton.disabled = faltan || !listo;
      boton.textContent = faltan ? 'Selecciona los asientos para pagar' : !listo ? 'Consultando la tasa de cambio…' : `Confirmar compra: ${enPago(t.total)}`;
    };
    const credito = async () => {
      $('#zonaCuotas').hidden = metodo !== 'CREDITO';
      if (metodo !== 'CREDITO' || pago.tasa == null) return;
      const pedido = `${cuotas}|${pago.moneda}`;
      try {
        const s = await api(`/credito?monto=${t.total}&cuotas=${cuotas}`);
        if ($('#cuotaEstimada') && pedido === `${cuotas}|${pago.moneda}`) $('#cuotaEstimada').textContent = `${cuotas} cuotas de ${enPago(s[0].valorCuota)}. Intereses: ${enPago(s.reduce((a, c) => a + c.interes, 0))}`;
      } catch (e) { if ($('#cuotaEstimada')) $('#cuotaEstimada').textContent = e.message; }
    };
    window.Mashup.activarMoneda(f, (elegida) => { pago = elegida; carrito.clave = null; pintar(); credito(); });
    f.addEventListener('change', () => { metodo = f.metodo.value; cuotas = Number(f.cuotas.value); carrito.clave = null; credito(); });
    f.addEventListener('submit', pagar);
  }

  async function pagar(e) {
    e.preventDefault();
    if (pago.tasa == null) return;
    carrito.clave ||= uuid(); // se conserva si hay que reintentar
    await ocupado($('#botonPagar'), 'Procesando…', async () => {
      try {
        const r = await api('/compras', { pasajero: carrito.pasajero, email: carrito.email, metodoPago: metodo, cuotas: metodo === 'CREDITO' ? cuotas : 0, claveIdempotencia: carrito.clave,
          moneda: pago.moneda, detalle: carrito.items.map((i) => ({ idVuelo: i.vuelo.idVuelo, asientos: i.asientos.join(',') })) });
        if (r.codigo !== 1) { $('#pagoAviso').innerHTML = aviso(r.mensaje, 'error'); return; }
        carrito.items = []; guardarCarrito(); $('#resultados').innerHTML = '';
        location.hash = r.tokenQR ? 'cobro/' + r.tokenQR : r.codigoEfectivo ? 'orden/' + r.codigoEfectivo : 'factura/' + r.idCompra;
      } catch (err) { if (usuario) $('#pagoAviso').innerHTML = aviso(err.message, 'error'); }
    });
  }

  function verCobro(el, token) { return window.Mashup.cobro(el, token); }

  // ---------------------------------------------------------------- pago en efectivo
  // Al comprar con EFECTIVO la compra queda pendiente con una orden EF-XXXXXXXX que reserva los asientos 24 horas.
  // El cliente la paga en la caja de Viajecitos SA (vista Caja): Cóndor confirma, emite la factura y calcula el vuelto.
  const aPagar = (o) => (o.moneda === 'USD' ? dinero(o.importeMoneda) : `${esc(o.moneda)} ${Number(o.importeMoneda).toLocaleString('es-EC', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`);
  const fichaOrden = (o) => `<div class="cifras"><div class="cifra"><span>Orden de pago</span><b>${esc(o.codigoPago)}</b></div><div class="cifra"><span>A pagar</span><b>${aPagar(o)}</b></div><div class="cifra"><span>Estado</span><b>${esc(o.estado)}</b></div><div class="cifra"><span>Vence</span><b>${fechaHora(o.expira)}</b></div></div>
      <div class="tarjeta"><p>Compra #${Number(o.idCompra)} · Pasajero: <b>${esc(o.pasajero)}</b></p><p class="suave">${esc(o.vuelos)}</p>${o.moneda !== 'USD' ? `<p class="suave">Equivale a ${dinero(o.importe)} (1 USD = ${Number(o.tasaCambio)} ${esc(o.moneda)}).</p>` : ''}<p style="margin-top:10px">${esc(o.mensaje)}</p></div>`;

  async function verOrden(el, codigo) {
    const o = await api('/efectivo/' + encodeURIComponent(codigo || ''));
    el.innerHTML = `<div class="portada"><div><h1>Orden de pago en efectivo</h1><p>Presenta este código en la caja de Viajecitos SA antes de que venza.</p></div><img src="/images/logo.svg" alt="" width="72" height="72"></div>${fichaOrden(o)}
      <div class="acciones"><button class="btn" onclick="print()">Imprimir orden</button><a class="btn claro" href="#caja/${esc(o.codigoPago)}">Cobrar en caja</a><a class="btn claro" href="#compras">Mis compras</a></div>`;
  }

  async function verCaja(el, codigo) {
    el.innerHTML = `<div class="encabezado"><h1>Caja: cobro en efectivo</h1></div><form id="cajaForm" class="tarjeta"><p class="suave" style="margin-bottom:12px">Busca la orden que recibió el cliente al comprar con "Efectivo en caja" y cobra en la moneda de la compra.</p>
      <div class="campos"><label>Código de la orden<input name="codigo" required placeholder="EF-XXXXXXXX" autocomplete="off" value="${esc(codigo || '')}"></label></div><button class="btn">Buscar orden</button></form><div id="cajaOrden" aria-live="polite"></div>`;
    const zona = $('#cajaOrden'), form = $('#cajaForm');
    const buscarOrden = async () => {
      await ocupado($('button', form), 'Buscando…', async () => {
        try {
          const o = await api('/efectivo/' + encodeURIComponent(form.codigo.value.trim()));
          zona.innerHTML = fichaOrden(o) + (o.estado === 'PENDIENTE' ? `<form id="cobrarForm" class="tarjeta"><div class="campos"><label>Monto recibido (${esc(o.moneda)})<input name="recibido" type="number" min="0.01" step="0.01" required value="${Number(o.importeMoneda).toFixed(2)}"></label></div><button class="btn">Cobrar</button><div id="cobrarAviso" aria-live="polite" style="margin-top:12px"></div></form>` : '');
          const cobrar = $('#cobrarForm');
          if (!cobrar) return;
          cobrar.recibido.focus(); cobrar.recibido.select();
          cobrar.addEventListener('submit', async (e) => {
            e.preventDefault();
            await ocupado($('button', cobrar), 'Cobrando…', async () => {
              try {
                const p = await api('/efectivo/pagar', { codigo: o.codigoPago, recibido: Number(cobrar.recibido.value) });
                const m = (v) => (p.moneda === 'USD' ? dinero(v) : `${esc(p.moneda)} ${Number(v).toFixed(2)}`);
                zona.innerHTML = `<div class="tarjeta">${aviso(p.mensaje)}<div class="cifras" style="margin-top:14px"><div class="cifra"><span>Recibido</span><b>${m(p.recibido)}</b></div><div class="cifra"><span>A pagar</span><b>${m(p.importeMoneda)}</b></div><div class="cifra"><span>Vuelto</span><b>${m(p.vuelto)}</b></div><div class="cifra"><span>Factura</span><b>${esc(p.numeroFactura)}</b></div></div><p class="suave">Referencia ${esc(p.referencia)}</p>
                  <div class="acciones"><a class="btn" href="#factura/${Number(p.idCompra)}">Ver factura</a><a class="btn claro" href="#registro">Registro</a></div></div>`;
              } catch (err) { $('#cobrarAviso').innerHTML = aviso(err.message, 'error'); }
            });
          });
        } catch (err) { zona.innerHTML = aviso(err.message, 'error'); }
      });
    };
    form.addEventListener('submit', (e) => { e.preventDefault(); buscarOrden(); });
    if (codigo) buscarOrden();
  }

  // ---------------------------------------------------------------- compras, factura y amortización
  const totalCompra = (c) => (c.moneda && c.moneda !== 'USD' ? window.Mashup.formato(c.totalMoneda, c.moneda) : dinero(c.total));

  async function verCompras(el) {
    const lista = await api('/compras');
    el.innerHTML = `<div class="encabezado"><h1>Mis compras</h1></div>${lista.length ? `<div class="tarjeta tabla"><table><thead><tr><th>Compra</th><th>Fecha</th><th>Pasajero</th><th>Vuelos (asientos)</th><th>Pago</th><th>Total</th><th>Estado</th><th>Acciones</th></tr></thead><tbody>
      ${lista.map((c) => `<tr><td>#${c.idCompra}</td><td class="num">${fechaHora(c.fecha)}</td><td>${esc(c.pasajero)}</td><td>${esc(c.vuelos)}</td><td>${NOMBRE_METODO[c.metodoPago]}</td><td class="num">${totalCompra(c)}</td><td><span class="estado ${c.estado}">${c.estado[0] + c.estado.slice(1).toLowerCase()}</span></td>
        <td><span class="acciones">${c.numeroFactura ? `<a href="#factura/${c.idCompra}">Factura</a>` : ''}${c.metodoPago === 'CREDITO' ? `<a href="#amortizacion/${c.idCompra}">Amortización</a>` : ''}${c.tokenQR ? `<a href="#cobro/${c.tokenQR}">Pagar QR</a>` : ''}${c.codigoEfectivo ? `<a href="#orden/${esc(c.codigoEfectivo)}">Orden de pago</a>` : ''}</span></td></tr>`).join('')}</tbody></table></div>`
      : '<div class="tarjeta centro"><h2>Todavía no tienes compras</h2><p style="margin-top:14px"><a class="btn" href="#vuelos">Buscar vuelos</a></p></div>'}`;
  }

  async function verFactura(el, id) {
    const f = await api(`/compras/${Number(id) || 0}/factura`);
    if (!f) { el.innerHTML = aviso('No encontramos esa factura entre tus compras.', 'error'); return; }
    const moneda = f.moneda || 'USD', m = (usd) => window.Mashup.enMoneda(usd, moneda, f.tasaCambio);
    el.innerHTML = `<div class="portada"><div><h1>Detalle de factura</h1><p>Compra #${f.idCompra} emitida por Aerolíneas Cóndor</p></div><img src="/images/logo.svg" alt="Aerolíneas Cóndor" width="72" height="72"></div>
      <div class="cifras"><div class="cifra"><span>Número</span><b>${esc(f.numero)}</b></div><div class="cifra"><span>Fecha de emisión</span><b>${fechaHora(f.fecha)}</b></div><div class="cifra"><span>Estado</span><b>${f.estado === 'EMITIDA' ? 'Emitida' : esc(f.estado)}</b></div><div class="cifra"><span>Método de pago</span><b>${NOMBRE_METODO[f.metodoPago]}</b></div><div class="cifra"><span>Moneda de pago</span><b>${esc(moneda)}</b></div></div>
      <div class="tarjeta"><p style="margin-bottom:16px">Pasajero: <b>${esc(f.pasajero)}</b>, ${esc(f.email)}</p><h2 style="margin-bottom:12px">Vuelos adquiridos</h2><div class="tabla"><table><thead><tr><th>Vuelo</th><th>Origen</th><th>Destino</th><th>Fecha y hora</th><th>Asientos</th><th>Precio unitario</th><th>Subtotal</th></tr></thead><tbody>
        ${f.detalle.map((d) => `<tr><td>${esc(d.numeroVuelo)}</td><td>${esc(d.ciudadOrigen)}</td><td>${esc(d.ciudadDestino)}</td><td class="num">${fechaHora(d.horaSalida)}</td><td>${esc(d.asientos)}</td><td class="num">${m(d.precioUnitario)}</td><td class="num">${m(d.subtotal)}</td></tr>`).join('')}</tbody></table></div>
        <h2 style="margin-top:24px">Resumen de costos</h2>${bloqueTotales(totalesEn(f, moneda, f.tasaCambio, f.totalMoneda))}${equivalencia(moneda, f.tasaCambio, f.total)}</div>
      <div class="acciones"><button class="btn" onclick="print()">Imprimir</button>${f.metodoPago === 'CREDITO' ? `<a class="btn claro" href="#amortizacion/${f.idCompra}">Ver tabla de amortización</a>` : ''}<a class="btn claro" href="#compras">Mis compras</a></div>`;
  }

  async function verAmortizacion(el, id) {
    const [lista, factura] = await Promise.all([api(`/compras/${Number(id) || 0}/amortizacion`), api(`/compras/${Number(id) || 0}/factura`)]);
    if (!lista.length) { el.innerHTML = aviso('Esa compra no tiene un crédito.', 'error'); return; }
    const moneda = factura?.moneda || 'USD', m = (usd) => window.Mashup.enMoneda(usd, moneda, factura?.tasaCambio);
    const suma = (k) => lista.reduce((s, c) => s + c[k], 0);
    el.innerHTML = `<div class="portada"><div><h1>Tabla de amortización</h1><p>Plan de pagos del crédito de la compra #${Number(id)}${moneda !== 'USD' ? `, en ${esc(moneda)} (1 USD = ${factura.tasaCambio} ${esc(moneda)})` : ''}</p></div></div>
      <div class="cifras"><div class="cifra"><span>Total capital</span><b>${m(suma('capital'))}</b></div><div class="cifra"><span>Total intereses</span><b>${m(suma('interes'))}</b></div><div class="cifra"><span>Total a pagar</span><b>${m(suma('valorCuota'))}</b></div><div class="cifra"><span>Cuotas pagadas</span><b>${lista.filter((c) => c.estado === 'PAGADA').length} de ${lista.length}</b></div></div>
      <div class="tarjeta"><h2 style="margin-bottom:12px">Detalle de cuotas</h2><div class="tabla"><table><thead><tr><th>Cuota</th><th>Capital</th><th>Interés</th><th>Valor cuota</th><th>Saldo restante</th><th>Vencimiento</th><th>Estado</th></tr></thead><tbody>
      ${lista.map((c) => `<tr><td>${c.numero}</td><td class="num">${m(c.capital)}</td><td class="num">${m(c.interes)}</td><td class="num"><b>${m(c.valorCuota)}</b></td><td class="num">${m(c.saldo)}</td><td class="num">${fecha(c.vencimiento)}</td><td><span class="estado ${c.estado}">${c.estado[0] + c.estado.slice(1).toLowerCase()}</span></td></tr>`).join('')}</tbody></table></div></div>
      <div class="acciones"><a class="btn" href="#factura/${Number(id)}">Ver factura</a><a class="btn claro" href="#compras">Mis compras</a></div>`;
  }

  // ---------------------------------------------------------------- eventos
  $('#loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = e.target;
    await ocupado($('button', f), 'Validando…', async () => {
      try {
        usuario = await api('/login', { usuario: f.usuario.value.trim(), clave: f.clave.value });
        sessionStorage.setItem('usuario', JSON.stringify(usuario)); f.reset(); entrar();
      } catch (err) { $('#loginAviso').hidden = false; $('#loginAviso').textContent = err.message; }
    });
  });
  $('#logout').addEventListener('click', () => { fetch('/api/logout', { method: 'POST' }).catch(() => {}); $('#resultados').innerHTML = ''; location.hash = ''; mostrarLogin(); });
  $('#buscarForm').addEventListener('submit', buscar);
  $('#resultados').addEventListener('click', (e) => { const b = e.target.closest('[data-comprar]'); if (b) registrarCompra(vuelos.find((v) => v.idVuelo === Number(b.dataset.comprar))); });
  $('#resultados').addEventListener('change', (e) => { if (e.target.id === 'verMoneda') verEnMoneda(e.target.value); });
  $('#carrito').addEventListener('click', (e) => {
    const a = e.target.closest('[data-asientos]'), q = e.target.closest('[data-quitar]');
    if (a) elegirAsientos(carrito.items[Number(a.dataset.asientos)]);
    if (q) { carrito.items.splice(Number(q.dataset.quitar), 1); guardarCarrito(); verCarrito($('#carrito')); }
  });
  window.addEventListener('hashchange', navegar);

  window.Mashup.init({ $, $$, esc, dinero, fecha, fechaHora, aviso, api, ocupado, carritoTotal: () => totales().total,
    buscarRuta(origen, destino) { const f = $('#buscarForm'); f.origen.value = origen; f.destino.value = destino; location.hash = 'vuelos'; buscar(); } });
  if (usuario) entrar(); else mostrarLogin();
})();
