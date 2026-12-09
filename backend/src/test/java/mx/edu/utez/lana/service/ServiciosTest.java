package mx.edu.utez.lana.service;

import mx.edu.utez.lana.dto.CategoriaGasto;
import mx.edu.utez.lana.dto.MovimientoRequest;
import mx.edu.utez.lana.dto.ResumenMes;
import mx.edu.utez.lana.dto.UsuarioRequest;
import mx.edu.utez.lana.model.*;
import mx.edu.utez.lana.repository.*;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Pruebas unitarias de la lógica de negocio (con repositorios simulados). */
class ServiciosTest {

    private final MovimientoRepository movs = Mockito.mock(MovimientoRepository.class);
    private final PresupuestoRepository pres = Mockito.mock(PresupuestoRepository.class);
    private final CategoriaRepository cats = Mockito.mock(CategoriaRepository.class);
    private final UsuarioRepository usuarios = Mockito.mock(UsuarioRepository.class);
    private final MovimientoService movimientoService = new MovimientoService(movs, cats);
    private final PresupuestoService presupuestoService = new PresupuestoService(pres, cats);
    private final ResumenService resumenService = new ResumenService(movs, pres, cats);
    private final CategoriaService categoriaService = new CategoriaService(cats, movs, pres);
    private final UsuarioService usuarioService =
            new UsuarioService(usuarios, movs, pres, new BCryptPasswordEncoder());

    private final Usuario ana = usuario(1L, Rol.USUARIO);
    private final Categoria comida = categoria(1L, "Comida", TipoMovimiento.GASTO);
    private final Categoria transporte = categoria(2L, "Transporte", TipoMovimiento.GASTO);
    private final Categoria salario = categoria(3L, "Salario", TipoMovimiento.INGRESO);

    private static Usuario usuario(Long id, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setEmail("u" + id + "@lana.com");
        u.setRol(rol);
        return u;
    }

    private static Categoria categoria(Long id, String nombre, TipoMovimiento tipo) {
        Categoria c = new Categoria(nombre, tipo, "#112233");
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }

    private Movimiento mov(String monto, TipoMovimiento tipo, Categoria cat, LocalDate fecha) {
        Movimiento m = new Movimiento();
        m.setConcepto("x");
        m.setMonto(new BigDecimal(monto));
        m.setTipo(tipo);
        m.setCategoria(cat);
        m.setFecha(fecha);
        m.setUsuario(ana);
        return m;
    }

    private MovimientoRequest req(TipoMovimiento tipo, Long categoriaId) {
        return new MovimientoRequest("x", new BigDecimal("100"), tipo, categoriaId, LocalDate.now());
    }

    // ---- Movimientos ----

    @Test
    void gastoConCategoriaDeIngresoSeRechaza() {
        when(cats.findById(3L)).thenReturn(Optional.of(salario));
        assertThrows(ReglaNegocioException.class, () -> movimientoService.crear(ana, req(TipoMovimiento.GASTO, 3L)));
    }

    @Test
    void ingresoConCategoriaDeGastoSeRechaza() {
        when(cats.findById(1L)).thenReturn(Optional.of(comida));
        assertThrows(ReglaNegocioException.class, () -> movimientoService.crear(ana, req(TipoMovimiento.INGRESO, 1L)));
    }

    @Test
    void categoriaInexistenteLanzaNoEncontrado() {
        when(cats.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NoEncontradoException.class, () -> movimientoService.crear(ana, req(TipoMovimiento.GASTO, 99L)));
    }

    @Test
    void movimientoValidoSeGuardaConSuDueno() {
        when(cats.findById(1L)).thenReturn(Optional.of(comida));
        when(movs.save(any(Movimiento.class))).thenAnswer(a -> a.getArgument(0));
        Movimiento m = movimientoService.crear(ana, req(TipoMovimiento.GASTO, 1L));
        assertEquals(comida, m.getCategoria());
        assertSame(ana, m.getUsuario());
    }

    @Test
    void noSePuedeEliminarMovimientoAjenoOInexistente() {
        when(movs.findByIdAndUsuarioId(5L, 1L)).thenReturn(Optional.empty());
        assertThrows(NoEncontradoException.class, () -> movimientoService.eliminar(ana, 5L));
    }

    // ---- Presupuestos ----

    @Test
    void presupuestoSoloParaCategoriasDeGasto() {
        when(cats.findById(3L)).thenReturn(Optional.of(salario));
        assertThrows(ReglaNegocioException.class, () -> presupuestoService.fijar(ana, 3L, BigDecimal.TEN));
    }

    @Test
    void limiteDebeSerPositivo() {
        when(cats.findById(1L)).thenReturn(Optional.of(comida));
        assertThrows(ReglaNegocioException.class, () -> presupuestoService.fijar(ana, 1L, BigDecimal.ZERO));
    }

    @Test
    void fijarPresupuestoActualizaExistente() {
        Presupuesto existente = new Presupuesto(ana, comida, new BigDecimal("100"));
        when(cats.findById(1L)).thenReturn(Optional.of(comida));
        when(pres.findByUsuarioIdAndCategoriaId(1L, 1L)).thenReturn(Optional.of(existente));
        when(pres.save(any(Presupuesto.class))).thenAnswer(a -> a.getArgument(0));
        assertEquals(new BigDecimal("500"), presupuestoService.fijar(ana, 1L, new BigDecimal("500")).getLimite());
    }

    // ---- Resumen ----

    @Test
    void nivelesDePresupuesto() {
        assertEquals(NivelPresupuesto.OK, ResumenService.nivelPara(79.9));
        assertEquals(NivelPresupuesto.CERCA, ResumenService.nivelPara(80));
        assertEquals(NivelPresupuesto.CERCA, ResumenService.nivelPara(100));
        assertEquals(NivelPresupuesto.EXCEDIDO, ResumenService.nivelPara(100.1));
    }

    @Test
    void resumenCalculaTotalesPorcentajesYNiveles() {
        YearMonth mes = YearMonth.of(2026, 5);
        YearMonth anterior = mes.minusMonths(1);
        LocalDate d = mes.atDay(10);
        when(cats.findAllByOrderByTipoAscNombreAsc()).thenReturn(List.of(comida, transporte, salario));
        when(movs.findByUsuarioIdAndFechaBetweenOrderByFechaDescIdDesc(1L, mes.atDay(1), mes.atEndOfMonth()))
                .thenReturn(List.of(
                        mov("1000", TipoMovimiento.INGRESO, salario, d),
                        mov("300", TipoMovimiento.GASTO, comida, d),
                        mov("100", TipoMovimiento.GASTO, comida, d),
                        mov("100", TipoMovimiento.GASTO, transporte, d)));
        when(movs.findByUsuarioIdAndFechaBetweenOrderByFechaDescIdDesc(1L, anterior.atDay(1), anterior.atEndOfMonth()))
                .thenReturn(List.of(mov("250", TipoMovimiento.GASTO, comida, anterior.atDay(3))));
        when(pres.findByUsuarioId(1L)).thenReturn(List.of(new Presupuesto(ana, comida, new BigDecimal("350"))));

        ResumenMes r = resumenService.resumen(ana, mes);

        assertEquals(new BigDecimal("1000"), r.ingresos());
        assertEquals(new BigDecimal("500"), r.gastos());
        assertEquals(new BigDecimal("500"), r.balance());
        assertEquals(new BigDecimal("250"), r.gastosMesAnterior());
        assertEquals(2, r.categorias().size()); // solo categorías de gasto

        CategoriaGasto c1 = r.categorias().get(0);
        assertEquals("Comida", c1.categoria().getNombre());
        assertEquals(80.0, c1.porcentaje());
        assertEquals(114.3, c1.usoPresupuesto());
        assertEquals(NivelPresupuesto.EXCEDIDO, c1.nivel());

        CategoriaGasto c2 = r.categorias().get(1);
        assertEquals(NivelPresupuesto.SIN_PRESUPUESTO, c2.nivel());
        assertNull(c2.usoPresupuesto());
    }

    @Test
    void resumenSinMovimientosNoDivideEntreCero() {
        when(cats.findAllByOrderByTipoAscNombreAsc()).thenReturn(List.of(comida));
        when(movs.findByUsuarioIdAndFechaBetweenOrderByFechaDescIdDesc(any(), any(), any())).thenReturn(List.of());
        when(pres.findByUsuarioId(1L)).thenReturn(List.of());
        ResumenMes r = resumenService.resumen(ana, YearMonth.of(2026, 5));
        assertEquals(0, r.gastos().signum());
        assertTrue(r.categorias().stream().allMatch(c -> c.porcentaje() == 0));
    }

    // ---- Categorías (SuperAdmin) ----

    @Test
    void categoriaConMovimientosNoSeElimina() {
        when(cats.findById(1L)).thenReturn(Optional.of(comida));
        when(movs.existsByCategoriaId(1L)).thenReturn(true);
        assertThrows(ReglaNegocioException.class, () -> categoriaService.eliminar(1L));
    }

    @Test
    void categoriaSinUsoSeElimina() {
        when(cats.findById(1L)).thenReturn(Optional.of(comida));
        categoriaService.eliminar(1L);
        verify(cats).delete(comida);
    }

    // ---- Usuarios (SuperAdmin) ----

    @Test
    void superAdminNoPuedeEliminarseASiMismo() {
        Usuario admin = usuario(9L, Rol.SUPERADMIN);
        when(usuarios.findById(9L)).thenReturn(Optional.of(admin));
        assertThrows(ReglaNegocioException.class, () -> usuarioService.eliminar(admin, 9L));
    }

    @Test
    void superAdminNoPuedeQuitarseElRol() {
        Usuario admin = usuario(9L, Rol.SUPERADMIN);
        when(usuarios.findById(9L)).thenReturn(Optional.of(admin));
        when(usuarios.findByEmailIgnoreCase("a@b.com")).thenReturn(Optional.empty());
        UsuarioRequest r = new UsuarioRequest("Admin", "a@b.com", null, Rol.USUARIO, true);
        assertThrows(ReglaNegocioException.class, () -> usuarioService.actualizar(admin, 9L, r));
    }

    @Test
    void usuarioNuevoGuardaLaClaveCifrada() {
        when(usuarios.existsByEmailIgnoreCase("n@b.com")).thenReturn(false);
        when(usuarios.save(any(Usuario.class))).thenAnswer(a -> a.getArgument(0));
        Usuario u = usuarioService.crear(new UsuarioRequest("Nuevo", "N@B.com", "clave12345", Rol.USUARIO, true));
        assertEquals("n@b.com", u.getEmail());
        assertNotEquals("clave12345", u.getPassword());
        assertTrue(new BCryptPasswordEncoder().matches("clave12345", u.getPassword()));
    }

    @Test
    void usuarioNuevoExigeClaveDeAlMenos8Caracteres() {
        assertThrows(ReglaNegocioException.class,
                () -> usuarioService.crear(new UsuarioRequest("N", "n@b.com", "corta", Rol.USUARIO, true)));
    }
}