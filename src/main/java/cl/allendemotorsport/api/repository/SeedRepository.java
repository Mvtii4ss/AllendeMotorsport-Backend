package cl.allendemotorsport.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import cl.allendemotorsport.api.model.SeedMarker;
public interface SeedRepository extends JpaRepository<SeedMarker,String>{}
