package cl.luxury.catalogo.service;

import cl.luxury.catalogo.exception.*;
import cl.luxury.catalogo.model.Producto;
import cl.luxury.catalogo.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.*;
import org.junit.jupiter.api.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductoServiceTest {
    ProductoRepository productos;
    CategoriaRepository categorias;
    OfertaRepository ofertas;
    AlertaStockService alertas;
    ProductoService servicio;
    ValidatorFactory factory;
    ObjectMapper mapper = new ObjectMapper();

    @BeforeEach void preparar() {
        productos = mock(ProductoRepository.class);
        categorias = mock(CategoriaRepository.class);
        ofertas = mock(OfertaRepository.class);
        alertas = mock(AlertaStockService.class);
        factory = Validation.buildDefaultValidatorFactory();
        servicio = new ProductoService(productos, categorias, ofertas, mapper, factory.getValidator(), alertas);
    }
    @AfterEach void cerrar() { factory.close(); }
    Producto producto() {
        Producto p = new Producto(); p.setCodigo("PRUEBA-1"); p.setNombre("Perfume");
        p.setMarca("Marca"); p.setPrecio(28000); p.setStock(5); return p;
    }
    @Test void rechazaCodigoDuplicadoSinGuardar() {
        when(productos.existsByCodigo("PRUEBA-1")).thenReturn(true);
        assertThrows(ConflictoException.class, () -> servicio.crear(producto()));
        verify(productos, never()).save(any());
    }
    @Test void rechazaCategoriaInexistente() {
        Producto p = producto(); p.setCategoria("no-existe");
        assertThrows(SolicitudInvalidaException.class, () -> servicio.crear(p));
        verify(productos, never()).save(any());
    }
    @Test void informaProductoInexistente() {
        assertThrows(NoEncontradoException.class, () -> servicio.obtener(99L));
    }
    @Test void rechazaStockNegativoEnModificacion() {
        when(productos.findById(1L)).thenReturn(Optional.of(producto()));
        assertThrows(ConstraintViolationException.class, () -> servicio.modificar(1L, mapper.createObjectNode().put("stock", -1)));
        verify(productos, never()).save(any());
        verifyNoInteractions(alertas);
    }
    @Test void rechazaPrecioNegativoEnModificacion() {
        when(productos.findById(1L)).thenReturn(Optional.of(producto()));
        assertThrows(ConstraintViolationException.class, () -> servicio.modificar(1L, mapper.createObjectNode().put("precio", -1)));
        verify(productos, never()).save(any());
    }
    @Test void avisaCuandoUnProductoAgotadoSeRepone() {
        Producto anterior = producto(); anterior.setStock(0);
        when(productos.findById(1L)).thenReturn(Optional.of(anterior));
        when(productos.save(any())).thenAnswer(i -> i.getArgument(0));
        Producto resultado = servicio.actualizar(1L, producto());
        assertEquals(1L, resultado.getId()); assertEquals(5, resultado.getStock());
        verify(alertas).avisarReposicion(1L);
    }
    @Test void noAvisaSiYaHabiaStock() {
        when(productos.findById(1L)).thenReturn(Optional.of(producto()));
        when(productos.save(any())).thenAnswer(i -> i.getArgument(0));
        servicio.actualizar(1L, producto()); verifyNoInteractions(alertas);
    }

    @Test void aplicaMayorOfertaVigenteSinCambiarPrecioBase() {
        Producto p = producto(); p.setId(1L);
        when(productos.findById(1L)).thenReturn(Optional.of(p));
        when(ofertas.findByActivaOrderByIdAsc(true)).thenReturn(java.util.List.of(oferta(15, null), oferta(25, java.time.LocalDate.now())));
        Producto r = servicio.obtener(1L);
        assertEquals(28000, r.getPrecio());
        assertEquals(21000, r.getPrecioFinal());
        assertEquals(25, r.getDescuentoOferta());
        verify(productos, never()).save(any());
    }
    @Test void ignoraOfertasVencidas() {
        Producto p=producto(); p.setId(1L);
        when(productos.findById(1L)).thenReturn(Optional.of(p));
        when(ofertas.findByActivaOrderByIdAsc(true)).thenReturn(java.util.List.of(oferta(50, java.time.LocalDate.now().minusDays(1))));
        assertEquals(28000, servicio.obtener(1L).getPrecioFinal());
    }
    @Test void noAplicaOfertaDeOtraVariante() {
        Producto p=producto(); p.setId(2L);
        when(productos.findById(2L)).thenReturn(Optional.of(p));
        when(ofertas.findByActivaOrderByIdAsc(true)).thenReturn(java.util.List.of(oferta(50, null)));
        assertEquals(28000, servicio.obtener(2L).getPrecioFinal());
    }
    private cl.luxury.catalogo.model.Oferta oferta(int porcentaje, java.time.LocalDate hasta) {
        var o=new cl.luxury.catalogo.model.Oferta(); o.setProductoId(1L);o.setDescuento(porcentaje);o.setActiva(true);o.setVigenteHasta(hasta);return o;
    }
}
