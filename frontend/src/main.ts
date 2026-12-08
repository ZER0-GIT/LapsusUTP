import {Component, signal, ViewChild, TemplateRef, inject} from '@angular/core';
import {Router, RouterLink, RouterLinkActive, RouterOutlet, ActivatedRoute, provideRouter, withHashLocation} from '@angular/router';
import {NgTemplateOutlet} from '@angular/common';
import {bootstrapApplication} from '@angular/platform-browser';
import {Admin} from './admin';
import {FormsModule} from '@angular/forms';
import {HttpClient, provideHttpClient} from '@angular/common/http';
import {firstValueFrom} from 'rxjs';

interface Persona {id:number; nombre:string; rol:string}
interface Equipo {idComputadora:number; idCategoriaPC:number; codigo:string; descripcion:string; habilitada:boolean}
interface Sesion {idSesion:number; idComputadora:number; tipo:string; estado:string; segundosEfectivos:number; segundosRestantes:number|null; montoEstimado:number}
@Component({
 selector:'lapsus-app',
 imports:[FormsModule,Admin,RouterOutlet,RouterLink,RouterLinkActive,NgTemplateOutlet],
 templateUrl:'./app.html'
})
class App {
 persona=signal<Persona|null>(null); equipos=signal<Equipo[]>([]); sesiones=signal<Sesion[]>([]);
 desde=""; hasta="";
 ingresos=signal<{fecha:string;tipo:string;ingreso:number}[]|null>(null);
 reportar(){return this.ejecutar(async()=>{
   if(this.desde>this.hasta){this.error.set("El inicio debe ser anterior o igual al fin.");return;}
   this.ingresos.set(await firstValueFrom(this.http.get<{fecha:string;tipo:string;ingreso:number}[]>("/api/v1/reportes",{params:{desde:this.desde,hasta:this.hasta}})));
 });}
 resultado=signal("");
 error=signal(''); segundos=signal(0);
 correo=''; clave=''; tipo='LIBRE'; minutos=30; metodo='EFECTIVO'; cliente:number|null=null;
 monto=10; promocion:number|null=null;
 montoRapido:number|null=10;
 oferta=signal<{id:number;nombre:string;bonificacion:number}|null>(null);
 revisandoOferta=signal(false);
 errorOferta=signal(false);
 guardandoRecarga=signal(false);
 aplicarOferta=true;
 private revisionOferta=0;

 async revisarOferta(){
   const revision=++this.revisionOferta;
   const monto=this.montoRapido;
   this.oferta.set(null);
   this.errorOferta.set(false);
   this.aplicarOferta=true;
   const valido=monto!==null && monto>0;
   this.revisandoOferta.set(valido);
   if(!valido)return;
   try{
     const oferta=await firstValueFrom(this.http.get<{id:number;nombre:string;bonificacion:number}|null>('/api/v1/recargas/promocion',{params:{monto}}));
     if(revision===this.revisionOferta)this.oferta.set(oferta);
   }catch{
     if(revision===this.revisionOferta)this.errorOferta.set(true);
   }finally{
     if(revision===this.revisionOferta)this.revisandoOferta.set(false);
   }
 }
 @ViewChild('vista',{static:true}) vista!:TemplateRef<unknown>;
 router=inject(Router);
 categorias=signal<{idCategoriaPC:number;nombre:string;activa:boolean}[]>([]);
 seleccion=signal<number|null>(null);
 destino:number|null=null;
 cuentaBusqueda='';
 cuentas=signal<{id:number;nombre:string;correo:string}[]>([]);
 cuentaSeleccionada=signal<number|null>(null);
 cuentaActual(){return this.cuentas().find(c=>c.id===this.cuentaSeleccionada());}
 elegirCuenta(c:{id:number;nombre:string;correo:string}){
   this.cuentaBusqueda=c.nombre;
   this.cuentaSeleccionada.set(c.id);
   this.saldoCliente.set(null);
 }
 saldoCliente=signal<{id:number;saldo:number}|null>(null);
 consultarSaldoCliente(){return this.ejecutar(async()=>{
   const id=this.cuentaSeleccionada();
   if(id===null)return;
   this.saldoCliente.set(null);
   const datos=await firstValueFrom(this.http.get<{saldo:number}>('/api/v1/clientes/'+id+'/saldo'));
   if(this.cuentaSeleccionada()===id)this.saldoCliente.set({id,saldo:datos.saldo});
 });}
 cuentaNueva=false;
 nueva={nombres:'',apellidos:'',username:'',contrasena:''};
 aviso=signal('');
 actividad=signal<'pagos'|'sesiones'>('pagos');
 cobros=signal<{id_pago:number;tipo:string;monto:number;metodo:string}[]>([]);
 async buscarCuentas(){
   const buscar=this.cuentaBusqueda.trim();
   this.cuentaSeleccionada.set(null);
   this.saldoCliente.set(null);
   this.cuentas.set([]);
   if(buscar.length<2)return;
   await this.ejecutar(async()=>{
     const filas=await firstValueFrom(this.http.get<{id:number;nombre:string;correo:string}[]>('/api/v1/clientes',{params:{buscar}}));
     if(this.cuentaBusqueda.trim()!==buscar)return;
     this.cuentas.set(filas);
     if(filas.length===1)this.cuentaSeleccionada.set(filas[0].id);
   });
 }
 async recargaRapida(){
   if(this.guardandoRecarga() || this.revisandoOferta() || this.errorOferta())return;
   this.guardandoRecarga.set(true);
   try{
     await this.ejecutar(async()=>{
       this.aviso.set('');
       const idCliente=this.cuentaSeleccionada();
       if(idCliente===null){this.error.set('Selecciona una cuenta.');return;}
       const idPromocion=this.aplicarOferta?this.oferta()?.id:null;
       await firstValueFrom(this.http.post('/api/v1/recargas',{idCliente,monto:this.montoRapido,metodo:'EFECTIVO',idPromocion}));
       this.aviso.set('Recarga en efectivo registrada.');
       this.saldoCliente.set(null);
       await this.cargarCobros();
     });
   }finally{this.guardandoRecarga.set(false);}
 }
 crearCuenta(){return this.ejecutar(async()=>{
   this.aviso.set('');
   const {contrasena,...datos}=this.nueva;
   const respuesta=await firstValueFrom(this.http.post<{id:number}>('/api/v1/clientes',{datos,contrasena}));
   this.cuentaBusqueda=datos.username;
   this.cuentas.set([{id:respuesta.id,nombre:datos.nombres+' '+datos.apellidos,correo:datos.username}]);
   this.cuentaSeleccionada.set(respuesta.id);
   this.nueva={nombres:'',apellidos:'',username:'',contrasena:''};
   this.cuentaNueva=false;
   this.aviso.set('Cuenta creada y seleccionada para recargar.');
 });}
 async cargarCobros(){
   this.cobros.set(await firstValueFrom(this.http.get<{id_pago:number;tipo:string;monto:number;metodo:string}[]>('/api/v1/pagos')));
 }
 cambiarActividad(tipo:'pagos'|'sesiones'){
   this.actividad.set(tipo);
   return this.ejecutar(()=>tipo==='pagos'?this.cargarCobros():this.cargar());
 }
 mostrarRecarga=false;
 metodoRecarga='EFECTIVO';
 filtroCategoria:number|null=null;
 filtroEstado='';
 estados=['Disponible','Ocupada','Pausada','Mantenimiento'];
 filasConsulta=signal<Record<string,unknown>[]|null>(null);
 saldo=signal<number|null>(null);
 menu=[
   {nombre:'Operaciones',items:[{ruta:'computadoras',texto:'Computadoras'},{ruta:'sesiones',texto:'Sesiones e historial'},{ruta:'recargas',texto:'Recargas y saldo'}]},
   {nombre:'Administración',items:[{ruta:'usuarios',texto:'Usuarios'},{ruta:'categorias',texto:'Categorías y tarifas'},{ruta:'equipos',texto:'Configuración de equipos'},{ruta:'promociones',texto:'Promociones'},{ruta:'reportes',texto:'Reportes de ingresos'}]}
 ];
 permitida(ruta:string){
   const rol=this.persona()?.rol;
   if(!rol)return false;
   if(['sesiones','recargas','notificaciones'].includes(ruta))return true;
   if(ruta==='computadoras'||ruta==='reportes')return rol!=='CLIENTE';
   return rol==='ADMIN';
 }
 categoria(pc:Equipo){return this.categorias().find(c=>c.idCategoriaPC===pc.idCategoriaPC)?.nombre??'Sin categoría';}
 codigo(id:number){return this.equipos().find(pc=>pc.idComputadora===id)?.codigo??id;}
 estado(pc:Equipo){
   const s=this.vigente(pc.idComputadora);
   return s?(s.estado==='PAUSADA'?'Pausada':'Ocupada'):(pc.habilitada&&!this.categorias().some(c=>c.idCategoriaPC===pc.idCategoriaPC&&!c.activa)?'Disponible':'Mantenimiento');
 }
 contar(estado:string){return this.equipos().filter(pc=>this.estado(pc)===estado).length;}
 visibles(){return this.equipos().filter(pc=>(this.filtroCategoria===null||pc.idCategoriaPC===this.filtroCategoria)&&(!this.filtroEstado||this.estado(pc)===this.filtroEstado));}
 equipoSeleccionado(){return this.equipos().find(pc=>pc.idComputadora===this.seleccion());}
 reloj(s:Sesion){const t=this.tiempo(s);return [Math.floor(t/3600),Math.floor(t/60)%60,t%60].map(n=>String(n).padStart(2,'0')).join(':');}
 columnas(fila:Record<string,unknown>){return Object.keys(fila);}
 etiqueta(col:string){return col.replaceAll('_',' ');}
 async preparar(){
   const ruta=this.router.url.split('/')[1];
   if(!this.permitida(ruta))await this.router.navigateByUrl(this.persona()?.rol==='CLIENTE'?'/sesiones':'/computadoras');
   if(this.persona()?.rol!=='CLIENTE')this.categorias.set(await firstValueFrom(this.http.get<typeof this.categorias extends () => infer T ? T : never>('/api/v1/categorias')));
   await this.cargar();
   if(this.router.url==="/computadoras")await Promise.all([this.cargarCobros(),this.revisarOferta()]);
 }
 constructor(private http:HttpClient) {
   firstValueFrom(http.get<Persona>('/api/v1/auth/me')).then(p=>{this.persona.set(p);void this.ejecutar(()=>this.preparar());}).catch(()=>{});
   setInterval(()=>this.segundos.update(n=>n+1),1000);
   setInterval(()=>{if(this.persona())void this.cargar().catch(()=>{});},10000);
 }
 async cargar() {
   const p=this.persona();
   if(!p)return;
   const [sesiones,equipos]=await Promise.all([
     firstValueFrom(this.http.get<Sesion[]>('/api/v1/sesiones')),
     p.rol==='CLIENTE'?Promise.resolve([]):firstValueFrom(this.http.get<Equipo[]>('/api/v1/computadoras'))
   ]);
   if(this.persona()!==p)return;
   this.sesiones.set(sesiones);this.equipos.set(equipos);this.segundos.set(0);
 }
 async ejecutar(accion:()=>Promise<void>) {
   this.error.set('');
   try {await accion();} catch(e:any) {this.error.set(e.error?.error ?? (e.status===401?'Credenciales inválidas o sesión vencida.':'No se pudo completar la operación.'));}
 }
 entrar(){return this.ejecutar(async()=>{
   await firstValueFrom(this.http.get('/api/v1/auth/csrf'));
   this.persona.set(await firstValueFrom(this.http.post<Persona>('/api/v1/auth/login',{correo:this.correo,contrasena:this.clave})));
   this.clave=''; await this.preparar();
 });}
 salir(){return this.ejecutar(async()=>{await firstValueFrom(this.http.post('/api/v1/auth/logout',{}));this.persona.set(null);this.saldoCliente.set(null);this.cuentas.set([]);this.cuentaSeleccionada.set(null);this.cuentaBusqueda="";this.filasConsulta.set(null);this.saldo.set(null);this.sesiones.set([]);this.equipos.set([]);this.seleccion.set(null);this.mostrarRecarga=false;});}
 vigente(id:number){return this.sesiones().find(s=>s.idComputadora===id&&s.estado!=='FINALIZADA');}
 tiempo(s:Sesion){const delta=s.estado==='ACTIVA'?this.segundos():0;return s.segundosRestantes===null?s.segundosEfectivos+delta:Math.max(0,s.segundosRestantes-delta);}
 iniciar(pc:Equipo){return this.enviar('/sesiones',{idComputadora:pc.idComputadora,idCliente:this.cliente,tipo:this.tipo,minutos:this.minutos,metodo:this.metodo});}
 control(s:Sesion,accion:string){return this.enviar('/sesiones/'+s.idSesion+'/'+accion,{metodo:this.metodo});}
 transferir(s:Sesion){
   const destino=this.destino ?? 0;
   if(destino>0)return this.enviar("/sesiones/"+s.idSesion+"/transferir",{idComputadora:destino});
   return Promise.resolve();
 }
 consultar(ruta:string){return this.ejecutar(async()=>{
   const datos=await firstValueFrom(this.http.get<{saldo:number;movimientos:Record<string,unknown>[]} | Record<string,unknown>[]>("/api/v1"+ruta));
   this.saldo.set(Array.isArray(datos)?null:datos.saldo);
   this.filasConsulta.set(Array.isArray(datos)?datos:datos.movimientos);
 });}
 guardarRecarga(){return this.ejecutar(async()=>{
   await firstValueFrom(this.http.post('/api/v1/recargas',{idCliente:this.cliente,monto:this.monto,metodo:this.metodoRecarga,idPromocion:this.promocion}));
   this.mostrarRecarga=false;
   await this.consultar('/pagos');
 });}
 enviar(ruta:string,datos:object){return this.ejecutar(async()=>{await firstValueFrom(this.http.post('/api/v1'+ruta,datos));await this.cargar();if(this.router.url==='/computadoras')await this.cargarCobros();});}
}
@Component({
 imports:[NgTemplateOutlet],
 template:`@if(app.permitida(ruta)){<ng-container [ngTemplateOutlet]="app.vista" [ngTemplateOutletContext]="{$implicit:ruta}"/>}
 @else if(app.persona()){<p>Esta sección no está disponible para tu rol.</p>}`
})
class Vista {
 app=inject(App);
 ruta=inject(ActivatedRoute).snapshot.routeConfig!.path!;
 constructor(){
   this.app.filasConsulta.set(null);
   this.app.saldo.set(null);
   this.app.seleccion.set(null);
   if(this.ruta==="computadoras"&&this.app.persona())void this.app.ejecutar(async()=>{await Promise.all([this.app.cargarCobros(),this.app.revisarOferta()]);});
   if(this.ruta==='notificaciones'&&this.app.persona())void this.app.consultar('/notificaciones');
 }
}
const rutas=['computadoras','sesiones','recargas','usuarios','categorias','equipos','promociones','reportes','notificaciones'];
bootstrapApplication(App,{providers:[provideHttpClient(),provideRouter([
 ...rutas.map(path=>({path,component:Vista})),{path:'**',redirectTo:'computadoras'}
],withHashLocation())]});
