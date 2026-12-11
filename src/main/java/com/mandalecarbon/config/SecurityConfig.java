package com.mandalecarbon.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.support.csrf.CsrfRequestDataValueProcessor;
import org.springframework.web.servlet.support.RequestDataValueProcessor;

/** Aplica protección CSRF y cabeceras seguras a los formularios web. */
@Configuration
public class SecurityConfig {
    @Bean
    UserDetailsService sinUsuariosSpring() {
        // Las cuentas de personal y clientes se validan en AccesoController contra SQL Server.
        return correo -> { throw new UsernameNotFoundException("El acceso se valida por el portal de Mandale Carbón."); };
    }

    @Bean
    RequestDataValueProcessor csrfEnFormularios() {
        return new CsrfRequestDataValueProcessor();
    }

    @Bean
    SecurityFilterChain seguridadWeb(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(autorizacion -> autorizacion.anyRequest().permitAll())
                .formLogin(formulario -> formulario.disable())
                .httpBasic(basico -> basico.disable())
                .logout(cierre -> cierre.disable())
                .build();
    }
}
