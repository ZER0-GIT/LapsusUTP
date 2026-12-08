import {ChangeDetectorRef, Component, inject, input, OnInit} from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {FormsModule} from '@angular/forms';
import {firstValueFrom} from 'rxjs';

@Component({
 selector:'lapsus-admin', imports:[FormsModule],
 template:`
 <h1>{{soloClientes()?'Clientes y cuentas':titulos[recurso]}}</h1>
 <section class="surface">
 <button class="btn btn-primary btn-sm mb-3" type="button" (click)="limpiar();mostrar=true">{{soloClientes()?'Registrar cliente':'Nuevo registro'}}</button>
 @if(mostrar){
 <div class="modal-backdrop show" (click)="mostrar=false"></div>
 <div class="modal d-block" role="dialog" aria-modal="true" aria-labelledby="registro-titulo" (keydown.escape)="mostrar=false"><div class="modal-dialog"><form class="modal-content" (ngSubmit)="guardar()">
 <div class="modal-header"><h2 id="registro-titulo">{{id?"Editar registro":"Nuevo registro"}}</h2><button class="btn-close" type="button" aria-label="Cerrar" (click)="mostrar=false"></button></div>
 <div class="modal-body d-grid gap-3">
 @if(recurso==="promociones"){
 <label><input class="form-check-input me-2" type="checkbox" name="tieneFin" [(ngModel)]="tieneFin">Tiene fecha de fin</label>
 @if(!tieneFin){<small class="form-text">Disponible desde que se guarda, mientras esté activa.</small>}
 }
 @if(mensaje){<p class="alert alert-danger" role="alert">{{mensaje}}</p>}
 @for (campo of campos(); track campo[0]) {
 <label>{{campo[1]}}
 @if(campo[0]==='idCategoriaPC'){
 <select class="form-select" [name]="campo[0]" [(ngModel)]="datos[campo[0]]" required>
 <option [ngValue]="undefined">Selecciona una categoría</option>
 @for(c of categorias;track c.idCategoriaPC){<option [ngValue]="c.idCategoriaPC" [disabled]="!c.activa">{{c.nombre}}{{c.activa?'':' (inactiva)'}}</option>}
 </select>
 } @else if (campo[2]==='checkbox') {
 <input class="form-check-input ms-2" type="checkbox" [name]="campo[0]" [(ngModel)]="datos[campo[0]]">
 } @else {
 <input class="form-control" [type]="campo[2]" [name]="campo[0]" [(ngModel)]="datos[campo[0]]" [step]="campo[2]==='number'?'any':null"
 [attr.minlength]="campo[0]==='contrasena'?12:null" [attr.maxlength]="campo[0]==='contrasena'?128:null"
 [required]="campo[0]!=='descripcion' && (campo[0]!=='contrasena' || !id)">
 }
 @if(campo[0]==='contrasena'){<small class="form-text">De 12 a 128 caracteres.{{id?" Déjala vacía para conservar la actual.":""}}</small>}
 </label>
 }
 </div><div class="modal-footer"><button class="btn btn-primary" [disabled]="guardando">{{guardando?"Guardando…":"Guardar"}}</button></div>
 </form></div></div>
 }
 <p role="status">{{mensaje}}</p>
 <div class="table-responsive"><table class="table table-sm align-middle"><thead><tr><th>ID</th><th>Registro</th><th>Estado</th><th>Acciones</th></tr></thead><tbody>
 @for (fila of filas; track fila[idCampo()]) {
 <tr><td>{{fila[idCampo()]}}</td><td>{{fila.nombre || fila.nombres || fila.codigo}}</td><td>{{activo(fila)?"Activo":"Inactivo"}}
 @if(recurso==="computadoras" && categoriaInactiva(fila)){<small class="d-block text-warning">Categoría inactiva</small>}
 @if(recurso==="promociones"){<small class="d-block text-body-secondary">{{tieneFechaFin(fila)?"Hasta "+fila["fechaFin"].slice(0,10):"Sin fecha de fin"}}</small>}
 </td><td>
 <button class="btn btn-outline-light btn-sm me-2" (click)="editar(fila);mostrar=true">Editar</button>
 <button class="btn btn-outline-secondary btn-sm me-2" [disabled]="ocupado" (click)="cambiar(fila)">{{activo(fila)?'Desactivar':'Activar'}}</button>
 <button class="btn btn-outline-danger btn-sm" [disabled]="ocupado" (click)="eliminar(fila)">Eliminar</button>
 </td></tr>
 }
 </tbody></table></div></section>`
})
export class Admin implements OnInit {
 seccion=input("usuarios");
 soloClientes=input(false);
 mostrar=false;
 titulos:Record<string,string>={usuarios:"Usuarios",categorias:"Categorías y tarifas",computadoras:"Configuración de equipos",promociones:"Promociones"};
 private http=inject(HttpClient);
 private cambios=inject(ChangeDetectorRef);
 guardando=false;
 tieneFin=false;
 categorias:{idCategoriaPC:number;nombre:string;activa:boolean}[]=[];
 tieneFechaFin(fila:Record<string,any>){return !!fila["fechaFin"]&&!fila["fechaFin"].startsWith("9999-");}
 categoriaInactiva(fila:Record<string,any>){return this.categorias.some(c=>c.idCategoriaPC===fila["idCategoriaPC"]&&!c.activa);}
 recursos=['usuarios','categorias','computadoras','promociones'];
 recurso='usuarios'; filas:Record<string,any>[]=[]; datos:Record<string,any>={}; id=0; mensaje='';
 private esquemas:Record<string,string[][]>={
 usuarios:[['nombres','Nombres','text'],['apellidos','Apellidos','text'],['username','Correo','email'],['rol','Rol (ADMIN, OPERADOR o CLIENTE)','text'],['contrasena','Contraseña','password']],
 categorias:[['nombre','Nombre','text'],['tarifaHora','Tarifa por hora','number']],
 computadoras:[['idCategoriaPC','Categoría','number'],['codigo','Código','text'],['descripcion','Descripción','text']],
 promociones:[['nombre','Nombre','text'],['recargaMinima','Recarga mínima','number'],['bonificacion','Bonificación','number'],['fechaInicio','Inicio','datetime-local'],['fechaFin','Fin','datetime-local'],['activo','Activa','checkbox']]
 };
 ngOnInit(){this.recurso=this.seccion()==="equipos"?"computadoras":this.seccion();void this.cargar();}
 campos(){
   return this.esquemas[this.recurso].filter(([campo])=>(!this.soloClientes()||campo!=="rol") &&
     (this.recurso!=="promociones"||this.tieneFin||!["fechaInicio","fechaFin"].includes(campo)));
 }
 idCampo(){return ({usuarios:'idUsuario',categorias:'idCategoriaPC',computadoras:'idComputadora',promociones:'idPromocion'} as Record<string,string>)[this.recurso];}
 limpiar(){this.mensaje="";this.id=0;this.tieneFin=false;this.datos=this.recurso==='usuarios'?{rol:'CLIENTE'}:{activo:true};}
 editar(fila:Record<string,any>){
   this.id=fila[this.idCampo()];
   this.tieneFin=this.tieneFechaFin(fila);
   this.datos=Object.fromEntries(this.campos().map(([campo])=>[campo,fila[campo]]));
 }
 async cargar(){
   this.limpiar();this.filas=[];
   await this.ejecutar(async()=>{const filas=await firstValueFrom(this.http.get<Record<string,any>[]>('/api/v1/'+this.recurso));
     if(this.recurso==='computadoras')this.categorias=await firstValueFrom(this.http.get<typeof this.categorias>('/api/v1/categorias'));this.filas=this.soloClientes()?filas.filter(f=>f.rol==="CLIENTE"):filas;});
 }
 async guardar(){
   if(this.guardando)return;
   const clave=this.datos["contrasena"];
   if(clave && (clave.length<12||clave.length>128)){
     this.mensaje="La contraseña debe tener entre 12 y 128 caracteres.";
     return;
   }
   this.guardando=true;
   await this.ejecutar(async()=>{
     const url='/api/v1/'+this.recurso;
     const {contrasena,...datos}=this.datos;
     if(this.soloClientes())datos["rol"]="CLIENTE";
     if(this.recurso==="promociones"&&!this.tieneFin){
       datos["fechaInicio"]=null;
       datos["fechaFin"]=null;
     }
     if(this.id){
       await firstValueFrom(this.http.put(url+'/'+this.id,datos));
       if(this.recurso==='usuarios'&&contrasena)await firstValueFrom(this.http.put(url+'/'+this.id+'/contrasena',{contrasena}));
     }else{
       await firstValueFrom(this.http.post(url,this.recurso==='usuarios'?{datos,contrasena}:datos));
     }
     this.mostrar=false;await this.cargar();
     if(!this.mensaje)this.mensaje='Registro guardado.';
   });
   this.guardando=false;
   this.cambios.markForCheck();
 }
 ocupado=false;
 activo(fila:Record<string,any>){return fila['activo'] ?? fila['activa'] ?? fila['habilitada'];}
 async cambiar(fila:Record<string,any>){
   const activo=!this.activo(fila);
   if(activo&&this.recurso==="computadoras"&&this.categoriaInactiva(fila)){
     this.mensaje="Activa primero la categoría de este equipo o asígnale una categoría activa.";
     return;
   }
   const estado=this.recurso==='computadoras'?{habilitada:activo}:{activo};
   await this.aplicar(()=>firstValueFrom(this.http.patch(this.urlRegistro(fila)+'/estado',estado)),activo?'Registro activado.':'Registro desactivado.');
 }
 async eliminar(fila:Record<string,any>){
   const nombre=fila['nombre']||fila['nombres']||fila['codigo'];
   if(!window.confirm('¿Eliminar definitivamente '+nombre+'?'))return;
   await this.aplicar(()=>firstValueFrom(this.http.delete(this.urlRegistro(fila)+'/eliminar')),'Registro eliminado.');
 }
 private urlRegistro(fila:Record<string,any>){return '/api/v1/'+this.recurso+'/'+fila[this.idCampo()];}
 private async aplicar(accion:()=>Promise<unknown>, mensaje:string){
   if(this.ocupado)return;
   this.ocupado=true;
   try{
     await this.ejecutar(async()=>{
       await accion();
       await this.cargar();
       if(!this.mensaje)this.mensaje=mensaje;
     });
   }finally{
     this.ocupado=false;
     this.cambios.markForCheck();
   }
 }
 private async ejecutar(accion:()=>Promise<void>){
   this.mensaje='';
   try{await accion();}catch(error:any){this.mensaje=error.error?.error||'No se pudo completar la operación.';}
   finally{this.cambios.markForCheck();}
 }
}
