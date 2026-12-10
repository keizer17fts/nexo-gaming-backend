package cl.luxury.usuarios.service;
import cl.luxury.usuarios.model.Usuario;
import cl.luxury.usuarios.repository.UsuarioRepository;
import cl.luxury.usuarios.exception.SolicitudInvalidaException;
import com.google.api.client.googleapis.auth.oauth2.*;
import com.google.api.client.json.webtoken.JsonWebSignature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class GoogleLoginServiceTest {
 UsuarioRepository repo; PasswordEncoder encoder; ApplicationEventPublisher eventos; GoogleIdTokenVerifier verifier; GoogleLoginService service; GoogleIdToken.Payload payload;
 @BeforeEach void preparar() throws Exception {
  repo=mock(UsuarioRepository.class);encoder=mock(PasswordEncoder.class);eventos=mock(ApplicationEventPublisher.class);verifier=mock(GoogleIdTokenVerifier.class);service=new GoogleLoginService(repo,encoder,eventos,verifier);
  payload=new GoogleIdToken.Payload();payload.setSubject("google-123");payload.setEmail("ana@gmail.com");payload.setEmailVerified(true);
  when(verifier.verify("valid-token")).thenReturn(new GoogleIdToken(new JsonWebSignature.Header(),payload,new byte[0],new byte[0]));
  when(repo.saveAndFlush(any())).thenAnswer(i->i.getArgument(0));when(encoder.encode(anyString())).thenReturn("hash-aleatorio");
 }
 @Test void creaSinRutNiPasswordLocal(){Usuario u=service.autenticar("valid-token",null,null);assertTrue(u.getId().matches("G[A-F0-9]{8}"));assertNull(u.getRunPublico());assertFalse(u.isPasswordLocal());assertEquals("Cliente",u.getTipo());verify(eventos).publishEvent(any(Object.class));}
 @Test void noExponeElHash(){Usuario u=service.autenticar("valid-token",null,null);assertFalse(new ObjectMapper().valueToTree(u).has("passwordHash"));}
 @Test void rechazaCorreoNoVerificado(){payload.setEmailVerified(false);assertThrows(SolicitudInvalidaException.class,()->service.autenticar("valid-token",null,null));verify(repo,never()).saveAndFlush(any());}
 @Test void rechazaIdentidadIncompleta(){payload.setSubject(null);assertThrows(SolicitudInvalidaException.class,()->service.autenticar("valid-token",null,null));}
 @Test void noVinculaCuentaLocalPorCorreo(){when(repo.existsByCorreo("ana@gmail.com")).thenReturn(true);assertThrows(SolicitudInvalidaException.class,()->service.autenticar("valid-token",null,null));verify(repo,never()).saveAndFlush(any());}
 @Test void conservaIdEHistorial(){Usuario u=new Usuario();u.setRun("GABC12345");u.setGoogleSub("google-123");u.setPasswordLocal(false);when(repo.findByGoogleSub("google-123")).thenReturn(Optional.of(u));assertSame(u,service.autenticar("valid-token",null,null));verify(repo,never()).saveAndFlush(any());verifyNoInteractions(eventos);}
 @Test void loginPosteriorNoCambiaDatos(){Usuario u=new Usuario();u.setRun("190110222");u.setRut("190110222");u.setPasswordHash("original");when(repo.findByGoogleSub("google-123")).thenReturn(Optional.of(u));assertSame(u,service.autenticar("valid-token","123456785","otraClave"));assertEquals("original",u.getPasswordHash());verifyNoInteractions(encoder);}
 @Test void rechazaTokenInvalido(){assertThrows(SolicitudInvalidaException.class,()->service.autenticar("invalid",null,null));verify(repo,never()).saveAndFlush(any());}
}
