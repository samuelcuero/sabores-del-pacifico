package com.samuelcuero.saborespacifico.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/registro", "/menu", "/css/**", "/js/**", "/images/**", "/webjars/**", "/error").permitAll()
                        .requestMatchers("/usuarios/**").hasRole("ADMIN")
                        .requestMatchers("/reportes/**").hasRole("ADMIN")
                        .requestMatchers("/categorias/**").hasRole("ADMIN")
                        .requestMatchers("/platos/**").hasAnyRole("ADMIN", "MESERO", "COCINA")
                        .requestMatchers("/mesas/**").hasAnyRole("ADMIN", "MESERO")
                        .requestMatchers("/clientes/**").hasAnyRole("ADMIN", "MESERO", "DOMICILIARIO")
                        .requestMatchers("/cocina/**").hasAnyRole("ADMIN", "COCINA", "MESERO")
                        .requestMatchers("/domicilios/**").hasAnyRole("ADMIN", "MESERO", "DOMICILIARIO")
                        .requestMatchers("/reservas/**").hasAnyRole("ADMIN", "MESERO", "CLIENTE")
                        .requestMatchers("/pedidos/**").hasAnyRole("ADMIN", "MESERO", "COCINA", "DOMICILIARIO", "CLIENTE")
                        .requestMatchers("/pagos/**").hasAnyRole("ADMIN", "MESERO", "DOMICILIARIO", "CLIENTE")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/acceso-denegado")
                );

        return http.build();
    }
}
