package cl.allendemotorsport.api.controller;
import cl.allendemotorsport.api.service.ReservaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
@RestController @RequestMapping("/api/v1/reservas")
public class ReservaController {
 private final ReservaService service;
 public ReservaController(ReservaService service){this.service=service;}
 @PostMapping public ReservaService.Vista crear(@Valid @RequestBody ReservaService.Solicitud s,Principal p){return service.crear(s,p.getName());}
 @GetMapping public List<ReservaService.Vista> listar(Principal p){return service.listar(p.getName());}
 @PostMapping("/{id}/pago") public ReservaService.Vista pago(@PathVariable String id,Principal p){return service.iniciar(id,p.getName());}
 @PostMapping("/{id}/verificar") public ReservaService.Vista verificar(@PathVariable String id,Principal p){return service.verificar(id,p.getName());}
 @PostMapping("/{id}/cancelar") public ReservaService.Vista cancelar(@PathVariable String id,Principal p){return service.cancelar(id,p.getName(),false);}
}
