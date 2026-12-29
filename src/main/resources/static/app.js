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

const STOCK_MESSAGE = "No hay suficientes unidades disponibles.";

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

/* ---------- Carrito (guardado en el servidor) ---------- */
const Cart = {
  state: null, // último Cart recibido del servidor: { id, user, items: [{ product, quantity }] }

  items() { return this.state?.items ?? []; },
  count() { return this.items().reduce((n, i) => n + i.quantity, 0); },
  // El backend no serializa `total` (es un getter sin campo), así que se calcula aquí.
  total() { return this.items().reduce((sum, i) => sum + i.product.price * i.quantity, 0); },

  async send(path, options) {
    this.state = await cartRequest(path, options);
    updateNav();
    return this.state;
  },

  load() { return this.send("/cart"); },
  add(productId, quantity = 1) {
    return this.send("/cart/items", { method: "POST", body: { productId, quantity } });
  },
  setQuantity(productId, quantity) {
    return this.send(`/cart/items/${productId}`, { method: "PUT", body: { quantity } });
  },
  remove(productId) {
    return this.send(`/cart/items/${productId}`, { method: "DELETE" });
  },
  clear() {
    return this.send("/cart", { method: "DELETE" });
  },
  reset() {
    this.state = null;
    updateNav();
  },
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

/* Las rutas de carrito y pedidos devuelven 409 solo por falta de stock */
async function cartRequest(path, options) {
  try {
    return await api(path, options);
  } catch (err) {
    if (err.status === 409) throw new ApiError(STOCK_MESSAGE, 409);
    throw err;
  }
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
  const cartLink = Session.isAdmin
      ? ""
      : `<a href="#/carrito">Carrito <span class="badge">${Cart.count()}</span></a>`;

  $nav.innerHTML = `
    <a href="#/">Catálogo</a>
    ${cartLink}
    ${Session.isAdmin ? `<a href="#/admin">Administración</a>` : ""}
    <button class="btn btn-ghost btn-sm" id="logout">Salir</button>`;
}

$nav.addEventListener("click", (e) => {
  if (e.target.id !== "logout") return;
  Session.clear();
  Cart.reset();
  toast("Sesión cerrada.");
  go("#/login");
});

async function render() {
  const [page = "", arg] = location.hash.replace(/^#\/?/, "").split("/");

  const publicPages = ["login", "register"];
  if (!publicPages.includes(page) && !Session.isLogged) {
    Session.clear();
    return go("#/login");
  }
  if (page === "admin" && !Session.isAdmin) return go("#/");
  if (page === "carrito" && Session.isAdmin) return go("#/admin");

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
  updateNav();
  try {
    if (Session.isLogged && !Session.isAdmin) await Cart.load();
    await view();
  } catch (e) {
    $app.innerHTML = `<section class="card"><p class="error">${esc(e.message)}</p></section>`;
  }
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
        <label>Nombre<input name="name" required minlength="2" maxlength="100" autocomplete="name"></label>
        <label>Correo<input name="email" type="email" required autocomplete="email"></label>
        <label>Teléfono<input name="phoneNumber" type="tel" required pattern="\\d{7,15}" title="Entre 7 y 15 dígitos" autocomplete="tel"></label>
        <label>Contraseña
          <input name="password" type="password" required minlength="8"
                 pattern="(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}"
                 title="Mínimo 8 caracteres, con mayúscula, minúscula y número"
                 autocomplete="new-password">
        </label>
        <p class="muted">Mínimo 8 caracteres, con mayúscula, minúscula y número.</p>
        <p class="error" hidden></p>
        <button class="btn" type="submit">Registrarme</button>
      </form>
      <p class="muted">¿Ya tienes cuenta? <a href="#/login">Inicia sesión</a></p>
    </section>`;

  onSubmit($("#form"), async (data) => {
    try {
      await api("/auth/register", { method: "POST", body: data, auth: false });
    } catch (err) {
      if (err.status === 409) throw new ApiError("Ya existe una cuenta con ese correo.", 409);
      throw err;
    }
    toast("Cuenta creada. Ya puedes iniciar sesión.");
    go("#/login");
  });
}

/* ---------- Vistas: tienda ---------- */
const productCard = (p) => `
  <article class="card product">
    <div>
      <div class="product-gallery" data-product-images="${p.id}"></div>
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
    grid.querySelectorAll("[data-product-images]").forEach((gallery) => {
      loadProductImages(gallery, gallery.dataset.productImages)
        .catch((err) => toast(err.message, "error"));
    });
  };

  grid.onclick = async (e) => {
    const btn = e.target.closest("[data-add]");
    if (!btn) return;
    const id = Number(btn.dataset.add);
    const product = products.find((p) => p.id === id);

    btn.disabled = true;
    try {
      await Cart.add(id);
      toast(`${product.title} añadido al carrito.`);
    } catch (err) {
      toast(err.message, "error");
    } finally {
      btn.disabled = false;
    }
  };

  $("#search").addEventListener("input", (e) => draw(e.target.value));
  draw();
}

async function viewProduct(id) {
  const p = await api(`/products/${Number(id)}`);
  $app.innerHTML = `
    <a class="back" href="#/">← Volver al catálogo</a>
    <article class="card">
      <div class="product-gallery product-gallery-detail" data-product-images="${p.id}"></div>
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
  loadProductImages($(".product-gallery"), p.id, true).catch((err) => toast(err.message, "error"));

  const add = $("#add");
  if (add) add.onclick = async () => {
    add.disabled = true;
    try {
      await Cart.add(p.id);
      toast(`${p.title} añadido al carrito.`);
    } catch (err) {
      toast(err.message, "error");
    } finally {
      add.disabled = false;
    }
  };
}

/* ---------- Vistas: carrito ---------- */
function viewCart() {
  const items = Cart.items();

  if (!items.length) {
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
        ${items.map(({ product: p, quantity: qty }) => `
          <li class="line">
            <div>
              <strong>${esc(p.title)}</strong>
              <div class="muted">${money.format(p.price)} c/u · ${p.stock} disponibles</div>
            </div>
            <div class="line-side">
              <div class="qty">
                <button class="btn btn-ghost btn-sm" data-dec="${p.id}" aria-label="Quitar uno">−</button>
                <span>${qty}</span>
                <button class="btn btn-ghost btn-sm" data-inc="${p.id}" aria-label="Añadir uno"
                        ${qty >= p.stock ? "disabled" : ""}>+</button>
              </div>
              <strong class="subtotal">${money.format(p.price * qty)}</strong>
              <button class="btn btn-danger btn-sm" data-remove="${p.id}">Quitar</button>
            </div>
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

  const itemOf = (id) => Cart.items().find((i) => i.product.id === id);

  // Ejecuta una acción sobre el carrito y vuelve a pintarlo con el estado del servidor
  const run = async (button, action) => {
    button.disabled = true;
    try {
      await action();
    } catch (err) {
      toast(err.message, "error");
    }
    viewCart();
  };

  $app.querySelectorAll("[data-inc]").forEach((b) => {
    const id = Number(b.dataset.inc);
    b.onclick = () => run(b, () => Cart.setQuantity(id, itemOf(id).quantity + 1));
  });

  $app.querySelectorAll("[data-dec]").forEach((b) => {
    const id = Number(b.dataset.dec);
    b.onclick = () => {
      const qty = itemOf(id).quantity;
      run(b, () => (qty > 1 ? Cart.setQuantity(id, qty - 1) : Cart.remove(id)));
    };
  });

  $app.querySelectorAll("[data-remove]").forEach((b) => {
    const id = Number(b.dataset.remove);
    b.onclick = () => run(b, () => Cart.remove(id));
  });

  $("#clear").onclick = (e) => {
    if (!confirm("¿Vaciar todo el carrito?")) return;
    run(e.currentTarget, () => Cart.clear());
  };

  $("#checkout").onclick = (e) => checkout(e.currentTarget);
}

async function checkout(button) {
  button.disabled = true;
  try {
    await cartRequest("/orders", {
      method: "POST",
      body: {
        items: Cart.items().map((i) => ({ productId: i.product.id, quantity: i.quantity })),
      },
    });
  } catch (err) {
    toast(err.message, "error");
    button.disabled = false;
    return;
  }

  // El pedido ya está creado: ahora se vacía el carrito en el servidor.
  await Cart.clear().catch(() => {});
  toast("¡Pedido realizado!");
  go("#/");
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
        <label>Título<input name="title" required maxlength="100"></label>
        <label>Precio<input name="price" type="number" min="0.01" step="any" required></label>
        <label>Stock<input name="stock" type="number" min="0" step="1" required></label>
        <label class="span-2">Descripción<input name="description"></label>
        <button class="btn" type="submit">Crear producto</button>
      </form>
    </section>
    <section class="card">
      ${table(["Producto", "Precio", "Stock", "Imágenes", ""], products.map((p) => [
    esc(p.title),
    money.format(p.price),
    p.stock,
    `<div class="admin-product-images" data-admin-images="${p.id}">
       <label class="image-upload">Agregar WebP<input data-image-upload="${p.id}" type="file" accept=".webp,image/webp" multiple></label>
       <div class="admin-image-list" data-admin-image-list="${p.id}"><span class="muted">Cargando imágenes…</span></div>
     </div>`,
    `<button class="btn btn-danger btn-sm" data-delete="${p.id}">Eliminar</button>`,
  ]))}
    </section>`;

  panel.querySelectorAll("[data-admin-images]").forEach((container) => {
    loadAdminProductImages(container, container.dataset.adminImages)
      .catch((err) => toast(err.message, "error"));
  });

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

  panel.onchange = async (e) => {
    const input = e.target.closest("[data-image-upload]");
    if (!input || !input.files?.length) return;

    try {
      await uploadProductImages(input.dataset.imageUpload, [...input.files]);
      toast("Imágenes agregadas en el orden seleccionado.");
      await adminProducts(panel);
    } catch (err) {
      toast(err.message, "error");
    } finally {
      input.value = "";
    }
  };

  panel.onclick = async (e) => {
    const button = e.target.closest("[data-move-image]");
    if (!button) return;

    const container = button.closest("[data-admin-images]");
    const positions = [...container.querySelectorAll("[data-admin-image-item]")]
      .map((item) => Number(item.dataset.imagePosition));
    const currentIndex = positions.indexOf(Number(button.dataset.movePosition));
    const targetIndex = currentIndex + Number(button.dataset.moveImage);
    if (currentIndex < 0 || targetIndex < 0 || targetIndex >= positions.length) return;

    [positions[currentIndex], positions[targetIndex]] = [positions[targetIndex], positions[currentIndex]];
    button.disabled = true;
    try {
      await api(`/products/${Number(container.dataset.adminImages)}/images/order`, {
        method: "PUT",
        body: positions,
      });
      await loadAdminProductImages(container, container.dataset.adminImages);
      toast("Orden de imágenes actualizado.");
    } catch (err) {
      toast(err.message, "error");
      await loadAdminProductImages(container, container.dataset.adminImages);
    }
  };

  bindDelete(panel, (id) => `/products/${id}`, "#/admin/productos");
}

async function loadAdminProductImages(container, productId) {
  const positions = await api(`/products/${Number(productId)}/images`, { auth: false });
  if (!container.isConnected) return;
  const list = container.querySelector("[data-admin-image-list]");
  list.innerHTML = positions.length
      ? positions.map((position, index) => `
          <div class="admin-image-item" data-admin-image-item data-image-position="${position}">
            <img src="/products/${Number(productId)}/images/${position}" alt="Imagen ${index + 1}">
            <span>Imagen ${index + 1}</span>
            <div class="admin-image-actions">
              <button class="btn btn-sm" type="button" data-move-image="-1" data-move-position="${position}"
                      aria-label="Mover imagen ${index + 1} hacia arriba" ${index === 0 ? "disabled" : ""}>↑</button>
              <button class="btn btn-sm" type="button" data-move-image="1" data-move-position="${position}"
                      aria-label="Mover imagen ${index + 1} hacia abajo" ${index === positions.length - 1 ? "disabled" : ""}>↓</button>
            </div>
          </div>`).join("")
      : `<span class="muted">Todavía no hay imágenes.</span>`;
}

async function loadProductImages(gallery, productId, carousel = false) {
  const positions = await api(`/products/${Number(productId)}/images`, { auth: false });
  if (!gallery.isConnected) return;
  const firstPosition = positions[0];
  if (firstPosition === undefined) {
    gallery.hidden = true;
    return;
  }

  if (!carousel || positions.length === 1) {
    gallery.innerHTML = `<img class="product-image" src="/products/${Number(productId)}/images/${firstPosition}"
         alt="Imagen del producto" onerror="this.hidden=true">`;
    return;
  }

  gallery.innerHTML = `
    <div class="product-carousel" data-product-id="${Number(productId)}">
      <img class="product-image" src="/products/${Number(productId)}/images/${firstPosition}"
           alt="Imagen 1 de ${positions.length}" onerror="this.hidden=true">
      <button class="carousel-arrow carousel-previous" type="button" aria-label="Imagen anterior">‹</button>
      <button class="carousel-arrow carousel-next" type="button" aria-label="Imagen siguiente">›</button>
      <span class="carousel-count" aria-live="polite">1 / ${positions.length}</span>
    </div>`;
  const carouselElement = $(".product-carousel", gallery);
  const image = carouselElement.querySelector("img");
  const count = carouselElement.querySelector(".carousel-count");
  let current = 0;
  const showImage = (index) => {
    current = (index + positions.length) % positions.length;
    image.src = `/products/${Number(productId)}/images/${positions[current]}`;
    image.alt = `Imagen ${current + 1} de ${positions.length}`;
    count.textContent = `${current + 1} / ${positions.length}`;
  };
  carouselElement.querySelector(".carousel-previous").onclick = () => showImage(current - 1);
  carouselElement.querySelector(".carousel-next").onclick = () => showImage(current + 1);
}

async function uploadProductImages(productId, files) {
  const headers = {};
  if (Session.token) headers.Authorization = `Bearer ${Session.token}`;
  for (const file of files) {
    const form = new FormData();
    form.append("image", file);

    const response = await fetch(`${CONFIG.apiBase}/products/${Number(productId)}/image`, {
      method: "POST",
      headers,
      body: form,
    });
    if (!response.ok) {
      const message = MESSAGES[response.status] ?? "No se pudieron subir las imágenes.";
      throw new ApiError(message, response.status);
    }
  }
}

async function adminOrders(panel) {
  const orders = await api("/orders");

  panel.innerHTML = `
    <section class="card">
      ${table(["Pedido", "Fecha", "Productos", "Total", ""], orders.map((o) => [
    `#${o.id}`,
    esc(new Date(o.createdAt).toLocaleString(CONFIG.locale)),
    o.orderItems.map((i) => `${esc(i.product.title)} × ${i.quantity}`).join(", ") || "—",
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
      ${table(["Nombre", "Correo", ""], users.map((u) => [
    esc(u.name),
    esc(u.mail),
    `<button class="btn btn-danger btn-sm" data-delete="${esc(u.mail)}">Eliminar</button>`,
  ]))}
    </section>`;

  bindDelete(panel, (mail) => `/users/${encodeURIComponent(mail)}`, "#/admin/usuarios");
}

/* ---------- Arranque ---------- */
localStorage.removeItem("cart"); // restos del carrito antiguo guardado en el navegador
window.addEventListener("hashchange", render);
render();