package cl.allendemotorsport.api.config;

import cl.allendemotorsport.api.model.*;
import cl.allendemotorsport.api.repository.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import java.util.UUID;
@Component public class DemoSeed implements ApplicationRunner {
 private final ProductoRepository products;private final UsuarioRepository users;private final SeedRepository seeds;private final PasswordEncoder encoder;private final String password;
 public DemoSeed(ProductoRepository products,UsuarioRepository users,SeedRepository seeds,PasswordEncoder encoder,@Value("${app.demo-password}") String password){this.products=products;this.users=users;this.seeds=seeds;this.encoder=encoder;this.password=password;}
 @Override @Transactional public void run(ApplicationArguments args){if(!seeds.existsById("catalog-v1")){
  add("SER-001","Diagnóstico y cotización general",5000,"/servicios/ser-001.svg","Diagnóstico","Inspección inicial para identificar síntomas y preparar una cotización de reparación.");
  add("SER-002","Escáner automotriz",15000,"/servicios/ser-002.svg","Diagnóstico","Lectura de códigos de falla y evaluación inicial de los sistemas electrónicos.");
  add("SER-003","Cambio de aceite y filtros",10000,"/servicios/ser-003.svg","Mantención","Reserva para evaluar el cambio de aceite y filtros según el vehículo.");
  add("SER-004","Revisión de frenos",8000,"/servicios/ser-004.svg","Seguridad","Inspección del sistema de frenado y evaluación de desgaste.");
  add("SER-005","Revisión de suspensión",10000,"/servicios/ser-005.svg","Seguridad","Evaluación inicial de amortiguadores, ruidos y componentes de suspensión.");
  add("SER-006","Diagnóstico eléctrico",15000,"/servicios/ser-006.svg","Diagnóstico","Revisión inicial del sistema eléctrico, batería y carga.");
  add("SER-007","Inspección precompra",20000,"/servicios/ser-007.svg","Inspección","Evaluación de un vehículo usado antes de concretar su compra.");
  add("SER-008","Preparación para revisión técnica",12000,"/servicios/ser-008.svg","Inspección","Chequeo de elementos relevantes antes de la revisión técnica.");
  add("SER-009","Mantención preventiva",15000,"/servicios/ser-009.svg","Mantención","Revisión programada de componentes y consumibles del vehículo.");
  add("SER-010","Revisión de aire acondicionado",10000,"/servicios/ser-010.svg","Mantención","Evaluación inicial del funcionamiento del sistema de climatización.");
 var marker=new SeedMarker();marker.id="catalog-v1";seeds.save(marker);}
 if(!password.isBlank()){if(password.length()<6||password.length()>10)throw new IllegalArgumentException("DEMO_PASSWORD: 6 a 10 caracteres");user("admin@duoc.cl","Admin AllendeMotorsport","Administrador");user("vendedor@profesor.duoc.cl","Mecánico Taller","Vendedor");user("cliente@gmail.com","Juan Pérez","Cliente");}}
 private void add(String id,String name,int price,String image,String category,String description){if(products.existsById(id))return;var p=new Producto();p.setId(id);p.setNombre(name);p.setPrecio(price);p.setImagenUrl(image);p.setCategoria(category);p.setDescripcion(description);p.setStock(20);p.setStockCritico(3);products.save(p);}
 private void user(String email,String name,String role){if(users.findByEmail(email).isPresent())return;var u=new Usuario();u.id=UUID.randomUUID().toString();u.email=email;u.nombre=name;u.role=role;u.passwordHash=encoder.encode(password);users.save(u);}
}
