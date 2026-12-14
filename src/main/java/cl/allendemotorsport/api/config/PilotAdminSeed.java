package cl.allendemotorsport.api.config;
import cl.allendemotorsport.api.model.Usuario;
import cl.allendemotorsport.api.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Value;
import java.util.*;
import java.nio.charset.StandardCharsets;

@Component
public class PilotAdminSeed implements ApplicationRunner {
    private final UsuarioRepository users;
    private final PasswordEncoder encoder;
    private final String ambiente,email,password,invite;
    public PilotAdminSeed(UsuarioRepository users,PasswordEncoder encoder,
            @Value("${MP_AMBIENTE:PRUEBA}") String ambiente,
            @Value("${PILOT_ADMIN_EMAIL:}") String email,
            @Value("${PILOT_ADMIN_PASSWORD:}") String password,
            @Value("${REGISTRATION_INVITE:}") String invite) {
        this.users=users;this.encoder=encoder;this.ambiente=ambiente;this.email=email.trim().toLowerCase(Locale.ROOT);this.password=password;this.invite=invite;
    }
    @Override @Transactional public void run(ApplicationArguments args) {
        if (!"PRODUCCION".equalsIgnoreCase(ambiente)) return;
        if (invite.length()<16) throw new IllegalArgumentException("REGISTRATION_INVITE requiere al menos 16 caracteres");
        if (!email.matches("[^@\\s]+@(gmail\\.com|duoc\\.cl|profesor\\.duoc\\.cl)")) throw new IllegalArgumentException("Configura PILOT_ADMIN_EMAIL");
        if (users.findByEmail(email).isPresent()) {
            if (!"Administrador".equals(users.findByEmail(email).orElseThrow().role)) throw new IllegalStateException("El correo del administrador ya pertenece a otra cuenta");
            return;
        }
        if (password.length()<12 || password.getBytes(StandardCharsets.UTF_8).length>72) throw new IllegalArgumentException("PILOT_ADMIN_PASSWORD: 12 a 72 bytes");
        var u=new Usuario();u.id=UUID.randomUUID().toString();u.email=email;u.nombre="Administrador AllendeMotorsport";u.role="Administrador";u.passwordHash=encoder.encode(password);users.save(u);
    }
}
