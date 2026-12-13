package tspw.aasm.service;

import java.util.List;

import tspw.aasm.model.Espacio;

public interface IEspacioService {

    List<Espacio> buscarTodosEspacios();
    
    List<Espacio> buscarEspaciosDisponibles();
    
    List<Espacio> buscarEspacios(String texto);
    
    Espacio buscarEspacioPorId(int idEspacio);
    
    Espacio buscarEspacioPorNombre(String nombre);
    
    boolean imagenEnUso(String nombreImagen, Integer idEspacio);
    
    void guardarEspacio(Espacio espacio);
    
    void eliminarEspacio(int idEspacio);
}
