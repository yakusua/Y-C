/* ==========================================================
   Tienda: lógica de la aplicación (sin dependencias)
   ========================================================== */

const CONFIG = {
  apiBase: "",        // "" = mismo origen que el servidor Ktor
  locale: "es-CO",
  currency: "COP",
};

const money = new Intl.NumberFormat(CONFIG.locale, {
  style: "currency",
  currency: CONFIG.currency,
  maximumFractionDigits: 0,
});

const MESSAGES = {
  400: "Los datos enviados no son válidos.",
  401: "Credenciales no válidas o sesión expirada.",
  403: "No tienes permiso para realizar esta acción.",
  404: "No encontramos lo que buscabas.",
};

const $ = (selector) => document.querySelector(selector);
const $nav = $("#nav");
const $app = $("#app");

const esc = (value) =>
  String(value ?? "").replace(/[&<>"']/g, (c) =>
    ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

/* ---------- Sesión (JWT) ---------- */
const Session = {
  get token() { return localStorage.getItem("token"); },
  save(token) { localStorage.setItem("token", token); },
  clear() { localStorage.removeItem("token"); },

  claims() {
    try {
      const base64 = this.token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
      const payload = JSON.parse(atob(base64));
      return payload.exp * 1000 > Date.now() ? payload : null;
    } catch {
      return null;
    }
  },
  get isLogged() { return this.claims() !== null; },
  get isAdmin() { return this.claims()?.role === "ADMIN"; },
};

/* ---------- Carrito (guardado en el navegador) ---------- */
const Cart = {
  items() { return JSON.parse(localStorage.getItem("cart") || "[]"); },

  save(items) {
    localStorage.setItem("cart", JSON.stringify(items));
    updateNav();
  },

  add(product) {
    const items = this.items();
    const inCart = items.filter((i) => i.id === product.id).length;
    if (inCart >= product.stock) {
      toast("No hay más unidades disponibles.", "error");
      return false;
    }
    items.push(product);
    this.save(items);
    return true;
  },

  removeOne(id) {
    const items = this.items();
    const index = items.findIndex((i) => i.id === id);
    if (index !== -1) {
      items.splice(index, 1);
      this.save(items);
    }
  },

  clear() { this.save([]); },
  total() { return this.items().reduce((sum, i) => sum + i.price, 0); },
};

/* ---------- Cliente HTTP ---------- */
class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.status = status;
  }
}

async function api(path, { method = "GET", body, auth = true } = {}) {
  const headers = { "Content-Type": "application/json" };
  if (auth && Session.token) headers.Authorization = `Bearer ${Session.token}`;

  const res = await fetch(CONFIG.apiBase + path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  const text = await res.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    /* respuesta sin cuerpo JSON */
  }

  if (res.status === 401 && auth) {
    Session.clear();
    go("#/login");
  }
  if (!res.ok) {
    throw new ApiError(MESSAGES[res.status] ?? data?.error ?? "Ocurrió un error inesperado.", res.status);
  }
  return data;
}

/* ---------- Notificaciones ---------- */
function toast(message, type = "ok") {
  const el = document.createElement("div");
  el.className = `toast ${type}`;
  el.textContent = message;
  $("#toasts").append(el);
  setTimeout(() => el.remove(), 3500);
}

/* ---------- Navegación ---------- */
function go(hash) {
  if (location.hash === hash) render();
  else location.hash = hash;
}

function updateNav() {
  if (!Session.isLogged) {
    $nav.innerHTML = `
      <a href="#/login">Entrar</a>
      <a class="btn btn-sm" href="#/register">Crear cuenta</a>`;
    return;
  }
  $nav.innerHTML = `
    <a href="#/">Catálogo</a>
    <a href="#/carrito">Carrito <span class="badge">${Cart.items().length}</span></a>
    ${Session.isAdmin ? `<a href="#/admin">Administración</a>` : ""}
    <button class="btn btn-ghost btn-sm" id="logout">Salir</button>`;
}

$nav.addEventListener("click", (e) => {
  if (e.target.id !== "logout") return;
  Session.clear();
  Cart.clear();
  toast("Sesión cerrada.");
  go("#/login");
});

function render() {
  updateNav();
  const [page = "", arg] = location.hash.replace(/^#\/?/, "").split("/");

  const publicPages = ["login", "register"];
  if (!publicPages.includes(page) && !Session.isLogged) {
    Session.clear();
    return go("#/login");
  }
  if (page === "admin" && !Session.isAdmin) return go("#/");

  const views = {
    "": viewCatalog,
    login: viewLogin,
    register: viewRegister,
    producto: () => viewProduct(arg),
    carrito: viewCart,
    admin: () => viewAdmin(arg ?? "productos"),
  };
  const view = views[page];
  if (!view) {
    $app.innerHTML = `<section class="card"><h1>Página no encontrada</h1><a href="#/">Volver al inicio</a></section>`;
    return;
  }

  $app.innerHTML = `<p class="muted">Cargando…</p>`;
  Promise.resolve()
    .then(view)
    .catch((e) => {
      $app.innerHTML = `<section class="card"><p class="error">${esc(e.message)}</p></section>`;
    });
}

/* ---------- Utilidades de formularios y tablas ---------- */
function onSubmit(form, handler) {
  const button = form.querySelector("button[type=submit]");
  const error = form.querySelector(".error");

  form.addEventListener("submit", async (e) => {
    e.preventDefault();
    button.disabled = true;
    if (error) error.hidden = true;
    try {
      await handler(Object.fromEntries(new FormData(form)));
    } catch (err) {
      if (error) {
        error.textContent = err.message;
        error.hidden = false;
      } else {
        toast(err.message, "error");
      }
    } finally {
      button.disabled = false;
    }
  });
}

function table(headers, rows) {
  const body = rows.length
    ? rows.map((cells) => `<tr>${cells.map((c) => `<td>${c}</td>`).join("")}</tr>`).join("")
    : `<tr><td colspan="${headers.length}" class="muted">Sin registros todavía.</td></tr>`;

  return `
    <div class="table-wrap">
      <table>
        <thead><tr>${headers.map((h) => `<th>${h}</th>`).join("")}</tr></thead>
        <tbody>${body}</tbody>
      </table>
    </div>`;
}

function bindDelete(root, pathFor, reloadHash) {
  root.querySelectorAll("[data-delete]").forEach((btn) => {
    btn.onclick = async () => {
      if (!confirm("¿Seguro que quieres eliminarlo? Esta acción no se puede deshacer.")) return;
      try {
        await api(pathFor(btn.dataset.delete), { method: "DELETE" });
        toast("Eliminado correctamente.");
        go(reloadHash);
      } catch (e) {
        toast(e.message, "error");
      }
    };
  });
}

/* ---------- Vistas: acceso ---------- */
async function viewLogin() {
  $app.innerHTML = `
    <section class="card auth">
      <h1>Iniciar sesión</h1>
      <form id="form" class="stack">
        <label>Correo<input name="email" type="email" required autocomplete="email"></label>
        <label>Contraseña<input name="password" type="password" required autocomplete="current-password"></label>
        <p class="error" hidden></p>
        <button class="btn" type="submit">Entrar</button>
      </form>
      <p class="muted">¿No tienes cuenta? <a href="#/register">Crear una</a></p>
    </section>`;

  onSubmit($("#form"), async (data) => {
    const { token } = await api("/auth/login", { method: "POST", body: data, auth: false });
    Session.save(token);
    toast("Bienvenido.");
    go("#/");
  });
}

async function viewRegister() {
  $app.innerHTML = `
    <section class="card auth">
      <h1>Crear cuenta</h1>
      <form id="form" class="stack">
        <label>Nombre<input name="name" required autocomplete="name"></label>
        <label>Correo<input name="email" type="email" required autocomplete="email"></label>
        <label>Teléfono<input name="phoneNumber" type="tel" required autocomplete="tel"></label>
        <label>Contraseña<input name="password" type="password" minlength="6" required autocomplete="new-password"></label>
        <p class="error" hidden></p>
        <button class="btn" type="submit">Registrarme</button>
      </form>
      <p class="muted">¿Ya tienes cuenta? <a href="#/login">Inicia sesión</a></p>
    </section>`;

  onSubmit($("#form"), async (data) => {
    await api("/auth/register", { method: "POST", body: data, auth: false });
    toast("Cuenta creada. Ya puedes iniciar sesión.");
    go("#/login");
  });
}

/* ---------- Vistas: tienda ---------- */
const productCard = (p) => `
  <article class="card product">
    <div>
      <h3><a href="#/producto/${p.id}">${esc(p.title)}</a></h3>
      <p class="muted">${esc(p.description ?? "Sin descripción.")}</p>
    </div>
    <div class="product-foot">
      <strong class="price">${money.format(p.price)}</strong>
      ${p.stock > 0
        ? `<button class="btn btn-sm" data-add="${p.id}">Añadir</button>`
        : `<span class="tag">Agotado</span>`}
    </div>
  </article>`;

async function viewCatalog() {
  $app.innerHTML = `
    <div class="page-head">
      <h1>Catálogo</h1>
      <input id="search" type="search" class="search" placeholder="Buscar productos…" aria-label="Buscar productos">
    </div>
    <div id="grid" class="grid"></div>`;

  const products = await api("/products");
  const grid = $("#grid");

  const draw = (query = "") => {
    const q = query.trim().toLowerCase();
    const list = products.filter((p) => p.title.toLowerCase().includes(q));
    grid.innerHTML = list.length
      ? list.map(productCard).join("")
      : `<p class="muted">Ningún producto coincide con la búsqueda.</p>`;
  };

  grid.onclick = (e) => {
    const id = Number(e.target.closest("[data-add]")?.dataset.add);
    if (!id) return;
    const product = products.find((p) => p.id === id);
    if (Cart.add(product)) toast(`${product.title} añadido al carrito.`);
  };

  $("#search").addEventListener("input", (e) => draw(e.target.value));
  draw();
}

async function viewProduct(id) {
  const p = await api(`/products/${Number(id)}`);
  $app.innerHTML = `
    <a class="back" href="#/">← Volver al catálogo</a>
    <article class="card">
      <h1>${esc(p.title)}</h1>
      <p>${esc(p.description ?? "Sin descripción.")}</p>
      <p class="muted">Unidades disponibles: ${p.stock}</p>
      <div class="detail-foot">
        <strong class="price">${money.format(p.price)}</strong>
        ${p.stock > 0
          ? `<button class="btn" id="add">Añadir al carrito</button>`
          : `<span class="tag">Agotado</span>`}
      </div>
    </article>`;

  const add = $("#add");
  if (add) add.onclick = () => {
    if (Cart.add(p)) toast(`${p.title} añadido al carrito.`);
  };
}

function viewCart() {
  const items = Cart.items();
  const groups = Object.values(
    items.reduce((acc, p) => {
      acc[p.id] ??= { product: p, qty: 0 };
      acc[p.id].qty++;
      return acc;
    }, {})
  );

  if (!groups.length) {
    $app.innerHTML = `
      <section class="card empty">
        <p>Tu carrito está vacío.</p>
        <a class="btn" href="#/">Ver catálogo</a>
      </section>`;
    return;
  }

  $app.innerHTML = `
    <h1>Carrito</h1>
    <section class="card">
      <ul class="lines">
        ${groups.map(({ product: p, qty }) => `
          <li class="line">
            <div>
              <strong>${esc(p.title)}</strong>
              <div class="muted">${money.format(p.price)} c/u</div>
            </div>
            <div class="qty">
              <button class="btn btn-ghost btn-sm" data-dec="${p.id}" aria-label="Quitar uno">−</button>
              <span>${qty}</span>
              <button class="btn btn-ghost btn-sm" data-inc="${p.id}" aria-label="Añadir uno">+</button>
            </div>
            <strong>${money.format(p.price * qty)}</strong>
          </li>`).join("")}
      </ul>
      <div class="summary">
        <span>Total</span>
        <strong class="price">${money.format(Cart.total())}</strong>
      </div>
      <div class="actions">
        <button class="btn btn-ghost" id="clear">Vaciar carrito</button>
        <button class="btn" id="checkout">Realizar pedido</button>
      </div>
    </section>`;

  $app.querySelectorAll("[data-inc]").forEach((b) => {
    b.onclick = () => {
      Cart.add(items.find((i) => i.id === Number(b.dataset.inc)));
      viewCart();
    };
  });
  $app.querySelectorAll("[data-dec]").forEach((b) => {
    b.onclick = () => {
      Cart.removeOne(Number(b.dataset.dec));
      viewCart();
    };
  });

  $("#clear").onclick = () => {
    Cart.clear();
    viewCart();
  };

  $("#checkout").onclick = async (e) => {
    const button = e.currentTarget;
    button.disabled = true;
    try {
      await api("/orders", {
        method: "POST",
        body: { id: 0, products: items, total: Cart.total() },
      });
      Cart.clear();
      toast("¡Pedido realizado!");
      go("#/");
    } catch (err) {
      toast(err.message, "error");
      button.disabled = false;
    }
  };
}

/* ---------- Vistas: administración ---------- */
async function viewAdmin(tab) {
  const tabs = { productos: "Productos", pedidos: "Pedidos", usuarios: "Usuarios" };
  if (!tabs[tab]) return go("#/admin/productos");

  $app.innerHTML = `
    <h1>Administración</h1>
    <nav class="tabs">
      ${Object.entries(tabs).map(([key, label]) =>
        `<a href="#/admin/${key}" class="${key === tab ? "active" : ""}">${label}</a>`).join("")}
    </nav>
    <div id="panel"></div>`;

  const panel = $("#panel");
  if (tab === "pedidos") return adminOrders(panel);
  if (tab === "usuarios") return adminUsers(panel);
  return adminProducts(panel);
}

async function adminProducts(panel) {
  const products = await api("/products");

  panel.innerHTML = `
    <section class="card">
      <h2>Nuevo producto</h2>
      <form id="form" class="grid-form">
        <label>Título<input name="title" required></label>
        <label>Precio<input name="price" type="number" min="0" step="any" required></label>
        <label>Stock<input name="stock" type="number" min="0" step="1" required></label>
        <label class="span-2">Descripción<input name="description"></label>
        <button class="btn" type="submit">Crear producto</button>
      </form>
    </section>
    <section class="card">
      ${table(["Producto", "Precio", "Stock", ""], products.map((p) => [
        esc(p.title),
        money.format(p.price),
        p.stock,
        `<button class="btn btn-danger btn-sm" data-delete="${p.id}">Eliminar</button>`,
      ]))}
    </section>`;

  onSubmit($("#form"), async (d) => {
    await api("/products", {
      method: "POST",
      body: {
        id: 0,
        title: d.title,
        description: d.description || null,
        stock: Number(d.stock),
        price: Number(d.price),
      },
    });
    toast("Producto creado.");
    go("#/admin/productos");
  });

  bindDelete(panel, (id) => `/products/${id}`, "#/admin/productos");
}

async function adminOrders(panel) {
  const orders = await api("/orders");

  panel.innerHTML = `
    <section class="card">
      ${table(["Pedido", "Productos", "Total", ""], orders.map((o) => [
        `#${o.id}`,
        o.products.map((p) => esc(p.title)).join(", ") || "—",
        money.format(o.total),
        `<button class="btn btn-danger btn-sm" data-delete="${o.id}">Eliminar</button>`,
      ]))}
    </section>`;

  bindDelete(panel, (id) => `/orders/${id}`, "#/admin/pedidos");
}

async function adminUsers(panel) {
  const users = await api("/users");

  panel.innerHTML = `
    <section class="card">
      ${table(["Nombre", "Correo", "Teléfono", ""], users.map((u) => [
        esc(u.name),
        esc(u.mail),
        esc(u.phoneNumber),
        `<button class="btn btn-danger btn-sm" data-delete="${esc(u.mail)}">Eliminar</button>`,
      ]))}
    </section>`;

  bindDelete(panel, (mail) => `/users/${encodeURIComponent(mail)}`, "#/admin/usuarios");
}

/* ---------- Arranque ---------- */
window.addEventListener("hashchange", render);
render();
