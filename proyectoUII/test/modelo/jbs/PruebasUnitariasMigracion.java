package modelo.jbs;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.sql.Date;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import modelo.Articulo;
import modelo.Cliente;
import modelo.Usuario;
import modelo.filtro.FiltroAcceso;
import modelo.servicios.CatalogoArticulos;
import modelo.validadores.ValidarFechaSalida;
import modelo.validadores.ValidarUsuarioNombre;
import modelo.validadores.ValidarUsuarioPsswd;
import jakarta.faces.validator.ValidatorException;

/** Small dependency-free test runner for the migrated application logic. */
public final class PruebasUnitariasMigracion {
    private static int assertions;

    private PruebasUnitariasMigracion() {
    }

    public static void main(String[] args) throws Exception {
        pruebaValidarFechaSalida();
        pruebaValidarUsuarioNombre();
        pruebaValidarUsuarioPsswd();
        pruebaRolesDeIdentificado();
        pruebaLoginDeCliente();
        pruebaLoginDeAdministrador();
        pruebaLoginInvalido();
        pruebaLogout();
        pruebaFiltroUsaIdentidadCDI();
        pruebaAlmacenaRechazaNoAdministradores();
        pruebaAlmacenaDespachaOperacionesDeAdministrador();
        pruebaServicioDeFiltroYPaginacionCatalogo();
        pruebaBeanDeCatalogoConservaFiltroYPagina();
        System.out.println("OK: " + assertions + " comprobaciones unitarias.");
    }

    private static void pruebaServicioDeFiltroYPaginacionCatalogo() {
        CatalogoArticulos service = new CatalogoArticulos();
        List<Articulo> products = Arrays.asList(crearArticulos());

        afirmarIgual(12, service.filtrar(products, null).size(),
                "filtro vacío debe conservar todos los productos");
        afirmarIgual(6, service.filtrar(products, "  mIcRoSoFt ").size(),
                "búsqueda por marca debe ignorar mayúsculas y espacios externos");
        afirmarIgual(4, service.filtrar(products, "operativo").size(),
                "búsqueda debe encontrar coincidencias por tipo");
        afirmarIgual("SW00003", service.filtrar(products, "sw00003").get(0).getClave(),
                "búsqueda por clave debe ignorar mayúsculas");
        afirmarIgual(0, service.filtrar(products, "sin coincidencias").size(),
                "búsqueda sin coincidencias debe devolver una lista vacía");

        List<Articulo> primeraPagina = service.paginar(products, 1, 5);
        List<Articulo> segundaPagina = service.paginar(products, 2, 5);
        List<Articulo> ultimaPagina = service.paginar(products, 3, 5);
        afirmarIgual(5, primeraPagina.size(), "primera página debe respetar el tamaño configurado");
        afirmarIgual("SW00001", primeraPagina.get(0).getClave(), "primera página comienza por el primer artículo");
        afirmarIgual("SW00006", segundaPagina.get(0).getClave(), "segunda página comienza tras cinco artículos");
        afirmarIgual(2, ultimaPagina.size(), "última página debe contener los artículos restantes");
        afirmarIgual("SW00011", service.paginar(products, 99, 5).get(0).getClave(),
                "página fuera del rango debe ajustarse a la última página");
        afirmarIgual(3, service.contarPaginas(products.size(), 5), "cantidad de páginas debe redondear hacia arriba");
        afirmarIgual(1, service.contarPaginas(0, 5), "catálogo vacío conserva una página lógica");
    }

    private static void pruebaBeanDeCatalogoConservaFiltroYPagina() throws Exception {
        ConsultaArticulosDePrueba catalog = new ConsultaArticulosDePrueba(crearArticulos());
        Field serviceField = ConsultaArticulos.class.getDeclaredField("catalogoArticulos");
        serviceField.setAccessible(true);
        serviceField.set(catalog, new CatalogoArticulos());

        afirmarIgual(12, catalog.getTotalResultados(), "bean debe mostrar el total del catálogo");
        afirmarIgual(4, catalog.getTotalPaginas(), "bean debe exponer el total de páginas de tres artículos");
        afirmarIgual(3, catalog.getLista().size(), "bean debe devolver solo tres artículos por página");
        catalog.siguiente();
        afirmarIgual(2, catalog.getPaginaActual(), "siguiente debe avanzar una página");
        afirmarIgual("SW00004", catalog.getLista().get(0).getClave(), "segunda página comienza tras tres artículos");
        catalog.setFiltro(catalog.getFiltro());
        afirmarIgual(2, catalog.getPaginaActual(), "procesar el mismo filtro al cambiar de página no debe reiniciar la página");

        catalog.setFiltro(" WINDOWS ");
        catalog.buscar();
        afirmarIgual(1, catalog.getPaginaActual(), "cambiar filtro debe volver a la primera página");
        afirmarIgual(4, catalog.getTotalResultados(), "bean debe aplicar el filtro al catálogo");
        afirmarIgual(2, catalog.getTotalPaginas(), "filtro debe calcular páginas de tres artículos");
        afirmarIgual(3, catalog.getLista().size(), "primera página debe mostrar tres productos filtrados");
        afirmarVerdadero(!catalog.isHayPaginaAnterior(), "primera página no debe habilitar anterior");
        afirmarVerdadero(catalog.isHayPaginaSiguiente(), "cuatro resultados deben habilitar la página siguiente");
        catalog.siguiente();
        afirmarIgual(1, catalog.getLista().size(), "última página filtrada debe mostrar el producto restante");

        catalog.setFiltro("sin coincidencias");
        catalog.buscar();
        afirmarIgual(0, catalog.getLista().size(), "bean debe devolver lista vacía sin coincidencias");
        catalog.limpiarFiltro();
        afirmarIgual(12, catalog.getTotalResultados(), "limpiar debe restaurar el catálogo completo");
        afirmarIgual(1, catalog.getPaginaActual(), "limpiar debe volver a la primera página");
    }

    private static Articulo[] crearArticulos() {
        String[] windows = {"Windows 1", "Windows 2", "Windows 3", "Windows 4"};
        Articulo[] products = new Articulo[12];
        for (int i = 1; i <= products.length; i++) {
            Articulo product = new Articulo();
            product.setClave(String.format("SW%05d", i));
            product.setNombre(i % 3 == 2 ? windows[(i / 3)] : "Office " + i);
            product.setMarca(i % 2 == 0 ? "Microsoft" : "Acme");
            product.setTipo(i % 3 == 0 ? "Operativo" : "Ofimática");
            products[i - 1] = product;
        }
        return products;
    }

    private static void pruebaValidarFechaSalida() throws Exception {
        new ValidarFechaSalida().validate(null, null, Date.valueOf("2024-02-29"));
        afirmarVerdadero(true, "la fecha recibida como Date debe aceptarse");
    }

    private static void pruebaValidarUsuarioNombre() throws Exception {
        ValidarUsuarioNombre validator = new ValidarUsuarioNombre();
        validator.validate(null, null, "Usuario123");
        afirmarFallaValidacion(validator, "usuario_123", "nombre incorrecto",
                "Formato de nombre incorrecto y sólo se permiten números y letras");
    }

    private static void pruebaValidarUsuarioPsswd() throws Exception {
        ValidarUsuarioPsswd validator = new ValidarUsuarioPsswd();
        validator.validate(null, null, "Clave123");
        afirmarFallaValidacion(validator, "abc 123", "contraseña incorrecta",
                "Formato de contraseña incorrecto y sólo se permiten números y letras");
    }

    private static void afirmarFallaValidacion(jakarta.faces.validator.Validator validator,
            Object value, String expectedSummary, String expectedDetail) throws Exception {
        try {
            validator.validate(null, null, value);
        } catch (ValidatorException ex) {
            afirmarIgual(expectedSummary, ex.getFacesMessage().getSummary(), "resumen de validación");
            afirmarIgual(expectedDetail, ex.getFacesMessage().getDetail(), "detalle de validación");
            return;
        }
        throw new AssertionError("Se esperaba ValidatorException para: " + value);
    }

    private static void pruebaRolesDeIdentificado() {
        Identificado identity = new Identificado();
        afirmarVerdadero(!identity.isIdentificado(), "sesión sin usuario debe ser anónima");
        afirmarVerdadero(!identity.isAdministrador(), "sesión anónima no es administrador");

        identity.setUsuario(new Cliente());
        afirmarVerdadero(identity.isIdentificado(), "cliente debe quedar identificado");
        afirmarVerdadero(identity.isCliente(), "el cliente debe conservar su rol");
        afirmarVerdadero(!identity.isAdministrador(), "cliente no debe ser administrador");

        identity.setUsuario(new Usuario());
        afirmarVerdadero(identity.isIdentificado(), "usuario base debe quedar identificado");
        afirmarVerdadero(!identity.isCliente(), "usuario base no es cliente");
        afirmarVerdadero(identity.isAdministrador(), "usuario base representa administrador");
    }

    private static void pruebaLoginDeCliente() throws Exception {
        ResultadoCliente cliente = new ResultadoCliente(true);
        ResultadoUsuario admin = new ResultadoUsuario(true);
        Identificado identity = new Identificado();
        LoginDePrueba login = crearLogin(cliente, admin, identity);

        afirmarIgual("index", login.login(), "destino tras login de cliente");
        afirmarMismaInstancia(cliente, identity.getUsuario(), "sesión debe guardar el cliente autenticado");
        afirmarIgual(0, admin.llamadas, "login cliente no debe probar credenciales de administrador");
    }

    private static void pruebaLoginDeAdministrador() throws Exception {
        ResultadoCliente cliente = new ResultadoCliente(false);
        ResultadoUsuario admin = new ResultadoUsuario(true);
        Identificado identity = new Identificado();
        LoginDePrueba login = crearLogin(cliente, admin, identity);

        afirmarIgual("index", login.login(), "destino tras login de administrador");
        afirmarMismaInstancia(admin, identity.getUsuario(), "sesión debe guardar el administrador autenticado");
        afirmarIgual(1, cliente.llamadas, "primero se comprueba el acceso de cliente");
        afirmarIgual(1, admin.llamadas, "después se comprueba el acceso de administrador");
    }

    private static void pruebaLoginInvalido() throws Exception {
        ResultadoCliente cliente = new ResultadoCliente(false);
        ResultadoUsuario admin = new ResultadoUsuario(false);
        Identificado identity = new Identificado();
        LoginDePrueba login = crearLogin(cliente, admin, identity);

        afirmarIgual("failure", login.login(), "credenciales inválidas deben fallar");
        afirmarIgual(null, identity.getUsuario(), "login inválido no debe autenticar la sesión");
    }

    private static void pruebaLogout() throws Exception {
        Identificado identity = new Identificado();
        identity.setUsuario(new Usuario());
        LoginDePrueba login = crearLogin(new ResultadoCliente(false), new ResultadoUsuario(false), identity);

        afirmarIgual("index", login.logout(), "destino tras logout");
        afirmarIgual(null, identity.getUsuario(), "logout debe limpiar el bean CDI de sesión");
        afirmarVerdadero(login.sesionInvalidada, "logout debe invalidar HttpSession");
    }

    private static void pruebaFiltroUsaIdentidadCDI() throws Exception {
        Identificado identity = new Identificado();
        FiltroAcceso filter = new FiltroAcceso();
        Field field = FiltroAcceso.class.getDeclaredField("identificado");
        field.setAccessible(true);
        field.set(filter, identity);

        final String[] redirect = {null};
        final boolean[] chained = {false};
        HttpServletRequest request = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> "getContextPath".equals(method.getName()) ? "/app" : null);
        HttpServletResponse response = (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("sendRedirect".equals(method.getName())) {
                        redirect[0] = (String) args[0];
                    }
                    return null;
                });
        FilterChain chain = (ServletRequest req, ServletResponse res) -> chained[0] = true;

        filter.doFilter(request, response, chain);
        afirmarIgual("/app/faces/index.xhtml", redirect[0],
                "el anónimo debe volver a index usando el contexto y la vista JSF");
        afirmarVerdadero(!chained[0], "el filtro debe detener al anónimo");

        identity.setUsuario(new Cliente());
        redirect[0] = null;
        filter.doFilter(request, response, chain);
        afirmarIgual(null, redirect[0], "un usuario autenticado no debe ser redirigido");
        afirmarVerdadero(chained[0], "el filtro debe continuar para una sesión identificada");
    }

    private static void pruebaAlmacenaRechazaNoAdministradores() throws Exception {
        Identificado anonimo = new Identificado();
        Identificado cliente = new Identificado();
        cliente.setUsuario(new Cliente());

        for (Identificado identity : new Identificado[]{anonimo, cliente}) {
            ArticuloDePrueba article = new ArticuloDePrueba();
            EdicionArticulo editor = crearEditor(identity, article, "insertar");
            afirmarIgual("failure", editor.almacena(), "alta debe rechazarse para no administradores");
            afirmarIgual(0, article.llamadasTotales(), "el rechazo no debe acceder a datos");
        }
    }

    private static void pruebaAlmacenaDespachaOperacionesDeAdministrador() throws Exception {
        String[] operations = {"insertar", "modificar", "eliminar"};
        for (String operation : operations) {
            Identificado admin = new Identificado();
            admin.setUsuario(new Usuario());
            ArticuloDePrueba article = new ArticuloDePrueba();
            EdicionArticulo editor = crearEditor(admin, article, operation);

            afirmarIgual("consultarCatalogo", editor.almacena(), "operación autorizada debe volver al catálogo");
            afirmarIgual(operation.equals("insertar") ? 1 : 0, article.inserciones,
                    "despacho de alta");
            afirmarIgual(operation.equals("modificar") ? 1 : 0, article.modificaciones,
                    "despacho de modificación");
            afirmarIgual(operation.equals("eliminar") ? 1 : 0, article.eliminaciones,
                    "despacho de baja lógica por eliminar()");
        }
    }

    private static LoginDePrueba crearLogin(ResultadoCliente cliente, ResultadoUsuario admin,
            Identificado identity) throws Exception {
        LoginDePrueba login = new LoginDePrueba(cliente, admin);
        inyectarIdentificado(LoginJB.class, login, identity);
        login.setCve("usuario1");
        login.setPwd("Clave123");
        return login;
    }

    private static EdicionArticulo crearEditor(Identificado identity, Articulo article,
            String operation) throws Exception {
        EdicionArticulo editor = new EdicionArticulo();
        inyectarIdentificado(EdicionArticulo.class, editor, identity);
        editor.setArticulo(article);
        editor.setOpe(operation);
        return editor;
    }

    private static void inyectarIdentificado(Class<?> beanClass, Object bean,
            Identificado identity) throws Exception {
        Field field = beanClass.getDeclaredField("identificado");
        field.setAccessible(true);
        field.set(bean, identity);
    }

    private static void afirmarIgual(Object expected, Object actual, String message) {
        assertions++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": esperado <" + expected + ">, obtenido <" + actual + ">");
        }
    }

    private static void afirmarMismaInstancia(Object expected, Object actual, String message) {
        assertions++;
        if (expected != actual) {
            throw new AssertionError(message);
        }
    }

    private static void afirmarVerdadero(boolean condition, String message) {
        assertions++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static final class ResultadoCliente extends Cliente {
        private final boolean resultado;
        private int llamadas;

        private ResultadoCliente(boolean resultado) {
            this.resultado = resultado;
        }

        @Override
        public boolean buscarCvePwd() {
            llamadas++;
            return resultado;
        }
    }

    private static final class ResultadoUsuario extends Usuario {
        private final boolean resultado;
        private int llamadas;

        private ResultadoUsuario(boolean resultado) {
            this.resultado = resultado;
        }

        @Override
        public boolean buscarCvePwd() {
            llamadas++;
            return resultado;
        }
    }

    private static final class LoginDePrueba extends LoginJB {
        private final Usuario cliente;
        private final Usuario admin;
        private boolean sesionInvalidada;

        private LoginDePrueba(Usuario cliente, Usuario admin) {
            this.cliente = cliente;
            this.admin = admin;
        }

        @Override
        protected Usuario nuevoCliente() {
            return cliente;
        }

        @Override
        protected Usuario nuevoUsuario() {
            return admin;
        }

        @Override
        protected void invalidarSesion() {
            sesionInvalidada = true;
        }
    }

    private static final class ConsultaArticulosDePrueba extends ConsultaArticulos {
        private final Articulo[] articulos;

        private ConsultaArticulosDePrueba(Articulo[] articulos) {
            this.articulos = articulos;
        }

        @Override
        protected Articulo[] cargarArticulos() {
            return articulos;
        }
    }

    private static final class ArticuloDePrueba extends Articulo {
        private int inserciones;
        private int modificaciones;
        private int eliminaciones;

        @Override
        public int insertar() {
            inserciones++;
            return 1;
        }

        @Override
        public int modificar() {
            modificaciones++;
            return 1;
        }

        @Override
        public int eliminar() {
            eliminaciones++;
            return 1;
        }

        private int llamadasTotales() {
            return inserciones + modificaciones + eliminaciones;
        }
    }
}
