
package tspw.aasm.service.jpa;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import tspw.aasm.Repository.CategoriaRepository;
import tspw.aasm.model.Categoria;
import tspw.aasm.service.ICategoriaService;

@Service
@Primary
public class CategoriaServiceJpa implements ICategoriaService {

    @Autowired
    private CategoriaRepository repoCategoria;

    @Override
    public List<Categoria> buscarTodasCategoria() {
        return repoCategoria.findAll().stream()
                .filter(c -> c.getEstado() == 1)
                .sorted((a, b) -> a.getIdCategoria()
                        .compareTo(b.getIdCategoria()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Categoria> buscarCategoria(String texto) {

        String busqueda = texto == null ? "" : texto.trim().toLowerCase();

        return repoCategoria.findAll().stream()
                .filter(c -> c.getEstado() == 1)
                .filter(c ->
                    String.valueOf(c.getIdCategoria()).contains(busqueda)
                    || c.getNombre().toLowerCase().contains(busqueda))
                .sorted((a, b) -> a.getIdCategoria()
                        .compareTo(b.getIdCategoria()))
                .collect(Collectors.toList());
    }

    @Override
    public Categoria buscarcategoriaPorId(int idCategoria) {
        Optional<Categoria> optional =
                repoCategoria.findById(idCategoria);

        if (optional.isPresent())
            return optional.get();

        return null;
    }

    @Override
    public Categoria buscarCategoriaPorNombre(String nombre) {

        return repoCategoria.findAll().stream()
                .filter(c -> c.getNombre().equalsIgnoreCase(nombre))
                .findFirst()
                .orElse(null);
    }

    @Override
    public void guardarCategoria(Categoria categoria) {

        Optional<Categoria> existente = repoCategoria.findAll().stream()
                .filter(c -> c.getNombre().equalsIgnoreCase(
                        categoria.getNombre().trim()))
                .findFirst();

        if (categoria.getIdCategoria() == null && existente.isPresent()) {
            categoria.setIdCategoria(
                    existente.get().getIdCategoria());
        }

        categoria.setEstado(1);
        repoCategoria.save(categoria);
    }

    @Override
    public void eliminarCategoria(int idCategoria) {

        Optional<Categoria> optional =
                repoCategoria.findById(idCategoria);

        if (optional.isPresent()) {
            Categoria categoria = optional.get();
            categoria.setEstado(0);
            repoCategoria.save(categoria);
        }
    }
}
