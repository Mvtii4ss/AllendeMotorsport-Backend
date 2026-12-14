package cl.allendemotorsport.api;
import cl.allendemotorsport.api.model.Orden;
import cl.allendemotorsport.api.service.*;
import cl.allendemotorsport.api.repository.*;
import java.util.Optional;
import org.springframework.web.server.ResponseStatusException;
import static org.mockito.Mockito.*;
import java.util.Map;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CancelacionTests {
 @Test void bloqueaPagadasReembolsadasYCanceladas(){var o=new Orden();for(String s:new String[]{"ACREDITADO","REEMBOLSO","CANCELADO"}){o.estadoPago=s;assertFalse(ReservaService.admiteCancelarLocal(o));}o.estadoPago="PENDIENTE";assertTrue(ReservaService.admiteCancelarLocal(o));}
 @Test void soloOrdenCreadaSinDineroPagado(){assertTrue(ReservaService.impagaCreada(Map.of("status","created","total_paid_amount","0.00")));assertFalse(ReservaService.impagaCreada(Map.of("status","created","total_paid_amount","1")));assertFalse(ReservaService.impagaCreada(Map.of("status","action_required","total_paid_amount","0")));assertFalse(ReservaService.impagaCreada(Map.of("status","processed","total_paid_amount","5000")));assertTrue(ReservaService.impagaCreada(Map.of("status","created")));}

 @Test void permiteEsperandoPagoPeroNoAutorizadoNiEnProceso(){
  for(String detalle:new String[]{"waiting_payment","waiting_retry","waiting_transfer"}){
   assertTrue(ReservaService.impagaCreada(Map.of("status","action_required","status_detail",detalle,"total_paid_amount","0.00")));
   assertFalse(ReservaService.impagaCreada(Map.of("status","action_required","status_detail",detalle,"total_paid_amount","5000")));
  }
  assertFalse(ReservaService.impagaCreada(Map.of("status","action_required","status_detail","waiting_capture","total_paid_amount","0")));
  assertFalse(ReservaService.impagaCreada(Map.of("status","processing","status_detail","in_process","total_paid_amount","0")));
  assertFalse(ReservaService.impagaCreada(Map.of("status","action_required","status_detail","waiting_payment")));
 }
 @Test void confirmaCancelacionDeOrdenEsperandoPago(){
  var repo=mock(OrdenRepository.class);var mp=mock(MercadoPagoService.class);var svc=new ReservaService(repo,mock(ProductoRepository.class),mock(UsuarioService.class),mp);
  var o=new Orden();o.id="r";o.estadoPago="PENDIENTE";o.mpOrderId="ORD1";o.total=5000;o.checkoutUrl="https://www.mercadopago.cl/checkout";
  when(repo.lockById("r","cliente")).thenReturn(Optional.of(o));
  var pendiente=Map.of("id","ORD1","external_reference","r","currency","CLP","total_amount","5000","total_paid_amount","0","status","action_required","status_detail","waiting_payment");
  var cancelada=Map.of("id","ORD1","external_reference","r","currency","CLP","total_amount","5000","total_paid_amount","0","status","canceled");
  doReturn(pendiente,cancelada).when(mp).consultar("ORD1");
  assertEquals("CANCELADO",svc.cancelar("r","cliente",false).estadoPago());verify(mp).cancelar(o);assertNull(o.checkoutUrl);
 }

 @Test void cancelaLocalSinOrdenRemotaYNoReabre(){
  var repo=mock(OrdenRepository.class);var mp=mock(MercadoPagoService.class);var svc=new ReservaService(repo,mock(ProductoRepository.class),mock(UsuarioService.class),mp);
  var o=new Orden();o.id="r";o.estadoPago="PENDIENTE";o.estado="Solicitud pendiente";
  when(repo.lockById("r","cliente")).thenReturn(Optional.of(o));
  assertEquals("CANCELADO",svc.cancelar("r","cliente",false).estadoPago());assertNull(o.checkoutUrl);
  assertThrows(ResponseStatusException.class,()->svc.iniciar("r","cliente"));verify(mp,never()).cancelar(o);
 }
 @Test void noCancelaUnaOrdenRemotaYaPagada(){
  var repo=mock(OrdenRepository.class);var mp=mock(MercadoPagoService.class);var svc=new ReservaService(repo,mock(ProductoRepository.class),mock(UsuarioService.class),mp);
  var o=new Orden();o.id="r";o.estadoPago="PENDIENTE";o.mpOrderId="ORD1";o.total=5000;
  when(repo.lockById("r","cliente")).thenReturn(Optional.of(o));
  doReturn(Map.of("id","ORD1","external_reference","r","currency","CLP","total_amount","5000","total_paid_amount","5000","status","processed")).when(mp).consultar("ORD1");
  assertThrows(ResponseStatusException.class,()->svc.cancelar("r","cliente",false));assertEquals("PENDIENTE",o.estadoPago);verify(mp,never()).cancelar(o);
 }
 @Test void soloConfirmaAlCerrarOrdenRemota(){
  var repo=mock(OrdenRepository.class);var mp=mock(MercadoPagoService.class);var svc=new ReservaService(repo,mock(ProductoRepository.class),mock(UsuarioService.class),mp);
  var o=new Orden();o.id="r";o.estadoPago="PENDIENTE";o.mpOrderId="ORD1";o.total=5000;o.checkoutUrl="https://www.mercadopago.cl/checkout";
  when(repo.lockById("r","cliente")).thenReturn(Optional.of(o));
  var creada=Map.of("id","ORD1","external_reference","r","currency","CLP","total_amount","5000","total_paid_amount","0","status","created");
  var cancelada=Map.of("id","ORD1","external_reference","r","currency","CLP","total_amount","5000","total_paid_amount","0","status","canceled");
  doReturn(creada,cancelada).when(mp).consultar("ORD1");
  assertEquals("CANCELADO",svc.cancelar("r","cliente",false).estadoPago());verify(mp).cancelar(o);assertNull(o.checkoutUrl);
 }

 @Test void admiteImporteOmitidoSoloEnEstadosSeguros(){
  assertTrue(ReservaService.impagaCreada(Map.of("status","created")));
  assertTrue(ReservaService.cerradaSinPago(Map.of("status","canceled")));
  assertTrue(ReservaService.cerradaSinPago(Map.of("status","expired")));
  assertFalse(ReservaService.impagaCreada(Map.of("status","processing")));
  assertFalse(ReservaService.impagaCreada(Map.of("status","created","total_paid_amount","desconocido")));
  assertFalse(ReservaService.cerradaSinPago(Map.of("status","canceled","total_paid_amount","5000")));
  assertFalse(ReservaService.cerradaSinPago(Map.of("status","refunded")));
  for(String estado:List.of("processed","processing","authorized","refunded")){
   var tx=Map.of("payments",List.of(Map.of("status",estado)));
   assertFalse(ReservaService.impagaCreada(Map.of("status","created","transactions",tx)));
   assertFalse(ReservaService.cerradaSinPago(Map.of("status","canceled","transactions",tx)));
  }
  var txPagada=Map.of("payments",List.of(Map.of("status","created","paid_amount","5000")));
  assertFalse(ReservaService.impagaCreada(Map.of("status","created","transactions",txPagada)));
 }
 @Test void cancelaOrdenRealSinImporteInformado(){
  var repo=mock(OrdenRepository.class);var mp=mock(MercadoPagoService.class);var svc=new ReservaService(repo,mock(ProductoRepository.class),mock(UsuarioService.class),mp);
  var o=new Orden();o.id="r";o.estadoPago="PENDIENTE";o.mpOrderId="ORD1";o.total=5000;o.checkoutUrl="https://www.mercadopago.cl/checkout";
  when(repo.lockById("r","cliente")).thenReturn(Optional.of(o));
  var creada=Map.of("id","ORD1","external_reference","r","currency","CLP","total_amount","5000","status","created");
  var cancelada=Map.of("id","ORD1","external_reference","r","currency","CLP","total_amount","5000","status","canceled");
  doReturn(creada,cancelada).when(mp).consultar("ORD1");
  assertEquals("CANCELADO",svc.cancelar("r","cliente",false).estadoPago());verify(mp).cancelar(o);assertNull(o.checkoutUrl);
 }
}
