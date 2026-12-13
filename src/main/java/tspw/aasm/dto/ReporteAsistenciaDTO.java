package tspw.aasm.dto;

public class ReporteAsistenciaDTO {

    private Integer idEvento;
    private String nombreEvento;
    private Long totalEstudiantes;

    public ReporteAsistenciaDTO(Integer idEvento, String nombreEvento, Long totalEstudiantes) {
        this.idEvento = idEvento;
        this.nombreEvento = nombreEvento;
        this.totalEstudiantes = totalEstudiantes;
    }

    public Integer getIdEvento() { return idEvento; }
    public void setIdEvento(Integer idEvento) { this.idEvento = idEvento; }
    public String getNombreEvento() { return nombreEvento; }
    public void setNombreEvento(String nombreEvento) { this.nombreEvento = nombreEvento; }
    public Long getTotalEstudiantes() { return totalEstudiantes; }
    public void setTotalEstudiantes(Long totalEstudiantes) { this.totalEstudiantes = totalEstudiantes; }
}
