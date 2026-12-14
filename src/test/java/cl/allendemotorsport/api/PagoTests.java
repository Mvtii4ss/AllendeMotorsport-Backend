package cl.allendemotorsport.api;
import cl.allendemotorsport.api.model.Orden;
import cl.allendemotorsport.api.service.MercadoPagoService;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PagoTests {
 @Test void soloConfirmaPagoAcreditadoConMontoYReferenciaCorrectos(){
  var o=new Orden();o.id="reserva-1";o.mpOrderId="ORD1";o.total=5000;
  var r=new HashMap<String,Object>(Map.of("id","ORD1","external_reference","reserva-1","currency","CLP","status","processed","status_detail","accredited","total_amount","5000","total_paid_amount","5000"));
  assertTrue(MercadoPagoService.acreditado(r,o));r.put("total_paid_amount","4999");assertFalse(MercadoPagoService.acreditado(r,o));r.put("total_paid_amount","5000");r.put("status","created");assertFalse(MercadoPagoService.acreditado(r,o));r.put("status","processed");r.put("external_reference","otra");assertFalse(MercadoPagoService.acreditado(r,o));
 }
}
