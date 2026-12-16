package modelo.servicios;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import jakarta.enterprise.context.ApplicationScoped;
import modelo.Articulo;

/** Applies in-memory search and pagination to the active catalog. */
@ApplicationScoped
public class CatalogoArticulos implements Serializable {
    private static final long serialVersionUID = 1L;

    public List<Articulo> filtrar(Collection<Articulo> articulos, String texto) {
        if (articulos == null || articulos.isEmpty()) {
            return Collections.emptyList();
        }

        String consulta = normalizar(texto);
        List<Articulo> resultado = new ArrayList<>();
        for (Articulo articulo : articulos) {
            if (articulo != null && (consulta.isEmpty() || coincide(articulo, consulta))) {
                resultado.add(articulo);
            }
        }
        return resultado;
    }

    public List<Articulo> paginar(List<Articulo> articulos, int numeroPagina, int tamanoPagina) {
        if (tamanoPagina < 1) {
            throw new IllegalArgumentException("El tamaño de página debe ser mayor que cero.");
        }
        if (articulos == null || articulos.isEmpty()) {
            return Collections.emptyList();
        }

        int paginas = contarPaginas(articulos.size(), tamanoPagina);
        int pagina = Math.min(Math.max(numeroPagina, 1), paginas);
        int inicio = (pagina - 1) * tamanoPagina;
        int fin = Math.min(inicio + tamanoPagina, articulos.size());
        return new ArrayList<>(articulos.subList(inicio, fin));
    }

    public int contarPaginas(int cantidadResultados, int tamanoPagina) {
        if (tamanoPagina < 1) {
            throw new IllegalArgumentException("El tamaño de página debe ser mayor que cero.");
        }
        if (cantidadResultados <= 0) {
            return 1;
        }
        return (cantidadResultados + tamanoPagina - 1) / tamanoPagina;
    }

    private boolean coincide(Articulo articulo, String consulta) {
        return contiene(articulo.getClave(), consulta)
                || contiene(articulo.getNombre(), consulta)
                || contiene(articulo.getMarca(), consulta)
                || contiene(articulo.getTipo(), consulta);
    }

    private boolean contiene(String valor, String consulta) {
        return valor != null && normalizar(valor).contains(consulta);
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT);
    }
}
