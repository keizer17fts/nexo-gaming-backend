package cl.luxury.usuarios;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import java.sql.DriverManager;
import static org.junit.jupiter.api.Assertions.*;
class GoogleMigracionTest {
 @Test void migraSinCambiarIdentificadorDeCuentasExistentes() throws Exception {
  String url="jdbc:h2:mem:migracion_google;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";
  Flyway.configure().dataSource(url,"sa","").locations("classpath:db/migration").target("2").load().migrate();
  try(var c=DriverManager.getConnection(url,"sa","");var s=c.createStatement()) {
   s.execute("INSERT INTO usuarios(run,nombre,apellidos,correo,password_hash,google_sub) VALUES ('GABC12345','Ana','Perez','ana@example.com','hash','google-id'), ('190110222','Juan','Perez','juan@example.com','hash',NULL)");
  }
  Flyway.configure().dataSource(url,"sa","").locations("classpath:db/migration").load().migrate();
  try(var c=DriverManager.getConnection(url,"sa","");var s=c.createStatement()) {
   try(var r=s.executeQuery("SELECT run,rut,password_local FROM usuarios WHERE google_sub IS NOT NULL")) {
    assertTrue(r.next());assertEquals("GABC12345",r.getString(1));assertNull(r.getString(2));assertFalse(r.getBoolean(3));
   }
   try(var r=s.executeQuery("SELECT rut,password_local FROM usuarios WHERE run='190110222'")) {
    assertTrue(r.next());assertEquals("190110222",r.getString(1));assertTrue(r.getBoolean(2));
   }
   s.execute("UPDATE usuarios SET rut='123456785' WHERE run='GABC12345'");
   assertThrows(java.sql.SQLException.class,()->s.execute("UPDATE usuarios SET rut='123456785' WHERE run='190110222'"));
  }
 }
}
