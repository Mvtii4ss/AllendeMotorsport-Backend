package cl.allendemotorsport.api.service;
import cl.allendemotorsport.api.model.*;
import cl.allendemotorsport.api.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@Service
public class ReservaService {
 public record Solicitud(@NotNull UUID id,@NotBlank @Size(max=70) String marca,@NotBlank @Size(max=70) String modelo,@NotNull @Min(1900) @Max(2100) Integer anio,@NotBlank @Size(max=20) String patente,@NotNull LocalDate fecha,@NotNull LocalTime hora,@Size(max=500) String problema,@NotEmpty @Size(max=10) List<OrdenService.@NotNull @Valid Linea> items){}
 public record Vista(String id,String fechaReserva,String horaReserva,String marca,String modelo,Integer anio,String patente,String problema,List<Orden.Item> items,long total,String estado,String estadoPago,String ambientePago,String mpOrderId,String checkoutUrl){}
 private final OrdenRepository repo;private final ProductoRepository productos;private final UsuarioService usuarios;private final MercadoPagoService mp;
 public ReservaService(OrdenRepository repo,ProductoRepository productos,UsuarioService usuarios,MercadoPagoService mp){this.repo=repo;this.productos=productos;this.usuarios=usuarios;this.mp=mp;}
 private Vista vista(Orden o){return new Vista(o.id,o.fechaReserva,o.horaReserva,o.marca,o.modelo,o.anio,o.patente,o.problema,new ArrayList<>(o.items),o.total,o.estado,o.estadoPago,o.ambientePago,o.mpOrderId,o.checkoutUrl);}
 private Orden propia(String id,String actor){return repo.lockById(id,actor).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Reserva no encontrada"));}
 private ResponseStatusException error(HttpStatus s,String m){return new ResponseStatusException(s,m);}
 @Transactional public Vista crear(Solicitud s,String actor){
  var id=s.id().toString();var anterior=repo.findById(id);if(anterior.isPresent()){var existente=propia(id,actor);mp.validarAmbiente(existente);return vista(existente);}
  var now=LocalDateTime.now(ZoneId.of("America/Santiago"));if(!s.fecha().atTime(s.hora()).isAfter(now)||s.fecha().isAfter(now.toLocalDate().plusMonths(3)))throw error(HttpStatus.BAD_REQUEST,"Selecciona fecha y hora futuras, dentro de los próximos tres meses");
  if(s.anio()>now.getYear()+1)throw error(HttpStatus.BAD_REQUEST,"Año inválido");
  var o=new Orden();o.id=id;o.usuario=usuarios.buscar(actor);o.fecha=Instant.now().toString();o.estado="Solicitud pendiente";o.estadoPago="PENDIENTE";o.ambientePago=mp.ambiente();
  o.marca=s.marca().trim();o.modelo=s.modelo().trim();o.anio=s.anio();o.patente=s.patente().trim().toUpperCase(Locale.ROOT);o.fechaReserva=s.fecha().toString();o.horaReserva=s.hora().toString().substring(0,5);o.problema=s.problema();
  o.cliente=new Orden.Cliente();o.cliente.nombre=o.usuario.nombre;o.cliente.email=o.usuario.email;
  var ids=new HashSet<String>();for(var l:s.items()){
   if(!ids.add(l.id())||l.quantity()!=1)throw error(HttpStatus.BAD_REQUEST,"Selecciona cada servicio una sola vez");
   var p=productos.findById(l.id()).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Servicio no encontrado"));if(p.getPrecio()<=0||p.getStock()<=0)throw error(HttpStatus.CONFLICT,"Servicio no disponible");
   var item=new Orden.Item();item.id=p.getId();item.name=p.getNombre();item.price=p.getPrecio();item.quantity=1;o.items.add(item);o.total+=item.price;
  }
  return vista(repo.saveAndFlush(o));
 }
 @Transactional(readOnly=true) public List<Vista> listar(String actor){return repo.findByUsuarioIdOrderByFechaDesc(actor).stream().map(this::vista).toList();}
 @Transactional public Vista iniciar(String id,String actor){var o=propia(id,actor);mp.validarAmbiente(o);if(!"PENDIENTE".equals(o.estadoPago))throw error(HttpStatus.CONFLICT,"Esta reserva no admite un nuevo pago");if(o.mpOrderId!=null)return vista(o);
  var r=mp.crear(o);if(r==null||!(r.get("id") instanceof String mpId)||!(r.get("checkout_url") instanceof String url)||!url.startsWith("https://www.mercadopago.cl/"))throw error(HttpStatus.BAD_GATEWAY,"Respuesta inesperada de Mercado Pago; no se confirmó ningún pago");
  if(mpId.startsWith("ORDTST") != "PRUEBA".equals(mp.ambiente()))throw error(HttpStatus.BAD_GATEWAY,"Las credenciales no corresponden al ambiente de pago");o.mpOrderId=mpId;o.checkoutUrl=url;return vista(o);
 }
 @Transactional public Vista verificar(String id,String actor){var o=propia(id,actor);mp.validarAmbiente(o);if("CANCELADO".equals(o.estadoPago)||o.mpOrderId==null)return vista(o);var r=mp.consultar(o.mpOrderId);
  if(r==null||!Objects.equals(o.mpOrderId,r.get("id"))||!Objects.equals(o.id,r.get("external_reference"))||!"CLP".equals(r.get("currency"))||!MercadoPagoService.montoIgual(r.get("total_amount"),o.total))throw error(HttpStatus.BAD_GATEWAY,"Los datos de la transacción no coinciden con la reserva");
  if("refunded".equals(r.get("status"))||"partially_refunded".equals(r.get("status_detail"))){o.estadoPago="REEMBOLSO";o.estado="Revisar reembolso";}
  else if(MercadoPagoService.acreditado(r,o)){o.estadoPago="ACREDITADO";if("Solicitud pendiente".equals(o.estado)||"Pago no completado".equals(o.estado))o.estado="Pagada - horario por confirmar";}
  else if("charged_back".equals(r.get("status"))){o.estadoPago="EN REVISION";o.estado="Revisar contracargo";}
  else if("ACREDITADO".equals(o.estadoPago)||"REEMBOLSO".equals(o.estadoPago)||"EN REVISION".equals(o.estadoPago)){return vista(o);}
  else if(cerradaSinPago(r)){marcarCancelada(o);}
  else if("failed".equals(r.get("status"))){o.estadoPago="NO ACREDITADO";o.estado="Pago no completado";}
  else{o.estadoPago="PENDIENTE";}
  return vista(o);
 }

 private void marcarCancelada(Orden o){o.estado="Cancelada";o.estadoPago="CANCELADO";o.checkoutUrl=null;}
 private void validarOrdenRemota(Orden o,Map<?,?> r){
  if(r==null||!Objects.equals(o.mpOrderId,r.get("id"))||!Objects.equals(o.id,r.get("external_reference"))||!"CLP".equals(r.get("currency"))||!MercadoPagoService.montoIgual(r.get("total_amount"),o.total))throw error(HttpStatus.BAD_GATEWAY,"Los datos de Mercado Pago no coinciden con la reserva");
 }
 public static boolean admiteCancelarLocal(Orden o){return "PENDIENTE".equals(o.estadoPago)||"NO ACREDITADO".equals(o.estadoPago);}
 // Sólo una orden definitivamente cerrada sin importe pagado puede archivarse sin POST cancel.
 public static boolean cerradaSinPago(Map<?,?> r){
  if(r==null)return false;
  String estado=Objects.toString(r.get("status"),"");
  if("canceled".equals(estado)||"expired".equals(estado))return sinImportePagado(r,true);
  return "failed".equals(estado)&&Set.of("expired","max_attempts_exceeded").contains(Objects.toString(r.get("status_detail"),""))&&sinImportePagado(r,false);
 }
 // El importe puede omitirse en una orden creada o cerrada sin pago.
 // No aceptar importes positivos, datos malformados ni transacciones contradictorias.
 private static boolean sinImportePagado(Map<?,?> r,boolean admiteAusente){
  Object monto=r.get("total_paid_amount");
  if(monto==null?!admiteAusente:!MercadoPagoService.montoIgual(monto,0))return false;
  Object tx=r.get("transactions");
  if(tx==null)return true;
  if(!(tx instanceof Map<?,?> transacciones))return false;
  Object pagos=transacciones.get("payments");
  if(pagos==null)return true;
  if(!(pagos instanceof List<?> lista))return false;
  for(Object dato:lista){
   if(!(dato instanceof Map<?,?> pago))return false;
   Object pagado=pago.get("paid_amount");
   if(pagado!=null&&!MercadoPagoService.montoIgual(pagado,0))return false;
   String estado=Objects.toString(pago.get("status"),"");
   String detalle=Objects.toString(pago.get("status_detail"),"");
   if(Set.of("accredited","partially_refunded","refunded","waiting_capture","in_process","pending_review_manual").contains(detalle))return false;
   if(Set.of("created","canceled","expired","failed").contains(estado))continue;
   if(!admiteAusente&&"action_required".equals(estado)&&Set.of("waiting_payment","waiting_retry","waiting_transfer").contains(detalle))continue;
   return false;
  }
  return true;
 }
 public static boolean impagaCreada(Map<?,?> r){
  if(r==null)return false;
  String estado=Objects.toString(r.get("status"),"");
  String detalle=Objects.toString(r.get("status_detail"),"");
  if("created".equals(estado))return (detalle.isEmpty()||"created".equals(detalle))&&sinImportePagado(r,true);
  return "action_required".equals(estado)&&Set.of("waiting_payment","waiting_retry","waiting_transfer").contains(detalle)&&sinImportePagado(r,false);
 }
 @Transactional public Vista cancelar(String id,String actor,boolean admin){
  // El controlador de administración está protegido por el rol; se comprueba de nuevo aquí.
  if(admin&&!"Administrador".equals(usuarios.buscar(actor).role))throw error(HttpStatus.FORBIDDEN,"Sin permisos");
  var o=admin?repo.lockAdminById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Reserva no encontrada")):propia(id,actor);
  mp.validarAmbiente(o);
  if("CANCELADO".equals(o.estadoPago))return vista(o);
  if(!admiteCancelarLocal(o))throw error(HttpStatus.CONFLICT,"Una reserva pagada o reembolsada no se puede cancelar");
  if(o.mpOrderId==null){marcarCancelada(o);return vista(o);}
  var r=mp.consultar(o.mpOrderId);validarOrdenRemota(o,r);
  if(cerradaSinPago(r)){marcarCancelada(o);return vista(o);}
  if(!impagaCreada(r))throw error(HttpStatus.CONFLICT,"Mercado Pago no permite cancelar en este estado: "+Objects.toString(r.get("status"),"sin estado")+" / "+Objects.toString(r.get("status_detail"),"sin detalle")+". Importe pagado: "+Objects.toString(r.get("total_paid_amount"),"sin informar"));
  mp.cancelar(o);
  var confirmada=mp.consultar(o.mpOrderId);validarOrdenRemota(o,confirmada);
  if(!"canceled".equals(confirmada.get("status"))||!cerradaSinPago(confirmada))throw error(HttpStatus.CONFLICT,"La cancelación aún no se confirma en Mercado Pago");
  marcarCancelada(o);return vista(o);
 }
}
