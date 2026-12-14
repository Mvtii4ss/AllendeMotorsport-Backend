package cl.allendemotorsport.api.service;

import cl.allendemotorsport.api.model.*;
import cl.allendemotorsport.api.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import java.time.Instant;

@Service public class OrdenService {
 public record Entrega(@NotBlank @Size(max=100) String nombre,@NotBlank @Email @Size(max=100) String email,@NotBlank @Size(max=100) String region,@NotBlank @Size(max=100) String comuna,@NotBlank @Size(max=300) String direccion,@Size(max=300) String indicaciones,@Pattern(regexp="estandar|retiro") String envio){}
 public record Linea(@NotBlank @Size(max=30) String id,@Min(1) @Max(1000) int quantity){}
 public record Compra(@NotNull @Valid Entrega cliente,@NotEmpty @Size(max=100) List<@NotNull @Valid Linea> items){}
 public record Vista(String id,String fecha,Orden.Cliente cliente,List<Orden.Item> items,long total,String estado,String estadoPago,String ambientePago,String marca,String modelo,Integer anio,String patente,String fechaReserva,String horaReserva,String problema){}
 private final OrdenRepository repo;private final ProductoRepository products;private final UsuarioService users;
 public OrdenService(OrdenRepository repo,ProductoRepository products,UsuarioService users){this.repo=repo;this.products=products;this.users=users;}
 private Vista vista(Orden o){return new Vista(o.id,o.fecha,o.cliente,new ArrayList<>(o.items),o.total,o.estado,o.estadoPago,o.ambientePago,o.marca,o.modelo,o.anio,o.patente,o.fechaReserva,o.horaReserva,o.problema);}
 @Transactional(readOnly=true) public List<Vista> listar(){return repo.findAll().stream().map(this::vista).toList();}
 @Transactional(readOnly=true) public Vista buscar(String id){return vista(get(id));}
 private Orden get(String id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Orden no encontrada"));}
 public static int precioFinal(Producto p){return p.getPrecio();}
 @Transactional public Vista crear(Compra c,String actor){throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Pago y reserva todavía no habilitados");}
 @Transactional public Vista estado(String id,String estado){var o=get(id);if(!"ACREDITADO".equals(o.estadoPago))throw new ResponseStatusException(HttpStatus.CONFLICT,"El pago debe estar acreditado");if(!List.of("Confirmada","En atención","Finalizada").contains(estado))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Estado inválido");o.estado=estado;return vista(o);}
 // Eliminación administrativa del historial; no implica devolución de inventario.
 @Transactional public void eliminar(String id){throw new ResponseStatusException(HttpStatus.CONFLICT,"No se elimina el historial de pagos");}
}
