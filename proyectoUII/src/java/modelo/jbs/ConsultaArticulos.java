package modelo.jbs;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import modelo.Articulo;
import modelo.servicios.CatalogoArticulos;

@Named("oConsArticulos")
@ViewScoped
public class ConsultaArticulos implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final int TAMANO_PAGINA = 5;

    @Inject
    private CatalogoArticulos catalogoArticulos;

    private Articulo[] articulos;
    private String filtro;
    private int paginaActual = 1;

    public List<Articulo> getLista() {
        List<Articulo> filtrados = getArticulosFiltrados();
        ajustarPagina(filtrados.size());
        return catalogoArticulos.paginar(filtrados, paginaActual, TAMANO_PAGINA);
    }

    public String getFiltro() {
        return filtro;
    }

    public void setFiltro(String filtro) {
        this.filtro = filtro;
    }

    public int getTotalResultados() {
        return getArticulosFiltrados().size();
    }

    public int getPaginaActual() {
        ajustarPagina(getTotalResultados());
        return paginaActual;
    }

    public int getTotalPaginas() {
        return catalogoArticulos.contarPaginas(getTotalResultados(), TAMANO_PAGINA);
    }

    public boolean isHayPaginaAnterior() {
        return getPaginaActual() > 1;
    }

    public boolean isHayPaginaSiguiente() {
        return getPaginaActual() < getTotalPaginas();
    }

    public String anterior() {
        if (isHayPaginaAnterior()) {
            paginaActual--;
        }
        return null;
    }

    public String siguiente() {
        if (isHayPaginaSiguiente()) {
            paginaActual++;
        }
        return null;
    }

    public String buscar() {
        paginaActual = 1;
        return null;
    }

    public String limpiarFiltro() {
        filtro = null;
        paginaActual = 1;
        return null;
    }

    protected Articulo[] cargarArticulos() throws Exception {
        return new Articulo().buscarTodos();
    }

    private List<Articulo> getArticulosFiltrados() {
        if (articulos == null) {
            try {
                articulos = cargarArticulos();
                if (articulos == null) {
                    articulos = new Articulo[0];
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                articulos = new Articulo[0];
            }
        }
        return catalogoArticulos.filtrar(Arrays.asList(articulos), filtro);
    }

    private void ajustarPagina(int cantidadResultados) {
        int paginas = catalogoArticulos.contarPaginas(cantidadResultados, TAMANO_PAGINA);
        if (paginaActual > paginas) {
            paginaActual = paginas;
        } else if (paginaActual < 1) {
            paginaActual = 1;
        }
    }
}
