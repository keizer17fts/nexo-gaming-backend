package cl.luxury.usuarios.correo;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import java.util.Properties;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class CorreoBienvenidaServiceTest {
 @Test void enviaBienvenidaConRemitenteConfigurado() throws Exception {
  JavaMailSender sender=mock(JavaMailSender.class);
  MimeMessage mensaje=new MimeMessage(Session.getInstance(new Properties()));
  when(sender.createMimeMessage()).thenReturn(mensaje);
  new CorreoBienvenidaService(sender,true,"tienda@example.com").alRegistrar(new RegistroCreadoEvent("cliente@example.com","Ana"));
  verify(sender).send(mensaje);
  assertEquals("cliente@example.com",mensaje.getAllRecipients()[0].toString());
  assertEquals("tienda@example.com",mensaje.getFrom()[0].toString());
 }
 @Test void rechazoSmtpNoInvalidaRegistro() {
  JavaMailSender sender=mock(JavaMailSender.class);
  MimeMessage mensaje=new MimeMessage(Session.getInstance(new Properties()));
  when(sender.createMimeMessage()).thenReturn(mensaje);
  doThrow(new MailAuthenticationException("rechazo simulado")).when(sender).send(mensaje);
  assertDoesNotThrow(()->new CorreoBienvenidaService(sender,true,"tienda@example.com").alRegistrar(new RegistroCreadoEvent("cliente@example.com","Ana")));
  verify(sender).send(mensaje);
 }
}
