package cl.allendemotorsport.api;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import cl.allendemotorsport.api.model.Producto;
import cl.allendemotorsport.api.service.OrdenService;
import cl.allendemotorsport.api.service.UsuarioService;
class ReglasNegocioTests {
 @Test void run(){assertTrue(UsuarioService.validarRun("123456785"));assertFalse(UsuarioService.validarRun("12345678K"));}
 @Test void precioReserva(){Producto p=new Producto();p.setId("SER-001");p.setPrecio(5000);assertEquals(5000,OrdenService.precioFinal(p));p.setId("OTRO");assertEquals(5000,OrdenService.precioFinal(p));}
}
