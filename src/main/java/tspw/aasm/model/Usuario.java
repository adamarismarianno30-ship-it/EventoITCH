package tspw.aasm.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import java.time.LocalDateTime;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuario")
public class Usuario {

    public enum TipoUsuario { ESTUDIANTE, DOCENTE, ADMINISTRADOR, ORGANIZADOR, INVITADO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idUsuario")
    private Integer idUsuario;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "apellidos", nullable = false, length = 150)
    private String apellidos;

    @Column(name = "numeroControlRFC", length = 30, unique = true)
    private String numeroControlRFC;

    @Column(name = "email", nullable = false, length = 150, unique = true)
    private String email;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "fotografia", length = 255)
    private String fotografia;

    @Column(name = "username", length = 80, unique = true)
    private String username;

    @Column(name = "password", length = 100)
    private String password;

    @Column(name = "ultimoAcceso")
    private LocalDateTime ultimoAcceso;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipoUsuario", nullable = false, length = 20)
    private TipoUsuario tipoUsuario = TipoUsuario.INVITADO;

    @Column(name = "estado", nullable = false)
    private Integer estado = 1;

    @PrePersist
    public void antesDeGuardar() {
        if (tipoUsuario == null) tipoUsuario = TipoUsuario.INVITADO;
        if (estado == null) estado = 1;
    }

	public Integer getIdUsuario() {
		return idUsuario;
	}

	public void setIdUsuario(Integer idUsuario) {
		this.idUsuario = idUsuario;
	}

	public String getNombre() {
		return nombre;
	}

	public void setNombre(String nombre) {
		this.nombre = nombre;
	}

	public String getApellidos() {
		return apellidos;
	}

	public void setApellidos(String apellidos) {
		this.apellidos = apellidos;
	}

	public String getNumeroControlRFC() {
		return numeroControlRFC;
	}

	public void setNumeroControlRFC(String numeroControlRFC) {
		this.numeroControlRFC = numeroControlRFC;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getTelefono() {
		return telefono;
	}

	public void setTelefono(String telefono) {
		this.telefono = telefono;
	}

	public String getFotografia() {
		return fotografia;
	}

	public void setFotografia(String fotografia) {
		this.fotografia = fotografia;
	}

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public LocalDateTime getUltimoAcceso() { return ultimoAcceso; }
    public void setUltimoAcceso(LocalDateTime ultimoAcceso) { this.ultimoAcceso = ultimoAcceso; }

	public TipoUsuario getTipoUsuario() {
		return tipoUsuario;
	}

	public void setTipoUsuario(TipoUsuario tipoUsuario) {
		this.tipoUsuario = tipoUsuario;
	}

	public Integer getEstado() {
		return estado;
	}

	public void setEstado(Integer estado) {
		this.estado = estado;
	}

	@Override
	public String toString() {
		return "Usuario [idUsuario=" + idUsuario + ", nombre=" + nombre + ", apellidos=" + apellidos
				+ ", numeroControlRFC=" + numeroControlRFC + ", email=" + email + ", telefono=" + telefono
				+ ", fotografia=" + fotografia + ", tipoUsuario=" + tipoUsuario + ", estado=" + estado + "]";
	}

    
}
