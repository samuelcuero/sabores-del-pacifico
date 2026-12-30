package com.samuelcuero.saborespacifico.repository;

import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsernameIgnoreCase(String username);

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findByRolAndActivoTrueOrderByNombreCompletoAsc(RolUsuario rol);

    List<Usuario> findAllByOrderByRolAscNombreCompletoAsc();
}
