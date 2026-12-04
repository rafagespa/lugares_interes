<script setup>
import { computed, onMounted, reactive, ref } from "vue";
import PlaceMap from "./PlaceMap.vue";

const token = ref(localStorage.getItem("lugares_token") || "");
const signedIn = ref(false);
const forbidden = ref(false);
const activeScreen = ref("places");
const placeTab = ref("map");
const accessTab = ref("users");
const search = ref("");
const places = ref([]);
const categories = ref([]);
const users = ref([]);
const roles = ref([]);
const permissions = ref([]);
const username = ref("");
const password = ref("");
const loginError = ref("");
const pageError = ref("");
const busy = ref(false);
const editorKind = ref("");
const editorId = ref(null);
const editorError = ref("");
const form = reactive({});

const filteredPlaces = computed(() => {
  const query = search.value.trim().toLocaleLowerCase();
  if (!query) return places.value;
  return places.value.filter((place) =>
    `${place.nombre} ${place.descripcion}`.toLocaleLowerCase().includes(query),
  );
});

const editorTitle = computed(() => {
  const labels = {
    lugar: "lugar",
    categoria: "categoría",
    usuario: "usuario",
    rol: "rol",
    permiso: "permiso",
  };
  const label = labels[editorKind.value] || "";
  return `${editorId.value ? "Editar" : "Nuevo"} ${label}`;
});

async function api(path, options = {}) {
  const headers = new Headers(options.headers || {});
  if (token.value) headers.set("Authorization", `Bearer ${token.value}`);
  if (options.body !== undefined) headers.set("Content-Type", "application/json");

  const response = await fetch(`/api${path}`, {
    ...options,
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  });
  if (!response.ok) {
    if (response.status === 401) {
      signOut();
      throw new Error("Tu sesión ha caducado. Inicia sesión de nuevo.");
    }
    if (response.status === 403) {
      forbidden.value = true;
      throw new Error("No tienes permiso para acceder a esta sección.");
    }
    let message = `La solicitud ha fallado (${response.status}).`;
    try {
      const body = await response.json();
      if (body.error) message = body.error;
      else if (body.message) message = body.message;
    } catch {
      // Keep the HTTP status message when the server does not return JSON.
    }
    throw new Error(message);
  }
  if (response.status === 204) return null;
  return response.json();
}

function signOut() {
  localStorage.removeItem("lugares_token");
  token.value = "";
  signedIn.value = false;
  forbidden.value = false;
  activeScreen.value = "places";
  places.value = [];
  categories.value = [];
  users.value = [];
  roles.value = [];
  permissions.value = [];
}

async function loadPlaces() {
  places.value = await api("/lugares");
}

async function login() {
  busy.value = true;
  loginError.value = "";
  try {
    const result = await api("/auth/login", {
      method: "POST",
      body: { username: username.value, password: password.value },
    });
    token.value = result.token;
    localStorage.setItem("lugares_token", result.token);
    signedIn.value = true;
    await loadPlaces();
    password.value = "";
  } catch (error) {
    loginError.value = error instanceof Error ? error.message : "No se pudo iniciar sesión.";
    if (forbidden.value) pageError.value = loginError.value;
  } finally {
    busy.value = false;
  }
}

async function setScreen(screen) {
  activeScreen.value = screen;
  pageError.value = "";
  try {
    if (screen === "places") await loadPlaces();
    if (screen === "manage-places") {
      const [placeList, categoryList] = await Promise.all([
        api("/lugares"),
        api("/categorias"),
      ]);
      places.value = placeList;
      categories.value = categoryList;
    }
    if (screen === "categories") categories.value = await api("/categorias");
    if (screen === "access") {
      const [userList, roleList, permissionList] = await Promise.all([
        api("/usuarios"),
        api("/roles"),
        api("/permisos"),
      ]);
      users.value = userList;
      roles.value = roleList;
      permissions.value = permissionList;
    }
  } catch (error) {
    pageError.value = error instanceof Error ? error.message : "No se pudo cargar la sección.";
  }
}

function listFor(kind) {
  return {
    lugar: places.value,
    categoria: categories.value,
    usuario: users.value,
    rol: roles.value,
    permiso: permissions.value,
  }[kind];
}

function openEditor(kind, item = null) {
  editorKind.value = kind;
  editorId.value = item?.id ?? null;
  editorError.value = "";
  const defaults = {
    lugar: {
      nombre: item?.nombre || "",
      descripcion: item?.descripcion || "",
      latitud: item?.latitud ?? "",
      longitud: item?.longitud ?? "",
      categoriaId: item?.categoriaId ? String(item.categoriaId) : "",
    },
    categoria: { nombre: item?.nombre || "" },
    usuario: {
      nombre: item?.nombre || "",
      password: "",
      rolIds: item?.roles?.map((role) => role.id) || [],
    },
    rol: {
      nombre: item?.nombre || "",
      permisoIds: item?.permisos?.map((permission) => permission.id) || [],
    },
    permiso: { nombre: item?.nombre || "" },
  };
  Object.keys(form).forEach((key) => delete form[key]);
  Object.assign(form, defaults[kind]);
}

function closeEditor() {
  editorKind.value = "";
  editorId.value = null;
  editorError.value = "";
}

async function saveEditor() {
  busy.value = true;
  editorError.value = "";
  try {
    const paths = {
      lugar: "/lugares",
      categoria: "/categorias",
      usuario: "/usuarios",
      rol: "/roles",
      permiso: "/permisos",
    };
    const payload = { ...form };
    if (editorKind.value === "lugar") {
      payload.latitud = Number(payload.latitud);
      payload.longitud = Number(payload.longitud);
      payload.categoriaId = Number(payload.categoriaId);
    }
    if (editorKind.value === "usuario") {
      payload.rolIds = payload.rolIds.map(Number);
      if (!payload.password) delete payload.password;
    }
    if (editorKind.value === "rol") payload.permisoIds = payload.permisoIds.map(Number);

    const path = `${paths[editorKind.value]}${editorId.value ? `/${editorId.value}` : ""}`;
    await api(path, { method: editorId.value ? "PUT" : "POST", body: payload });
    const kind = editorKind.value;
    closeEditor();
    if (kind === "lugar") await loadPlaces();
    else if (kind === "categoria") categories.value = await api("/categorias");
    else {
      const [userList, roleList, permissionList] = await Promise.all([
        api("/usuarios"),
        api("/roles"),
        api("/permisos"),
      ]);
      users.value = userList;
      roles.value = roleList;
      permissions.value = permissionList;
    }
  } catch (error) {
    const message = error instanceof Error ? error.message : "No se pudo guardar.";
    if (editorKind.value) editorError.value = message;
    else pageError.value = message;
  } finally {
    busy.value = false;
  }
}

async function deleteItem(kind, item) {
  if (!window.confirm(`¿Eliminar "${item.nombre}"? Esta acción no se puede deshacer.`)) return;
  pageError.value = "";
  const paths = {
    lugar: "/lugares",
    categoria: "/categorias",
    usuario: "/usuarios",
    rol: "/roles",
    permiso: "/permisos",
  };
  try {
    await api(`${paths[kind]}/${item.id}`, { method: "DELETE" });
    if (kind === "lugar") await loadPlaces();
    else if (kind === "categoria") categories.value = await api("/categorias");
    else {
      const [userList, roleList, permissionList] = await Promise.all([
        api("/usuarios"),
        api("/roles"),
        api("/permisos"),
      ]);
      users.value = userList;
      roles.value = roleList;
      permissions.value = permissionList;
    }
  } catch (error) {
    pageError.value = error instanceof Error ? error.message : "No se pudo eliminar.";
  }
}

function roleNames(user) {
  return user.roles.map((role) => role.nombre).join(", ") || "Sin roles";
}

function permissionNames(role) {
  return role.permisos.map((permission) => permission.nombre).join(", ") || "Sin permisos";
}

onMounted(async () => {
  if (!token.value) return;
  signedIn.value = true;
  try {
    await loadPlaces();
  } catch (error) {
    const message = error instanceof Error ? error.message : "No se pudo cargar.";
    if (forbidden.value) pageError.value = message;
    else loginError.value = message;
  }
});
</script>

<template>
  <main v-if="forbidden" class="forbidden-page">
    <div class="forbidden-card">
      <svg class="forbidden-art" viewBox="0 0 280 210" role="img" aria-label="Acceso denegado">
        <circle cx="140" cy="104" r="87" fill="#eef2ff" />
        <path d="M75 145h130M92 145V86l48-30 48 30v59" fill="none" stroke="#6672dc" stroke-width="8" stroke-linecap="round" stroke-linejoin="round" />
        <rect x="119" y="104" width="42" height="41" rx="8" fill="#fff" stroke="#6672dc" stroke-width="6" />
        <path d="M128 104V91a12 12 0 0 1 24 0v13m-12 15v9" fill="none" stroke="#6672dc" stroke-width="6" stroke-linecap="round" />
        <circle cx="66" cy="61" r="7" fill="#f3a978" />
        <circle cx="214" cy="126" r="6" fill="#f3a978" />
      </svg>
      <span class="eyebrow">403 · ACCESO RESTRINGIDO</span>
      <h1>No tienes permiso</h1>
      <p>Tu cuenta no tiene acceso a esta sección. Contacta con una persona administradora si crees que es un error.</p>
      <div class="forbidden-actions"><button class="button button-quiet" @click="signOut">Cerrar sesión</button><button class="button button-primary" @click="forbidden = false">Volver a la aplicación</button></div>
    </div>
  </main>

  <main v-else-if="!signedIn" class="login-page">
    <section class="login-visual">
      <div class="brand brand-light"><span class="brand-mark">L</span> Lugares</div>
      <div class="visual-copy">
        <span class="eyebrow">DESCUBRE TU ENTORNO</span>
        <h1>Encuentra los lugares que hacen especial cada sitio.</h1>
        <p>Un espacio para explorar, organizar y compartir puntos de interés.</p>
      </div>
      <div class="visual-coordinate">39° 28′ 03.0″ N&nbsp;&nbsp; 0° 22′ 37.4″ W</div>
    </section>
    <section class="login-panel">
      <form class="login-form" @submit.prevent="login">
        <div class="brand"><span class="brand-mark">L</span> Lugares</div>
        <span class="eyebrow">BIENVENIDO/A</span>
        <h2>Inicia sesión</h2>
        <p class="muted">Introduce tus credenciales para continuar.</p>
        <label for="username">Usuario</label>
        <input id="username" v-model="username" autocomplete="username" required autofocus placeholder="Tu usuario" />
        <label for="password">Contraseña</label>
        <input id="password" v-model="password" type="password" autocomplete="current-password" required placeholder="Tu contraseña" />
        <p v-if="loginError" class="error-message" role="alert">{{ loginError }}</p>
        <button class="button button-primary login-button" :disabled="busy">
          {{ busy ? "Conectando…" : "Entrar" }} <span aria-hidden="true">→</span>
        </button>
        <p class="login-footnote">Accede con la cuenta proporcionada por tu administrador.</p>
      </form>
    </section>
  </main>

  <div v-else class="app-shell">
    <aside class="sidebar">
      <a class="brand sidebar-brand" href="#" @click.prevent="setScreen('places')">
        <span class="brand-mark">L</span> Lugares
      </a>
      <div class="nav-label">ESPACIO DE TRABAJO</div>
      <nav class="main-nav" aria-label="Navegación principal">
        <button :class="{ active: activeScreen === 'places' }" @click="setScreen('places')">
          <span class="nav-icon">⌖</span> Explorar lugares
        </button>
        <div class="nav-label nav-label-spaced">GESTIÓN</div>
        <button :class="{ active: activeScreen === 'manage-places' }" @click="setScreen('manage-places')">
          <span class="nav-icon">◇</span> Lugares
        </button>
        <button :class="{ active: activeScreen === 'categories' }" @click="setScreen('categories')">
          <span class="nav-icon">▦</span> Categorías
        </button>
        <button :class="{ active: activeScreen === 'access' }" @click="setScreen('access')">
          <span class="nav-icon">♙</span> Usuarios y permisos
        </button>
      </nav>
      <div class="sidebar-bottom">
        <div class="account-chip"><span class="avatar">{{ username.charAt(0).toUpperCase() || "U" }}</span><span class="account-name">{{ username || "Usuario" }}</span></div>
        <button class="signout-button" aria-label="Cerrar sesión" title="Cerrar sesión" @click="signOut">↪</button>
      </div>
    </aside>

    <section class="workspace">
      <header class="topbar">
        <div class="breadcrumbs">Lugares <span>/</span> <strong>{{ activeScreen === "places" ? "Explorar" : activeScreen === "manage-places" ? "Gestión de lugares" : activeScreen === "categories" ? "Categorías" : "Usuarios y permisos" }}</strong></div>
        <div class="topbar-right"><span class="status-dot"></span> Conectado</div>
      </header>

      <main class="content">
        <template v-if="activeScreen === 'places'">
          <div class="page-heading heading-with-action">
            <div><span class="eyebrow">EXPLORAR</span><h1>Descubre lugares</h1><p>Explora puntos de interés y encuentra tu próximo destino.</p></div>
            <span class="result-count">{{ filteredPlaces.length }} lugares</span>
          </div>
          <div class="search-wrap"><span class="search-icon">⌕</span><input v-model="search" aria-label="Buscar lugares" placeholder="Busca por nombre o descripción…" /><kbd>⌘ K</kbd></div>
          <div class="tabs" role="tablist" aria-label="Vista de lugares">
            <button role="tab" :aria-selected="placeTab === 'map'" :class="{ selected: placeTab === 'map' }" @click="placeTab = 'map'"><span>⌖</span> Mapa</button>
            <button role="tab" :aria-selected="placeTab === 'list'" :class="{ selected: placeTab === 'list' }" @click="placeTab = 'list'"><span>☷</span> Lista <span class="tab-count">{{ filteredPlaces.length }}</span></button>
          </div>
          <div v-if="pageError" class="inline-error" role="alert">{{ pageError }}</div>
          <PlaceMap v-if="placeTab === 'map'" :places="filteredPlaces" />
          <section v-else class="panel place-list-panel">
            <div v-if="!filteredPlaces.length" class="empty-state"><span class="empty-icon">⌖</span><h3>No hay lugares</h3><p>Prueba otra búsqueda o vuelve a intentarlo más tarde.</p></div>
            <article v-for="place in filteredPlaces" :key="place.id" class="place-row">
              <div class="place-pin">⌖</div><div class="place-copy"><div class="place-title-line"><h3>{{ place.nombre }}</h3><span class="category-pill">{{ place.categoriaNombre }}</span></div><p>{{ place.descripcion }}</p><span class="coordinates">{{ place.latitud.toFixed(4) }}, {{ place.longitud.toFixed(4) }}</span></div>
            </article>
          </section>
        </template>

        <template v-else-if="activeScreen === 'manage-places'">
          <div class="page-heading heading-with-action">
            <div><span class="eyebrow">GESTIÓN</span><h1>Lugares</h1><p>Crea, actualiza y organiza los puntos de interés.</p></div>
            <button class="button button-primary" @click="openEditor('lugar')"><span>＋</span> Nuevo lugar</button>
          </div>
          <div v-if="pageError" class="inline-error" role="alert">{{ pageError }}</div>
          <section class="panel table-panel">
            <div class="table-toolbar"><strong>{{ places.length }} lugares</strong><span>Administración de puntos de interés</span></div>
            <div class="table-scroll"><table><thead><tr><th>LUGAR</th><th>CATEGORÍA</th><th>COORDENADAS</th><th class="actions-heading">ACCIONES</th></tr></thead>
              <tbody><tr v-for="place in places" :key="place.id"><td><strong>{{ place.nombre }}</strong><small>{{ place.descripcion }}</small></td><td><span class="category-pill">{{ place.categoriaNombre }}</span></td><td class="coordinates">{{ place.latitud.toFixed(4) }}, {{ place.longitud.toFixed(4) }}</td><td class="row-actions"><button class="icon-button" :aria-label="`Editar ${place.nombre}`" @click="openEditor('lugar', place)">✎</button><button class="icon-button danger-action" :aria-label="`Eliminar ${place.nombre}`" @click="deleteItem('lugar', place)">⌫</button></td></tr>
                <tr v-if="!places.length"><td colspan="4" class="table-empty">Todavía no hay lugares.</td></tr></tbody></table></div>
          </section>
        </template>

        <template v-else-if="activeScreen === 'categories'">
          <div class="page-heading heading-with-action">
            <div><span class="eyebrow">GESTIÓN</span><h1>Categorías</h1><p>Clasifica los lugares para que sea fácil encontrarlos.</p></div>
            <button class="button button-primary" @click="openEditor('categoria')"><span>＋</span> Nueva categoría</button>
          </div>
          <div v-if="pageError" class="inline-error" role="alert">{{ pageError }}</div>
          <section class="panel table-panel">
            <div class="table-toolbar"><strong>{{ categories.length }} categorías</strong><span>Organización del catálogo</span></div>
            <div class="table-scroll"><table><thead><tr><th>CATEGORÍA</th><th>ID</th><th class="actions-heading">ACCIONES</th></tr></thead>
              <tbody><tr v-for="category in categories" :key="category.id"><td><strong>{{ category.nombre }}</strong></td><td class="coordinates">#{{ category.id }}</td><td class="row-actions"><button class="icon-button" :aria-label="`Editar ${category.nombre}`" @click="openEditor('categoria', category)">✎</button><button class="icon-button danger-action" :aria-label="`Eliminar ${category.nombre}`" @click="deleteItem('categoria', category)">⌫</button></td></tr>
                <tr v-if="!categories.length"><td colspan="3" class="table-empty">Todavía no hay categorías.</td></tr></tbody></table></div>
          </section>
        </template>

        <template v-else-if="activeScreen === 'access'">
          <div class="page-heading"><span class="eyebrow">ADMINISTRACIÓN</span><h1>Usuarios y permisos</h1><p>Controla quién puede acceder y qué acciones tiene permitidas.</p></div>
          <div class="tabs access-tabs" role="tablist" aria-label="Administrar acceso">
            <button role="tab" :aria-selected="accessTab === 'users'" :class="{ selected: accessTab === 'users' }" @click="accessTab = 'users'">Usuarios <span class="tab-count">{{ users.length }}</span></button>
            <button role="tab" :aria-selected="accessTab === 'roles'" :class="{ selected: accessTab === 'roles' }" @click="accessTab = 'roles'">Roles <span class="tab-count">{{ roles.length }}</span></button>
            <button role="tab" :aria-selected="accessTab === 'permissions'" :class="{ selected: accessTab === 'permissions' }" @click="accessTab = 'permissions'">Permisos <span class="tab-count">{{ permissions.length }}</span></button>
          </div>
          <div v-if="pageError" class="inline-error" role="alert">{{ pageError }}</div>
          <section class="panel table-panel">
            <div class="table-toolbar"><strong>{{ accessTab === "users" ? "Usuarios" : accessTab === "roles" ? "Roles" : "Permisos" }}</strong><button class="button button-primary button-small" @click="openEditor(accessTab === 'users' ? 'usuario' : accessTab === 'roles' ? 'rol' : 'permiso')"><span>＋</span> Nuevo</button></div>
            <div class="table-scroll">
              <table v-if="accessTab === 'users'"><thead><tr><th>USUARIO</th><th>ROLES ASIGNADOS</th><th class="actions-heading">ACCIONES</th></tr></thead><tbody>
                <tr v-for="user in users" :key="user.id"><td><strong>{{ user.nombre }}</strong><small>Cuenta #{{ user.id }}</small></td><td>{{ roleNames(user) }}</td><td class="row-actions"><button class="icon-button" :aria-label="`Editar ${user.nombre}`" @click="openEditor('usuario', user)">✎</button><button class="icon-button danger-action" :aria-label="`Eliminar ${user.nombre}`" @click="deleteItem('usuario', user)">⌫</button></td></tr>
                <tr v-if="!users.length"><td colspan="3" class="table-empty">Todavía no hay usuarios.</td></tr></tbody></table>
              <table v-else-if="accessTab === 'roles'"><thead><tr><th>ROL</th><th>PERMISOS</th><th class="actions-heading">ACCIONES</th></tr></thead><tbody>
                <tr v-for="role in roles" :key="role.id"><td><strong>{{ role.nombre }}</strong><small>Rol #{{ role.id }}</small></td><td><span v-for="permission in role.permisos" :key="permission.id" class="category-pill permission-pill">{{ permission.nombre }}</span><span v-if="!role.permisos.length">Sin permisos</span></td><td class="row-actions"><button class="icon-button" :aria-label="`Editar ${role.nombre}`" @click="openEditor('rol', role)">✎</button><button class="icon-button danger-action" :aria-label="`Eliminar ${role.nombre}`" @click="deleteItem('rol', role)">⌫</button></td></tr>
                <tr v-if="!roles.length"><td colspan="3" class="table-empty">Todavía no hay roles.</td></tr></tbody></table>
              <table v-else><thead><tr><th>PERMISO</th><th>DESCRIPCIÓN</th><th class="actions-heading">ACCIONES</th></tr></thead><tbody>
                <tr v-for="permission in permissions" :key="permission.id"><td><strong>{{ permission.nombre }}</strong><small>Permiso #{{ permission.id }}</small></td><td>{{ permission.nombre === "manage" ? "Administrar categorías, usuarios, roles y permisos." : permission.nombre === "read lugares" ? "Consultar los lugares y sus categorías." : permission.nombre === "write lugares" ? "Crear, editar y eliminar lugares." : "Permiso asignable a los roles." }}</td><td class="row-actions"><button class="icon-button" :aria-label="`Editar ${permission.nombre}`" @click="openEditor('permiso', permission)">✎</button><button class="icon-button danger-action" :aria-label="`Eliminar ${permission.nombre}`" @click="deleteItem('permiso', permission)">⌫</button></td></tr>
                <tr v-if="!permissions.length"><td colspan="3" class="table-empty">Todavía no hay permisos.</td></tr></tbody></table>
            </div>
          </section>
        </template>
      </main>
    </section>

    <div v-if="editorKind" class="modal-backdrop" @click.self="closeEditor">
      <form class="editor-modal" @submit.prevent="saveEditor">
        <div class="modal-heading"><div><span class="eyebrow">GESTIÓN</span><h2>{{ editorTitle }}</h2></div><button type="button" class="close-button" aria-label="Cerrar" @click="closeEditor">×</button></div>
        <div class="modal-fields">
          <label for="item-name">{{ editorKind === "usuario" ? "Nombre de usuario" : "Nombre" }}</label>
          <input id="item-name" v-model="form.nombre" required maxlength="200" autofocus />
          <template v-if="editorKind === 'lugar'">
            <label for="item-description">Descripción</label><textarea id="item-description" v-model="form.descripcion" required maxlength="4000" rows="3"></textarea>
            <div class="field-pair"><div><label for="item-latitude">Latitud</label><input id="item-latitude" v-model="form.latitud" type="number" min="-90" max="90" step="any" required /></div><div><label for="item-longitude">Longitud</label><input id="item-longitude" v-model="form.longitud" type="number" min="-180" max="180" step="any" required /></div></div>
            <label for="item-category">Categoría</label><select id="item-category" v-model="form.categoriaId" required><option disabled value="">Selecciona una categoría</option><option v-for="category in categories" :key="category.id" :value="String(category.id)">{{ category.nombre }}</option></select>
          </template>
          <template v-if="editorKind === 'usuario'">
            <label for="item-password">Contraseña {{ editorId ? "(dejar en blanco para mantenerla)" : "" }}</label><input id="item-password" v-model="form.password" type="password" :required="!editorId" minlength="8" maxlength="100" autocomplete="new-password" />
            <label for="item-roles">Roles</label><select id="item-roles" v-model="form.rolIds" multiple size="4"><option v-for="role in roles" :key="role.id" :value="role.id">{{ role.nombre }}</option></select><small class="field-hint">Mantén Ctrl (Windows/Linux) o ⌘ (Mac) para elegir varios roles.</small>
          </template>
          <template v-if="editorKind === 'rol'">
            <label for="item-permissions">Permisos</label><select id="item-permissions" v-model="form.permisoIds" multiple size="5"><option v-for="permission in permissions" :key="permission.id" :value="permission.id">{{ permission.nombre }}</option></select><small class="field-hint">Incluye “manage” para permitir administrar usuarios, roles y permisos.</small>
          </template>
        </div>
        <p v-if="editorError" class="error-message" role="alert">{{ editorError }}</p>
        <div class="modal-actions"><button type="button" class="button button-quiet" @click="closeEditor">Cancelar</button><button class="button button-primary" :disabled="busy">{{ busy ? "Guardando…" : "Guardar cambios" }}</button></div>
      </form>
    </div>
  </div>
</template>

<style>
:root{font-family:Inter,ui-sans-serif,system-ui,-apple-system,BlinkMacSystemFont,"Segoe UI",sans-serif;color:#20243a;background:#f7f8fc;font-synthesis:none;text-rendering:optimizeLegibility;font-weight:400;font-size:14px;font-smooth:always}
*{box-sizing:border-box}
body{margin:0;min-width:320px;min-height:100vh}
button,input,textarea,select{font:inherit}
button{cursor:pointer}
button:disabled{opacity:.65;cursor:wait}
.app-shell{min-height:100vh}
.sidebar{position:fixed;inset:0 auto 0 0;width:248px;background:#fff;border-right:1px solid #eaecf2;padding:25px 16px 16px;display:flex;flex-direction:column;z-index:2}
.brand{display:flex;align-items:center;gap:10px;font:800 19px Manrope,sans-serif;letter-spacing:-.7px;color:#232741;text-decoration:none}
.brand-mark{width:32px;height:32px;border-radius:10px;display:inline-grid;place-items:center;background:#6369db;color:#fff;font:800 17px Manrope,sans-serif;box-shadow:0 5px 12px #6369db38}
.sidebar-brand{padding:0 10px 43px}
.nav-label{padding:0 12px;color:#9da2b3;font-size:10px;letter-spacing:1.05px;font-weight:700}
.main-nav{display:grid;gap:5px;margin-top:13px}
.main-nav button{height:42px;width:100%;border:0;border-radius:8px;padding:0 12px;background:transparent;color:#666b7d;text-align:left;font-size:13px;font-weight:500;display:flex;align-items:center;gap:12px}
.main-nav button:hover{background:#f6f7fb;color:#323750}
.main-nav button.active{background:#f0f1ff;color:#5259c8;font-weight:700}
.nav-icon{font-size:19px;width:19px;text-align:center;line-height:1}
.nav-label-spaced{margin-top:22px}
.sidebar-bottom{margin-top:auto;border-top:1px solid #eff0f4;padding:16px 2px 0;display:flex;align-items:center;justify-content:space-between}
.account-chip{display:flex;align-items:center;gap:10px;min-width:0}
.avatar{width:32px;height:32px;display:grid;place-items:center;border-radius:50%;background:#eef0ff;color:#565dcc;font-weight:700}
.account-name{overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:145px;font-weight:600;font-size:12px}
.signout-button{border:0;background:transparent;color:#878b9b;border-radius:7px;width:32px;height:32px;font-size:19px}
.signout-button:hover{background:#f3f4f8;color:#393e58}
.workspace{margin-left:248px;min-height:100vh}
.topbar{height:62px;background:#fff;border-bottom:1px solid #eaecf2;display:flex;align-items:center;justify-content:space-between;padding:0 38px}
.breadcrumbs{font-size:12px;color:#8a8e9e}.breadcrumbs span{margin:0 10px;color:#c1c3ce}.breadcrumbs strong{color:#454a60;font-weight:600}
.topbar-right{font-size:11px;color:#73788b;display:flex;align-items:center;gap:8px}
.status-dot{width:7px;height:7px;border-radius:100%;background:#43b987;box-shadow:0 0 0 3px #43b9871d}
.content{max-width:1320px;padding:39px 42px 60px;margin:0 auto}
.page-heading{margin-bottom:26px}
.heading-with-action{display:flex;align-items:flex-end;justify-content:space-between}
.eyebrow{display:block;color:#777de0;font-size:10px;font-weight:700;letter-spacing:1.2px;margin-bottom:8px}
h1,h2,h3,p{margin-top:0}
.page-heading h1{font:700 28px/1.2 Manrope,sans-serif;letter-spacing:-.8px;margin-bottom:7px;color:#252942}
.page-heading p{font-size:13px;color:#85899a;margin-bottom:0}
.result-count{font-size:12px;color:#777c8f;margin-bottom:3px}
.search-wrap{height:46px;background:#fff;border:1px solid #e8eaf1;border-radius:9px;display:flex;align-items:center;padding:0 13px;gap:10px;box-shadow:0 2px 7px #25294205;margin-bottom:21px}
.search-icon{font-size:24px;color:#858aa0;line-height:1;transform:rotate(-20deg)}
.search-wrap input{border:0;outline:0;flex:1;min-width:0;color:#30354c;background:transparent;font-size:13px}
.search-wrap input::placeholder{color:#a1a5b4}
kbd{font:10px "DM Sans",sans-serif;color:#989dae;background:#f7f8fa;border:1px solid #eaebf0;border-radius:4px;padding:3px 6px}
.tabs{height:43px;display:flex;align-items:stretch;gap:20px;border-bottom:1px solid #e7e9ef;margin-bottom:18px}
.tabs button{border:0;background:none;color:#85899a;font-weight:600;font-size:12px;padding:0 2px 11px;display:flex;align-items:center;gap:7px;position:relative}
.tabs button.selected{color:#555dcc}
.tabs button.selected:after{content:"";position:absolute;height:2px;bottom:-1px;left:0;right:0;background:#656bdd;border-radius:2px}
.tabs button>span:first-child{font-size:17px}
.tab-count{border-radius:8px;background:#f1f2f7;padding:2px 6px;font-size:10px;color:#85899a}
.map-shell{height:min(610px,calc(100vh - 325px));min-height:360px;background:#e8edf0;border-radius:11px;overflow:hidden;border:1px solid #e1e5eb;position:relative}
.map-canvas{height:100%;width:100%;z-index:0}
.map-caption{position:absolute;z-index:500;bottom:15px;left:15px;border-radius:7px;background:#fff;padding:9px 12px;box-shadow:0 2px 12px #20243a1c;color:#61667a;font-size:11px}
.map-caption strong{color:#30354c;margin-right:5px}
.place-list-panel{padding:0 22px}
.place-row{display:flex;gap:14px;padding:18px 0;border-bottom:1px solid #eff0f4}
.place-row:last-child{border-bottom:0}
.place-pin{flex:0 0 38px;height:38px;display:grid;place-items:center;border-radius:10px;background:#f0f1ff;color:#646bda;font-size:22px}
.place-copy{min-width:0;flex:1}
.place-title-line{display:flex;align-items:center;gap:9px;margin-bottom:5px}
.place-title-line h3{font-size:14px;margin:0;font-weight:700;color:#31364e}
.category-pill{display:inline-flex;align-items:center;border-radius:20px;padding:4px 8px;background:#f0f1ff;color:#5a60c8;font-size:10px;font-weight:600;white-space:nowrap}
.place-copy p{font-size:12px;color:#7e8292;line-height:1.55;margin-bottom:7px}
.coordinates{font:11px "DM Sans",sans-serif;color:#969aaa;white-space:nowrap}
.panel{background:#fff;border:1px solid #e9ebf1;border-radius:10px;box-shadow:0 3px 12px #25294206}
.table-panel{overflow:hidden}
.table-toolbar{min-height:57px;border-bottom:1px solid #eff0f4;padding:0 20px;display:flex;justify-content:space-between;align-items:center}
.table-toolbar strong{font-size:13px;color:#373c54}
.table-toolbar>span{font-size:11px;color:#999dad}
.table-scroll{overflow:auto}
table{width:100%;border-collapse:collapse;text-align:left;min-width:580px}
th{height:42px;padding:0 19px;background:#fafbfc;color:#969aab;font-size:9px;letter-spacing:.7px;font-weight:700}
td{height:62px;padding:10px 19px;border-top:1px solid #f0f1f5;color:#676c7e;font-size:12px;vertical-align:middle}
td strong{display:block;font-size:12px;font-weight:600;color:#363b52}
td small{display:block;color:#9a9eae;font-size:10px;margin-top:4px;max-width:460px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.actions-heading{text-align:right}
.row-actions{text-align:right;white-space:nowrap}
.icon-button{width:30px;height:29px;margin-left:4px;border:1px solid #eaebf1;background:#fff;border-radius:6px;color:#777d92;font-size:14px}
.icon-button:hover{background:#f5f6ff;color:#545bd0;border-color:#dfe0fa}
.icon-button.danger-action:hover{background:#fff4f3;color:#d3655b;border-color:#f5d7d4}
.table-empty{text-align:center;height:100px;color:#9296a6}
.button{height:38px;border-radius:7px;padding:0 14px;display:inline-flex;align-items:center;justify-content:center;gap:8px;font-size:12px;font-weight:600;transition:background .15s,border-color .15s}
.button-primary{background:#6269d9;border:1px solid #6269d9;color:#fff;box-shadow:0 3px 7px #6269d927}
.button-primary:hover{background:#535acb;border-color:#535acb}
.button-quiet{background:#fff;border:1px solid #e5e7ee;color:#666b7d}
.button-quiet:hover{background:#f7f8fb}
.button-small{height:32px;padding:0 11px;font-size:11px}
.inline-error,.error-message{background:#fff3f2;color:#ad4840;border:1px solid #f7ddda;border-radius:7px;padding:10px 12px;font-size:12px;margin-bottom:16px}
.empty-state{text-align:center;padding:65px 16px}
.empty-icon{font-size:28px;color:#a6a9dc}
.empty-state h3{font-size:14px;margin:10px 0 6px}.empty-state p{color:#9296a5;font-size:12px;margin:0}
.access-tabs{margin-top:30px}
.access-tabs button{font-size:12px}
.permission-pill{margin:2px 4px 2px 0}
.modal-backdrop{position:fixed;inset:0;background:#1f233b70;backdrop-filter:blur(2px);display:grid;place-items:center;padding:20px;z-index:5}
.editor-modal{width:min(510px,100%);max-height:90vh;overflow:auto;background:#fff;border-radius:12px;padding:24px;box-shadow:0 24px 70px #171a2d40}
.modal-heading{display:flex;justify-content:space-between;align-items:flex-start;margin-bottom:23px}
.modal-heading .eyebrow{margin-bottom:6px}.modal-heading h2{font:700 20px Manrope,sans-serif;letter-spacing:-.4px;margin:0}
.close-button{width:30px;height:30px;border:0;border-radius:6px;background:#f5f6f9;color:#74798b;font-size:21px;line-height:1}
.modal-fields{display:grid;gap:8px}
.modal-fields label,.login-form label{font-size:11px;font-weight:600;color:#565b70;margin-top:5px}
.modal-fields input,.modal-fields textarea,.modal-fields select,.login-form input{width:100%;border:1px solid #e4e6ed;border-radius:6px;background:#fff;padding:10px 11px;color:#34394f;font-size:12px;outline:none}
.modal-fields input:focus,.modal-fields textarea:focus,.modal-fields select:focus,.login-form input:focus{border-color:#9297e8;box-shadow:0 0 0 3px #6269d91b}
.modal-fields textarea{resize:vertical;line-height:1.5}
.modal-fields select[multiple]{padding:4px}
.modal-fields select[multiple] option{padding:7px}
.field-pair{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.field-pair>div{display:grid;gap:8px}
.field-hint{font-size:10px;color:#989cad;margin-top:-3px}
.modal-actions{display:flex;justify-content:flex-end;gap:9px;margin-top:24px}
.modal-actions .button{min-width:105px}
.editor-modal .error-message{margin:13px 0 0}
.login-page{min-height:100vh;display:grid;grid-template-columns:minmax(320px,1fr) minmax(420px,.92fr);background:#fff}
.login-visual{position:relative;min-height:100vh;background:linear-gradient(145deg,#292e5c 0%,#373c79 56%,#555ed0 100%);padding:36px 8%;color:white;overflow:hidden;display:flex;flex-direction:column}
.login-visual:before,.login-visual:after{content:"";position:absolute;border:1px solid #ffffff19;border-radius:50%;width:550px;height:550px;right:-170px;bottom:-240px}
.login-visual:after{width:390px;height:390px;right:-90px;bottom:-160px}
.brand-light{color:#fff;z-index:1}.brand-light .brand-mark{background:#fff;color:#5d64d0;box-shadow:none}
.visual-copy{position:relative;z-index:1;margin:auto 0;max-width:530px;padding-bottom:8vh}
.visual-copy .eyebrow{color:#bfc2ff;margin-bottom:19px}
.visual-copy h1{font:700 clamp(32px,4vw,50px)/1.16 Manrope,sans-serif;letter-spacing:-1.7px;margin-bottom:18px}
.visual-copy p{font-size:14px;line-height:1.7;color:#d6d8f3;max-width:410px}
.visual-coordinate{z-index:1;color:#c2c4e6;font-size:10px;letter-spacing:.5px}
.login-panel{display:grid;place-items:center;padding:40px}
.login-form{width:min(365px,100%);display:flex;flex-direction:column}
.login-form .brand{margin-bottom:58px}
.login-form .eyebrow{margin-bottom:9px}
.login-form h2{font:700 28px Manrope,sans-serif;letter-spacing:-.8px;margin-bottom:7px}
.muted{font-size:12px;color:#888d9e;margin-bottom:25px}
.login-form label{margin-bottom:7px}
.login-form input{height:43px;margin-bottom:17px}
.login-button{width:100%;height:43px;margin-top:4px;justify-content:space-between;padding:0 14px}
.login-footnote{text-align:center;font-size:10px;color:#a1a5b2;margin-top:20px}
.login-form .error-message{margin:0 0 12px}
.forbidden-page{min-height:100vh;background:#f7f8fc;display:grid;place-items:center;padding:24px}
.forbidden-card{max-width:420px;text-align:center;background:#fff;border:1px solid #ebedf3;border-radius:15px;padding:34px 35px 36px;box-shadow:0 8px 36px #2529420a}
.forbidden-art{width:205px;height:155px;margin-bottom:10px}
.forbidden-card .eyebrow{margin-bottom:10px}
.forbidden-card h1{font:700 24px Manrope,sans-serif;letter-spacing:-.6px;margin-bottom:10px}
.forbidden-card p{color:#84899a;font-size:12px;line-height:1.7;margin-bottom:22px}
.forbidden-actions{display:flex;justify-content:center;gap:9px}
@media(max-width:900px){.sidebar{width:205px}.workspace{margin-left:205px}.content{padding:30px 25px}.topbar{padding:0 25px}.login-page{grid-template-columns:1fr 1fr}.login-visual{padding:30px 7%}}
@media(max-width:680px){.sidebar{position:sticky;top:0;width:100%;height:auto;padding:12px 14px;display:grid;grid-template-columns:auto 1fr auto;align-items:center;border-right:0;border-bottom:1px solid #eaecf2}.sidebar-brand{padding:0}.sidebar .nav-label,.sidebar-bottom{display:none}.main-nav{display:flex;justify-content:flex-end;margin:0;gap:3px}.main-nav button{width:auto;padding:0 9px;font-size:0;gap:0}.main-nav button .nav-icon{font-size:18px}.main-nav .nav-label{display:none}.main-nav button:nth-last-child(3){display:none}.workspace{margin-left:0}.topbar{height:48px;padding:0 16px}.content{padding:25px 16px 40px}.page-heading h1{font-size:24px}.page-heading p{max-width:290px;line-height:1.5}.heading-with-action{align-items:flex-start;gap:12px}.heading-with-action>.button{flex-shrink:0;padding:0 10px;font-size:10px}.result-count{display:none}.map-shell{height:55vh;min-height:310px}.table-toolbar{padding:0 13px}.table-toolbar>span{display:none}.place-list-panel{padding:0 14px}.login-page{display:block}.login-visual{display:none}.login-panel{min-height:100vh;padding:30px 24px}.login-form .brand{margin-bottom:50px}.forbidden-card{padding:25px 20px}.modal-backdrop{padding:10px}.editor-modal{padding:20px}.access-tabs{gap:14px}.access-tabs button{font-size:11px}}
</style>
