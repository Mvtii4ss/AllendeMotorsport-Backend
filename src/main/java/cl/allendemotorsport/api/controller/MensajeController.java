package cl.allendemotorsport.api.controller;

import cl.allendemotorsport.api.model.Mensaje;
import cl.allendemotorsport.api.service.MensajeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/mensajes") public class MensajeController {
 private final MensajeService service;public MensajeController(MensajeService service){this.service=service;}
 @GetMapping public List<Mensaje> listar(){return service.listar();}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Mensaje crear(@Valid @RequestBody MensajeService.Datos d){return service.crear(d);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void eliminar(@PathVariable String id){service.eliminar(id);}
}
