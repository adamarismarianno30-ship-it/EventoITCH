package tspw.aasm.service;

import java.util.List;

import tspw.aasm.model.Categoria;

public interface ICategoriaService {

    List<Categoria> buscarTodasCategoria();
    
    List<Categoria> buscarCategoria(String texto);
    
    Categoria buscarcategoriaPorId(int idCategoria);
    
    Categoria buscarCategoriaPorNombre(String nombre);
    
    void guardarCategoria(Categoria categoria);
    
    void eliminarCategoria(int idCategoria);
}
