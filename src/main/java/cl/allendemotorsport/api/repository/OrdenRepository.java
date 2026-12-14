package cl.allendemotorsport.api.repository;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import cl.allendemotorsport.api.model.Orden;
import java.util.*;
public interface OrdenRepository extends JpaRepository<Orden,String>{
 List<Orden> findByUsuarioIdOrderByFechaDesc(String usuarioId);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select o from Orden o where o.id=:id and o.usuario.id=:actor")
 Optional<Orden> lockById(@Param("id") String id,@Param("actor") String actor);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select o from Orden o where o.id=:id")
 Optional<Orden> lockAdminById(@Param("id") String id);
 @Query("select o.id, o.usuario.id from Orden o where o.mpOrderId=:mpId")
 List<Object[]> findReservaAndOwner(@Param("mpId") String mpId);
}
