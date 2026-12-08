package cl.luxury.usuarios.service;

import cl.luxury.usuarios.exception.SolicitudInvalidaException;
import cl.luxury.usuarios.correo.RegistroCreadoEvent;
import cl.luxury.usuarios.model.Usuario;
import cl.luxury.usuarios.repository.UsuarioRepository;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;

@Service
public class GoogleLoginService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher eventos;
    private final GoogleIdTokenVerifier verifier;

    @org.springframework.beans.factory.annotation.Autowired
    public GoogleLoginService(UsuarioRepository usuarios, PasswordEncoder encoder,
                              ApplicationEventPublisher eventos,
                              @Value("${luxury.google.client-id}") String clientId) throws GeneralSecurityException, IOException {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.eventos = eventos;
        if (clientId == null || clientId.isBlank()) {
            this.verifier = null; return;
        }
        this.verifier = new GoogleIdTokenVerifier.Builder(
                GoogleNetHttpTransport.newTrustedTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(clientId))
                .build();
    }

    @Transactional
    public Usuario autenticar(String credential, String run, String password) {
        if (verifier == null) throw new SolicitudInvalidaException("Configura GOOGLE_CLIENT_ID para habilitar Google.");
        final GoogleIdToken token;
        try {
            token = verifier.verify(credential);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException ex) {
            throw new SolicitudInvalidaException("No se pudo verificar la identidad de Google.");
        }
        if (token == null || token.getPayload() == null) {
            throw new SolicitudInvalidaException("Credencial de Google inválida o vencida.");
        }
        GoogleIdToken.Payload payload = token.getPayload();
        if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
            throw new SolicitudInvalidaException("Google no ha verificado este correo electrónico.");
        }
        String sub = payload.getSubject();
        String correo = payload.getEmail();
        if (sub == null || sub.isBlank() || correo == null || correo.isBlank()) {
            throw new SolicitudInvalidaException("Google no entregó los datos necesarios.");
        }
        correo = correo.trim().toLowerCase(Locale.ROOT);
        return completar(payload, sub, correo, run, password);
    }

    GoogleLoginService(UsuarioRepository usuarios, PasswordEncoder encoder,
                       ApplicationEventPublisher eventos, GoogleIdTokenVerifier verifier) {
        this.usuarios = usuarios; this.encoder = encoder;
        this.eventos = eventos; this.verifier = verifier;
    }

    private Usuario completar(GoogleIdToken.Payload payload, String sub, String correo,
                              String run, String password) {
        Usuario usuario = usuarios.findByGoogleSub(sub).orElse(null);
        boolean nuevo = usuario == null;
        if (nuevo && usuarios.existsByCorreo(correo)) {
            throw new SolicitudInvalidaException("Ya existe una cuenta con ese correo. Ingresa con tu contraseña habitual.");
        }
        if (!nuevo) return usuario;
        usuario = new Usuario();
        usuario.setRun("G" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT));
        usuario.setGoogleSub(sub);
        usuario.setCorreo(correo);
        usuario.setNombre(recortar((String) payload.get("given_name"), 50, "Cliente"));
        usuario.setApellidos(recortar((String) payload.get("family_name"), 100, "Google"));
        usuario.setTipo("Cliente");
        usuario.setRut(null);
        usuario.setPasswordHash(encoder.encode(UUID.randomUUID().toString()));
        usuario.setPasswordLocal(false);
        Usuario guardado = usuarios.saveAndFlush(usuario);
        if (nuevo) eventos.publishEvent(new RegistroCreadoEvent(guardado.getCorreo(), guardado.getNombre()));
        return guardado;
    }

    private String recortar(String texto, int max, String defecto) {
        String limpio = texto == null || texto.isBlank() ? defecto : texto.trim();
        return limpio.substring(0, Math.min(limpio.length(), max));
    }
}
