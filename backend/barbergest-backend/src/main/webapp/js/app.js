/* BarberGest: interfaz web conectada a las API REST del mismo WAR. */
(() => {
    "use strict";
    const $ = (s, root = document) => root.querySelector(s);
    const $$ = (s, root = document) => [...root.querySelectorAll(s)];
    const esc = v => String(v ?? "").replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"})[c]);
    const dateISO = (d = new Date()) => new Date(d.getTime() - d.getTimezoneOffset()*60000).toISOString().slice(0,10);
    const money = v => new Intl.NumberFormat("es-CO", {style:"currency",currency:"COP"}).format(Number(v));
    const initials = n => String(n || "?").trim().split(/\s+/).slice(0,2).map(s=>s[0]).join("").toUpperCase();
    const formatDate = v => v ? new Date(v+"T12:00:00").toLocaleDateString("es-CO",{day:"2-digit",month:"short",year:"numeric"}) : "—";
    const sort = (a,b) => `${a.fecha}T${a.hora}`.localeCompare(`${b.fecha}T${b.hora}`);
    const empty = (title, detail="") => `<div class="empty-state"><strong>${esc(title)}</strong>${esc(detail)}</div>`;
    const person = n => `<div class="person-cell"><span class="mini-avatar">${esc(initials(n))}</span><strong>${esc(n)}</strong></div>`;
    const badge = e => `<span class="status status-${esc(e.toLowerCase())}">${esc(e)}</span>`;
    const action = (label, type, id="", danger=false) => `<button type="button" class="action-btn${danger?' delete':''}" data-action="${type}" data-id="${esc(id)}">${label}</button>`;
    let session = null, view = "inicio", busy = false, search = "", status = "", toastTimer, generation = 0;
    let data = fresh();
    function fresh(){ return {clientes:[],barberos:[],servicios:[],citas:[],historial:[]}; }
    const admin = () => session?.rol === "ADMIN";
    const find = (group,id) => data[group].find(x => Number(x[({clientes:"idCliente",barberos:"idBarbero",servicios:"idServicio",citas:"idCita",historial:"idCita"})[group]]) === Number(id));
    const apiRoot = new URL("api/", window.location.href.split("#")[0]);
    const views = ["inicio","citas","clientes","barberos","servicios","historial","usuarios"];

    // La cookie HttpOnly se gestiona en el navegador; el token CSRF vive solo en memoria.
    async function api(path, method="GET", body, {login=false, sessionCheck=false}={}) {
        const gen = generation;
        const headers = {Accept:"application/json"};
        if (body !== undefined) headers["Content-Type"]="application/json";
        if (method !== "GET" && !login && session?.csrfToken) headers["X-CSRF-Token"]=session.csrfToken;
        let res;
        try { res=await fetch(new URL(path,apiRoot), {method,headers,credentials:"same-origin",cache:"no-store",...(body===undefined?{}:{body:JSON.stringify(body)})}); }
        catch { throw new Error("No se pudo conectar con BarberGest. Comprueba Tomcat y la conexión."); }
        let result = null;
        if(res.status!==204){
            const text=await res.text();
            try { result=text?JSON.parse(text):null; } catch { result=null; }
        }
        if(!res.ok){
            if(res.status===401 && !login && !sessionCheck && gen===generation) showLogin("La sesión terminó. Ingresa nuevamente.");
            const err=new Error(result?.mensaje || `Error HTTP ${res.status}`); err.status=res.status; throw err;
        }
        return result;
    }
    function showToast(message){ const t=$("#toast"); t.textContent=message; t.classList.add("visible"); clearTimeout(toastTimer); toastTimer=setTimeout(()=>t.classList.remove("visible"),4500); }
    function showLogin(message=""){
        generation++; session=null; data=fresh(); busy=false; view="inicio"; search=""; status=""; closeModal();
        $("#appView").replaceChildren(); $("#sessionUser").textContent=""; $("#sessionRole").textContent="";
        $("#appShell").hidden=true; $("#loginScreen").hidden=false; $("#loginPassword").value="";
        $("#loginMessage").textContent=message; $("#loginForm button").disabled=false;
    }
    async function enter(s){
        if(!s?.csrfToken || !["ADMIN","BARBERO"].includes(s.rol)) throw new Error("Respuesta de sesión no válida.");
        session=s; $("#loginPassword").value=""; $("#loginScreen").hidden=true; $("#appShell").hidden=false;
        $("#sessionUser").textContent=s.usuario; $("#sessionRole").textContent=s.rol; $("#usersNav").hidden=!admin();
        const requested=location.hash.slice(1); await navigate(views.includes(requested)?requested:"inicio");
    }
    async function reload(){
        const gen=generation;
        const names=["clientes","barberos","servicios","citas","historial"];
        const results=await Promise.all(names.map(n=>api(n)));
        if(gen!==generation || !session) return false;
        if(results.some(x=>!Array.isArray(x))) throw new Error("Respuesta de datos no válida.");
        data=Object.fromEntries(names.map((n,i)=>[n,results[i]])); return true;
    }
    async function navigate(next){
        if(!session || busy) return;
        view=views.includes(next)&& (next!=="usuarios" || admin())?next:"inicio"; search="";status="";
        location.hash=view; $("#sidebar").classList.remove("open"); $("#mobileMenu").setAttribute("aria-expanded","false");
        $$(".menu-item").forEach(a=>a.classList.toggle("activo",a.dataset.view===view));
        $("#appView").innerHTML='<p class="muted">Consultando MySQL…</p>';
        busy=true;
        try{if(await reload()) render();}
        catch(e){if(session) $("#appView").innerHTML=`<div class="app-notice">${esc(e.message)} ${action("Reintentar","refresh")}</div>`;}
        finally{busy=false;}
    }
    const heading = (title,sub,button="",type="") => `<section class="page-heading"><div><p class="eyebrow">GESTIÓN</p><h1>${title}</h1><p>${sub}</p></div>${button?`<button class="btn btn-primary" data-action="${type}">＋ ${button}</button>`:""}</section>`;
    function render(){
        if(!session) return;
        const titles={inicio:"Inicio",citas:"Citas",clientes:"Clientes",barberos:"Barberos",servicios:"Servicios",historial:"Historial",usuarios:"Usuarios"};
        $("#pageTitle").textContent=titles[view]; document.title=`BarberGest | ${titles[view]}`;
        ({inicio:dashboard,citas:appointments,clientes:clients,barberos:barbers,servicios:services,historial:history,usuarios:users}[view])();
    }
    function table(headers,rows){ return rows.length?`<table><thead><tr>${headers.map(h=>`<th scope="col">${h}</th>`).join("")}</tr></thead><tbody>${rows.join("")}</tbody></table>`:empty("No hay registros para mostrar"); }
    function appointmentsTable(items, actions=true){
        return table(["Cliente","Barbero","Servicio","Fecha y hora","Estado",...(actions?["Acciones"]:[])],items.map(a=>`<tr><td>${person(a.cliente)}</td><td>${esc(a.barbero)}</td><td>${esc(a.servicio)}</td><td>${formatDate(a.fecha)} · ${esc(a.hora)}</td><td>${badge(a.estado)}</td>${actions?`<td><div class="actions">${a.estado==="PROGRAMADA"?action("Editar","edit-cita",a.idCita)+action("Realizada","complete-cita",a.idCita)+action("Cancelar","cancel-cita",a.idCita):""}${admin()?action("Eliminar","delete-cita",a.idCita,true):""}</div></td>`:""}</tr>`));
    }
    function dashboard(){
        const today=dateISO(), scope=admin()?"Agenda de la barbería":"Tu agenda";
        const cards=[["Citas de hoy",data.citas.filter(a=>a.fecha===today&&a.estado==="PROGRAMADA").length,"▦","purple",scope],["Clientes registrados",data.clientes.length,"♙","blue","Clientes en el registro"],["Barberos",data.barberos.length,"✂","orange","Profesionales registrados"],["Servicios",data.servicios.length,"◈","green","Catálogo disponible"]];
        $("#appView").innerHTML=`<section class="welcome"><div><p class="eyebrow">PANEL DE CONTROL</p><h1>¡Bienvenido a BarberGest!</h1><p class="muted">${esc(scope)} · Información de MySQL</p></div><button class="btn btn-primary" data-action="new-cita">＋ Nueva cita</button></section><section class="stats-grid">${cards.map(c=>`<article class="stat-card"><div class="stat-top"><span class="stat-label">${c[0]}</span><span class="stat-icon ${c[3]}">${c[2]}</span></div><strong>${c[1]}</strong><span class="stat-foot">${c[4]}</span></article>`).join("")}</section><section class="panel"><div class="panel-heading"><div><h2>Próximas citas</h2><p class="muted">Citas programadas desde hoy.</p></div><button class="btn btn-secondary btn-small" data-navigate="citas">Ver todas →</button></div><div class="table-wrap">${appointmentsTable(data.citas.filter(a=>a.estado==="PROGRAMADA"&&a.fecha>=today).sort(sort).slice(0,5),false)}</div></section>`;
    }
    function searchBox(placeholder){return `<label class="search-box"><span class="search-icon">⌕</span><input id="searchInput" type="search" aria-label="Buscar" placeholder="${esc(placeholder)}" value="${esc(search)}"></label>`;}
    function bindFilters(){
        $("#searchInput")?.addEventListener("input", e => {
            const input = e.target;
            search = input.value;
            // Guardar la posición del cursor antes de reconstruir la vista.
            const inicio = input.selectionStart;
            const fin = input.selectionEnd;
            const direccion = input.selectionDirection;
            render();
            const nuevoInput = $("#searchInput");
            if (nuevoInput) {
                nuevoInput.focus({ preventScroll: true });
                if (inicio !== null && fin !== null) {
                    nuevoInput.setSelectionRange(inicio, fin, direccion || "none");
                }
            }
        });
        $("#statusFilter")?.addEventListener("change",e=>{status=e.target.value;render();});
    }
    const match = value => value.toLowerCase().includes(search.trim().toLowerCase());
    function clients(){
        const list=data.clientes.filter(c=>match(`${c.nombre} ${c.telefono}`));
        $("#appView").innerHTML=heading("Clientes","Consulta y administra los clientes.","Nuevo cliente","new-cliente")+`<div class="toolbar">${searchBox("Buscar nombre o teléfono…")}<span class="muted">${list.length} cliente(s)</span></div><section class="data-panel"><div class="table-wrap">${table(["Cliente","Teléfono","Acciones"],list.map(c=>`<tr><td>${person(c.nombre)}</td><td>${esc(c.telefono)}</td><td><div class="actions">${action("Editar","edit-cliente",c.idCliente)}${admin()?action("Eliminar","delete-cliente",c.idCliente,true):""}</div></td></tr>`))}</div></section>`;bindFilters();
    }
    function appointments(){
        const list=data.citas.filter(a=>match(`${a.cliente} ${a.barbero} ${a.servicio} ${a.fecha}`)&&(!status||a.estado===status)).sort(sort);
        $("#appView").innerHTML=heading("Citas",admin()?"Agenda general de la barbería.":"Administra tus propias citas.","Nueva cita","new-cita")+`<div class="toolbar">${searchBox("Buscar cliente, barbero, servicio…")}<select id="statusFilter" class="filter-select" aria-label="Estado"><option value="">Todos los estados</option>${["PROGRAMADA","REALIZADA","CANCELADA"].map(s=>`<option value="${s}" ${s===status?'selected':''}>${s}</option>`).join("")}</select></div><section class="data-panel"><div class="table-wrap">${appointmentsTable(list)}</div></section>`;bindFilters();
    }
    function barbers(){
        $("#appView").innerHTML=heading("Barberos","Profesionales registrados en BarberGest.",admin()?"Nuevo barbero":"","new-barbero")+`<div class="barber-grid">${data.barberos.map(b=>`<article class="info-card"><div class="barber-person"><div class="barber-avatar">${esc(initials(b.nombre))}</div><div><h3>${esc(b.nombre)}</h3><p>Barbero</p></div></div><p>Teléfono: ${esc(b.telefono)}</p>${admin()?`<div class="actions" style="margin-top:14px">${action("Editar","edit-barbero",b.idBarbero)}${action("Eliminar","delete-barbero",b.idBarbero,true)}</div>`:""}</article>`).join("")||empty("No hay barberos registrados")}</div>`;
    }
    function services(){
        $("#appView").innerHTML=heading("Servicios","Catálogo de servicios de la barbería.",admin()?"Nuevo servicio":"","new-servicio")+`<div class="service-grid">${data.servicios.map(s=>`<article class="info-card"><div class="info-card-top"><span class="service-symbol">✂</span>${admin()?action("Editar","edit-servicio",s.idServicio):""}</div><h3>${esc(s.nombre)}</h3><p>${esc(s.descripcion||"Servicio de barbería")}</p><div class="price">${money(s.precio)}</div><span class="duration">◷ ${esc(s.duracion)} minutos</span>${admin()?`<div class="actions" style="margin-top:14px">${action("Eliminar servicio","delete-servicio",s.idServicio,true)}</div>`:""}</article>`).join("")||empty("No hay servicios registrados")}</div>`;
    }
    function history(){
        const list=data.historial.filter(a=>match(`${a.cliente} ${a.barbero} ${a.servicio} ${a.fecha}`)&&(!status||a.estado===status)).sort((a,b)=>sort(b,a));
        $("#appView").innerHTML=heading("Historial de citas","Consulta las citas realizadas y canceladas.")+`<div class="history-summary"><div class="summary-chip">Realizadas <strong>${data.historial.filter(a=>a.estado==="REALIZADA").length}</strong></div><div class="summary-chip">Canceladas <strong>${data.historial.filter(a=>a.estado==="CANCELADA").length}</strong></div></div><div class="toolbar">${searchBox("Buscar en el historial…")}<select id="statusFilter" class="filter-select" aria-label="Estado"><option value="">Todos</option>${["REALIZADA","CANCELADA"].map(s=>`<option ${status===s?'selected':''}>${s}</option>`).join("")}</select></div><section class="data-panel"><div class="table-wrap">${appointmentsTable(list,false)}</div></section>`;bindFilters();
    }
    function users(){
        $("#appView").innerHTML=heading("Usuarios","Crea cuentas de acceso para los barberos y administradores.","Nueva cuenta","new-usuario")+`<section class="panel"><div class="panel-heading"><div><h2>Registro administrativo</h2><p class="muted">La cuenta de barbero se asocia a un profesional existente. La contraseña debe tener al menos 15 caracteres.</p></div></div></section><p class="muted">La API actual permite registrar cuentas; no dispone de endpoints para listar, editar o desactivar usuarios desde esta pantalla.</p>`;
    }
    const field=(label,name,value="",type="text",extra="",required=true)=>`<div class="field"><label for="${name}">${label}${required?' *':''}</label><input id="${name}" name="${name}" type="${type}" value="${esc(value)}" ${required?'required':''} ${extra}></div>`;
    const select=(label,name,options,value="")=>`<div class="field"><label for="${name}">${label} *</label><select id="${name}" name="${name}" required><option value="">Selecciona una opción</option>${options.map(o=>`<option value="${esc(o[0])}" ${String(o[0])===String(value)?'selected':''}>${esc(o[1])}</option>`).join("")}</select></div>`;
    function closeModal(){ $("#modalBackdrop").hidden=true; $("#modalBody").replaceChildren(); document.body.style.overflow=""; }
    function modal(title,fields,onSubmit,extra=""){
        $("#modalTitle").textContent=title;
        $("#modalBody").innerHTML=`<form id="editForm"><div class="form-grid">${fields}${extra}</div><p class="form-message" id="formMessage" role="alert"></p><div class="form-footer"><button type="button" class="btn btn-secondary" data-action="close-modal">Cancelar</button><button type="submit" class="btn btn-primary">Guardar</button></div></form>`;
        $("#modalBackdrop").hidden=false;document.body.style.overflow="hidden";
        const f=$("#editForm"); f.querySelector("input,select")?.focus();
        f.addEventListener("submit",async e=>{e.preventDefault();if(busy||!session)return;const fd=new FormData(f);busy=true;f.querySelectorAll("button").forEach(b=>b.disabled=true);$("#formMessage").textContent="Guardando…";
            try{const result=await onSubmit(fd);closeModal();showToast(result?.mensaje||"Operación realizada correctamente.");await refreshAfterWrite();}
            catch(err){if(session && $("#formMessage")) $("#formMessage").textContent=err.message;}
            finally{busy=false;f.querySelectorAll("button").forEach(b=>b.disabled=false);}
        });
    }
    async function refreshAfterWrite(){try{if(await reload())render();}catch(e){if(session){$("#appView").innerHTML=`<div class="app-notice">La operación se realizó, pero no se pudo actualizar la vista. ${esc(e.message)} ${action("Reintentar","refresh")}</div>`;}}}
    const val=(fd,k)=>String(fd.get(k)??"").trim();
    function catalogForm(group,id){
        if(group!=="clientes"&&!admin())return;
        const singular={clientes:"cliente",barberos:"barbero",servicios:"servicio"}[group], item=id?find(group,id):{}; if(!item)return;
        let fields=field("Nombre","nombre",item.nombre,"text",'maxlength="100"');
        if(group==="servicios")fields+=field("Duración (minutos)","duracion",item.duracion??30,"number",'min="1" max="2147483647" step="1"')+field("Precio (COP)","precio",item.precio,"number",'min="0" max="99999999.99" step="0.01"')+`<div class="field full"><label for="descripcion">Descripción</label><textarea id="descripcion" name="descripcion" maxlength="255">${esc(item.descripcion)}</textarea></div>`;
        else fields+=field("Teléfono","telefono",item.telefono,"tel",'maxlength="20"');
        modal(`${id?'Editar':'Registrar'} ${singular}`,fields,fd=>api(group+(id?`/${id}`:""),id?"PUT":"POST",group==="servicios"?{nombre:val(fd,"nombre"),descripcion:val(fd,"descripcion"),duracion:Number(fd.get("duracion")),precio:Number(fd.get("precio"))}:{nombre:val(fd,"nombre"),telefono:val(fd,"telefono")}));
    }
    const citaBody = a => ({idCliente:a.idCliente,idBarbero:a.idBarbero,idServicio:a.idServicio,fecha:a.fecha,hora:a.hora,estado:a.estado});
    const time = v => v.length===5?v+":00":v;
    function appointmentForm(id){
        const item=id?find("citas",id):{fecha:dateISO(),hora:"09:00",idBarbero:admin()?"":session.idBarbero};
        if(!item || (id&&item.estado!=="PROGRAMADA")) return;
        const bs=data.barberos.filter(b=>admin()||b.idBarbero===session.idBarbero);
        if(!data.clientes.length||!bs.length||!data.servicios.length){showToast("Se requiere un cliente, un barbero y un servicio registrados.");return;}
        const fields=select("Cliente","idCliente",data.clientes.map(c=>[c.idCliente,c.nombre]),item.idCliente)+select("Barbero","idBarbero",bs.map(b=>[b.idBarbero,b.nombre]),item.idBarbero)+select("Servicio","idServicio",data.servicios.map(s=>[s.idServicio,`${s.nombre} · ${s.duracion} min`]),item.idServicio)+field("Fecha","fecha",item.fecha,"date",'min="1000-01-01"')+field("Hora","hora",item.hora,"time",'step="1"');
        const extra=id?'<div class="field full"><p class="form-help">Al guardar, el servidor comprueba el solapamiento excluyendo esta cita.</p></div>':'<div class="field full"><button type="button" id="checkAvailability" class="btn btn-secondary">Consultar disponibilidad</button><p class="availability-result" id="availabilityResult" role="status"></p><p class="form-help">La consulta comprueba conflictos con otras citas; no representa un horario laboral.</p></div>';
        const build=fd=>({idCliente:Number(fd.get("idCliente")),idBarbero:Number(fd.get("idBarbero")),idServicio:Number(fd.get("idServicio")),fecha:val(fd,"fecha"),hora:time(val(fd,"hora")),...(id?{estado:"PROGRAMADA"}:{})});
        modal(id?"Reprogramar cita":"Registrar cita",fields,fd=>api("citas"+(id?`/${id}`:""),id?"PUT":"POST",build(fd)),extra);
        const check = $("#checkAvailability");
        if (check) {
            const f = $("#editForm"), output = $("#availabilityResult");
            let revision = 0;
            f.addEventListener("input", () => { revision++; output.textContent = ""; });
            check.addEventListener("click", async () => {
                if (busy || !f.reportValidity()) return;
                const b = build(new FormData(f)), current = revision;
                const params = new URLSearchParams({idBarbero:b.idBarbero,idServicio:b.idServicio,fecha:b.fecha,hora:b.hora});
                check.disabled = true; output.textContent = "Consultando…";
                try {
                    const r = await api("citas/disponibilidad?" + params);
                    if (current === revision && f.isConnected) output.textContent = r.disponible
                        ? `Disponible según la agenda (${r.duracion} min).` : "Horario ocupado. Selecciona otra hora.";
                } catch (e) { if (current === revision && f.isConnected) output.textContent = e.message; }
                finally { check.disabled = false; }
            });
        }
    }
    function userForm(){
        if(!admin())return;
        modal("Registrar usuario",field("Usuario","usuario","","text",'maxlength="50" autocomplete="off"')+field("Contraseña","contrasena","","password",'minlength="15" maxlength="128" autocomplete="new-password"')+select("Rol","rol",[["BARBERO","BARBERO"],["ADMIN","ADMIN"]],"BARBERO")+select("Barbero asociado","idBarbero",data.barberos.map(b=>[b.idBarbero,b.nombre])),fd=>api("auth/registro","POST",{usuario:val(fd,"usuario"),contrasena:String(fd.get("contrasena")),rol:val(fd,"rol"),idBarbero:val(fd,"rol")==="ADMIN"?null:Number(fd.get("idBarbero"))}));
        const role=$("#rol"), barber=$("#idBarbero");const update=()=>{barber.closest(".field").hidden=role.value==="ADMIN";barber.disabled=role.value==="ADMIN";};role.addEventListener("change",update);update();
    }
    async function mutate(path,method,body,confirmation){
        if(busy||!session||!window.confirm(confirmation))return;busy=true;
        try{const r=await api(path,method,body);showToast(r?.mensaje||"Operación realizada correctamente.");await refreshAfterWrite();}catch(e){if(session)showToast(e.message);}finally{busy=false;}
    }
    function handle(type,id){
        if(type==="close-modal"){if(!busy)closeModal();return;}if(!session||busy)return;
        if(type==="refresh")return navigate(view);
        if(type==="new-usuario")return userForm();
        const [op,entity]=type.split("-");const group={cliente:"clientes",barbero:"barberos",servicio:"servicios",cita:"citas"}[entity];if(!group)return;
        if(op==="new"||op==="edit")return entity==="cita"?appointmentForm(op==="edit"?id:null):catalogForm(group,op==="edit"?id:null);
        if(op==="delete"&&admin())return mutate(`${group}/${id}`,"DELETE",undefined,"¿Eliminar definitivamente este registro? Esta acción no se puede deshacer.");
        if(entity==="cita"){const a=find("citas",id);if(!a||a.estado!=="PROGRAMADA")return;
            if(op==="cancel")return mutate(`citas/${id}/cancelar`,"PATCH",undefined,"¿Cancelar esta cita y liberar el horario?");
            if(op==="complete")return mutate(`citas/${id}`,"PUT",{...citaBody(a),estado:"REALIZADA"},"¿Marcar la cita como realizada?");}
    }
    document.addEventListener("click",e=>{const nav=e.target.closest("[data-view],[data-navigate]");if(nav){e.preventDefault();navigate(nav.dataset.view||nav.dataset.navigate);return;}const el=e.target.closest("[data-action]");if(el){e.preventDefault();handle(el.dataset.action,el.dataset.id);}});
    $("#closeModal").addEventListener("click",()=>{if(!busy)closeModal();});$("#modalBackdrop").addEventListener("click",e=>{if(e.target===$("#modalBackdrop")&&!busy)closeModal();});
    document.addEventListener("keydown",e=>{if(e.key==="Escape"&&!busy)closeModal();});
    $("#mobileMenu").addEventListener("click",()=>{$("#mobileMenu").setAttribute("aria-expanded",String($("#sidebar").classList.toggle("open")));});
    $("#todayLabel").textContent=new Date().toLocaleDateString("es-CO",{weekday:"short",day:"numeric",month:"short",year:"numeric"});
    $("#loginForm").addEventListener("submit",async e=>{e.preventDefault();const btn=e.currentTarget.querySelector("button");btn.disabled=true;$("#loginMessage").textContent="Validando credenciales…";try{await enter(await api("auth/login","POST",{usuario:$("#loginUser").value.trim(),contrasena:$("#loginPassword").value},{login:true}));}catch(err){$("#loginMessage").textContent=err.message;$("#loginPassword").value="";}finally{btn.disabled=false;}});
    $("#logoutButton").addEventListener("click",async()=>{if(busy||!session)return;busy=true;try{await api("auth/logout","POST");showLogin("Sesión cerrada correctamente.");location.hash="inicio";}catch(e){if(session)showToast("No se pudo cerrar la sesión: "+e.message);}finally{busy=false;}});
    window.addEventListener("hashchange",()=>{const next=location.hash.slice(1);if(session&&next!==view&&!busy)navigate(next);});
    // Al recargar se verifica la sesión real en el servidor; no se almacenan credenciales localmente.
    (async()=>{$("#loginForm button").disabled=true;try{await enter(await api("auth/sesion","GET",undefined,{sessionCheck:true}));}catch(e){showLogin(e.status===401?"":e.message);}finally{$("#loginForm button").disabled=false;}})();
})();
