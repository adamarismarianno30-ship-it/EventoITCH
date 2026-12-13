package tspw.aasm.service.jpa;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tspw.aasm.Repository.EspacioRepository;
import tspw.aasm.model.Espacio;
import tspw.aasm.service.IEspacioService;

@Service
@Primary
@Transactional
public class EspacioServiceJpa implements IEspacioService {

    @Autowired
    private EspacioRepository repoEspacio;

    @Override
    public List<Espacio> buscarTodosEspacios() {
        return repoEspacio.findAll().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))
                .sorted((a, b) -> a.getIdEspacio()
                        .compareTo(b.getIdEspacio()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Espacio> buscarEspaciosDisponibles() {
        return repoEspacio.findAll().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))
                .filter(e -> e.getEstado() == Espacio.EstadoEspacio.DISPONIBLE)
                .sorted(Comparator.comparing(
                        Espacio::getNombre,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    @Override
    public List<Espacio> buscarEspacios(String texto) {
        String filtro = texto == null ? "" : texto.trim().toLowerCase();

        return repoEspacio.findAll().stream()
                .filter(e -> Integer.valueOf(1).equals(e.getEstatus()))
                .filter(e -> e.getNombre() != null
                        && e.getNombre().toLowerCase().contains(filtro))
                .sorted(Comparator.comparing(
                        Espacio::getNombre,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    @Override
    public Espacio buscarEspacioPorId(int idEspacio) {
        return repoEspacio.findById(idEspacio).orElse(null);
    }

    @Override
    public Espacio buscarEspacioPorNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }

        return repoEspacio.findAll().stream()
                .filter(e -> e.getNombre() != null
                        && e.getNombre().equalsIgnoreCase(nombre.trim()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public boolean imagenEnUso(String nombreImagen, Integer idEspacio) {
        if (nombreImagen == null || nombreImagen.isBlank() || idEspacio == null) {
            return false;
        }

        return repoEspacio.findAll().stream()
                .anyMatch(e -> !idEspacio.equals(e.getIdEspacio())
                        && nombreImagen.equals(e.getFotoLugar()));
    }

    @Override
    public void guardarEspacio(Espacio espacio) {
        if (espacio.getIdEspacio() == null) {
            Espacio existente = buscarEspacioPorNombre(espacio.getNombre());

            if (existente != null) {
                espacio.setIdEspacio(existente.getIdEspacio());
            }
        }

        if (espacio.getFotoLugar() == null || espacio.getFotoLugar().isBlank()) {
            espacio.setFotoLugar("noImagen.jpg");
        }

        espacio.setEstatus(1);
        repoEspacio.save(espacio);
    }

    @Override
    public void eliminarEspacio(int idEspacio) {
        repoEspacio.findById(idEspacio).ifPresent(espacio -> {
            espacio.setEstatus(0);
            espacio.setFotoLugar("noImagen.jpg");
            repoEspacio.save(espacio);
        });
    }
}