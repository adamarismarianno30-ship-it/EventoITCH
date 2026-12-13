package tspw.aasm.security;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.JdbcUserDetailsManager;
import org.springframework.security.provisioning.UserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class DatabaseWebSecurity {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Bean
    UserDetailsManager usuarios(DataSource dataSource) {
        JdbcUserDetailsManager users = new JdbcUserDetailsManager(dataSource);

        // Las credenciales se consultan directamente desde usuario, como en empleos.
        users.setUsersByUsernameQuery(
                "SELECT username, password, "
                + "CASE WHEN estado = 1 AND password IS NOT NULL THEN 1 ELSE 0 END AS enabled "
                + "FROM usuario WHERE username = ?");

        // El rol actual se obtiene del campo tipoUsuario; no se necesita otra tabla.
        users.setAuthoritiesByUsernameQuery(
                "SELECT username, tipoUsuario AS authority "
                + "FROM usuario WHERE username = ? AND estado = 1");

        return users;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filtrosUsuarios(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                // Páginas y recursos públicos: se pueden consultar eventos sin iniciar sesión.
                .requestMatchers("/", "/login","/registro", "/error", "/css/**", "/imagenes/**",
                        "/assets/**", "/webjars/**", "/evento/listarevento",
                        "/evento/detalle/**", "/clima/**")
                    .permitAll()

                // Perfil propio, para cualquier usuario autenticado; el rol no se modifica aquí.
                .requestMatchers("/usuarios/mi-perfil", "/usuarios/mi-perfil/guardar").authenticated()
                // Administración de usuarios y roles.
                .requestMatchers("/usuarios/**").hasAuthority("ADMINISTRADOR")
                .requestMatchers("/reportes/**").hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")

                // Las excepciones de fin de semana solamente las administra el administrador.
                .requestMatchers("/agenda/excepciones/**").hasAuthority("ADMINISTRADOR")

                // Gestión del catálogo y programación.
             // Consulta de categorías, espacios y agendas
                .requestMatchers(
                        "/categoria", "/categoria/",
                        "/categoria/listacategoria",
                        "/categoria/detalle/**",

                        "/espacio", "/espacio/",
                        "/espacio/listarespacio",
                        "/espacio/detalle/**",

                        "/agenda", "/agenda/",
                        "/agenda/listaragenda",
                        "/agenda/detalle/**")
                        .hasAnyAuthority("ESTUDIANTE", "DOCENTE", "INVITADO",
                                "ORGANIZADOR", "ADMINISTRADOR")

                // Administración de categorías, espacios, agendas y eventos
                .requestMatchers(
                        "/categoria/**",
                        "/espacio/**",
                        "/agenda/**",
                        "/evento/creareventos",
                        "/evento/guardar",
                        "/evento/editar/**",
                        "/evento/eliminar/**")
                        .hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")

                // Inscripción: el estudiante puede hacerla para sí mismo; organización registra a terceros.
                .requestMatchers("/constancias/generar")
                    .hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")
                .requestMatchers("/participacion/mis-solicitudes", "/participacion/solicitar")
                    .hasAnyAuthority("DOCENTE", "INVITADO")
                .requestMatchers("/participacion/lista", "/participacion/resolver")
                    .hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")
                .requestMatchers("/inscripciones", "/inscripciones/", "/inscripciones/lista", "/inscripciones/cancelar")
                    .hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")
                .requestMatchers("/inscripciones/nuevo", "/inscripciones/guardar")
                    .hasAnyAuthority("ESTUDIANTE", "ORGANIZADOR", "ADMINISTRADOR")
                // Consulta de QR personales propios.
                .requestMatchers("/codigoqr/mis-codigos")
                    .hasAnyAuthority("ESTUDIANTE", "DOCENTE", "INVITADO", "ORGANIZADOR", "ADMINISTRADOR")

                // El participante registra su propia asistencia leyendo el QR del evento.
                .requestMatchers("/codigoqr/escanear-evento", "/codigoqr/registrar-asistencia-evento")
                    .hasAnyAuthority("ESTUDIANTE", "DOCENTE", "INVITADO")

                // Solo organizador y administrador pueden escanear/validar QR personales.
                .requestMatchers("/codigoqr/escanear-personal", "/codigoqr/validar")
                    .hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")

                // Las correcciones extraordinarias de asistencia quedan solo para administración.
                .requestMatchers("/asistencia/editar", "/asistencia/editar/**")
                    .hasAuthority("ADMINISTRADOR")

                // Consulta de eventos QR y administración de asistencias.
                .requestMatchers("/asistencia", "/asistencia/", "/asistencia/lista",
                        "/codigoqr", "/codigoqr/",
                        "/codigoqr/lista", "/codigoqr/evento/**", "/codigoqr/asistencia/**")
                    .hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")
                 // Solicitudes de inscripción de invitados.
                    .requestMatchers("/inscripciones/solicitar")
                        .hasAuthority("INVITADO")

                    // Aprobación y rechazo de solicitudes.
                    .requestMatchers("/inscripciones/aprobar", "/inscripciones/rechazar")
                        .hasAnyAuthority("ORGANIZADOR", "ADMINISTRADOR")
                // Cada usuario autenticado consulta sus datos y notificaciones.
                .requestMatchers("/inscripciones/mis-inscripciones/**")
                .hasAnyAuthority("ESTUDIANTE", "DOCENTE", "INVITADO", "ORGANIZADOR", "ADMINISTRADOR")
                .requestMatchers("/asistencia/mis-asistencias/**")
                    .hasAnyAuthority("ESTUDIANTE", "DOCENTE", "INVITADO","ORGANIZADOR", "ADMINISTRADOR")
                .requestMatchers("/constancias/mis-constancias", "/constancias/pdf/**")
                    .hasAnyAuthority("ESTUDIANTE", "DOCENTE", "INVITADO", "ORGANIZADOR", "ADMINISTRADOR")
                .requestMatchers("/notificacion/**")
                    .authenticated()
                    .requestMatchers("/asistencia/alumnos/**")
                    .hasAuthority("DOCENTE")
                 // Solicitudes de perfil
                    .requestMatchers("/perfil/admin/**").hasAuthority("ADMINISTRADOR")
                    .requestMatchers("/perfil/**").authenticated()
                .anyRequest().authenticated());

        // Permite mostrar PDF dentro de iframes del mismo sitio (vista previa),
        // sin permitir que otros sitios incrusten las páginas de la aplicación.
        http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        http.formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler((request, response, authentication) -> {
                    jdbcTemplate.update("UPDATE usuario SET ultimoAcceso = NOW() WHERE username = ?",
                            authentication.getName());
                    response.sendRedirect("/");
                })
                .failureUrl("/login?error=true")
                .permitAll());

        http.logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .permitAll());

        return http.build();
    }
}
