package cl.allendemotorsport.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cl.allendemotorsport.api.model.Mensaje;
public interface MensajeRepository extends JpaRepository<Mensaje,String>{}
