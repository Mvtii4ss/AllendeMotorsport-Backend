package cl.allendemotorsport.api;
import cl.allendemotorsport.api.controller.MercadoPagoWebhookController;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WebhookTests {
 @Test void validaFirmaYRechazaAlteraciones() {
  String sig="ts=1780000000,v1=4a163579fa36598bc4d9c5ec093a1ef3bec64bd11500fd0895935358955d5cc4";
  assertTrue(MercadoPagoWebhookController.firmaValida("fixture-secret","ORDTEST123",sig,"req-123"));
  assertFalse(MercadoPagoWebhookController.firmaValida("fixture-secret","ORDTEST124",sig,"req-123"));
  assertFalse(MercadoPagoWebhookController.firmaValida("wrong","ORDTEST123",sig,"req-123"));
 }
}
