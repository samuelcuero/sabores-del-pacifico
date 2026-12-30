package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.UsuarioFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.ClienteUsuarioMapper;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import com.samuelcuero.saborespacifico.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteUsuarioMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          ClienteUsuarioMapper mapper,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAllByOrderByRolAscNombreCompletoAsc();
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarActivosPorRol(RolUsuario rol) {
        return usuarioRepository.findByRolAndActivoTrueOrderByNombreCompletoAsc(rol);
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el usuario con ID " + id));
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorUsername(String username) {
        return usuarioRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el usuario '" + username + "'"));
    }

    @Transactional
    public Usuario guardar(UsuarioFormDTO dto) {
        String usernameNorm = dto.getUsername().trim().toLowerCase();
        String emailNorm = dto.getEmail().trim().toLowerCase();

        usuarioRepository.findByUsernameIgnoreCase(usernameNorm)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(u -> {
                    throw new ReglaNegocioException("username", "El nombre de usuario '" + usernameNorm + "' ya está registrado");
                });

        usuarioRepository.findByEmailIgnoreCase(emailNorm)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(u -> {
                    throw new ReglaNegocioException("email", "El correo electrónico '" + emailNorm + "' ya está en uso");
                });

        Usuario entidad;
        if (dto.getId() == null) {
            if (dto.getPassword() == null || dto.getPassword().isBlank() || dto.getPassword().trim().length() < 8) {
                throw new ReglaNegocioException("password", "Para crear un usuario debe ingresar una contraseña de al menos 8 caracteres");
            }
            entidad = new Usuario();
            entidad.setPasswordHash(passwordEncoder.encode(dto.getPassword().trim()));
        } else {
            entidad = obtenerPorId(dto.getId());
            if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
                if (dto.getPassword().trim().length() < 8) {
                    throw new ReglaNegocioException("password", "La nueva contraseña debe tener al menos 8 caracteres");
                }
                entidad.setPasswordHash(passwordEncoder.encode(dto.getPassword().trim()));
            }
        }

        mapper.actualizarUsuario(entidad, dto);
        return usuarioRepository.save(entidad);
    }

    @Transactional
    public Usuario alternarEstado(Long id, String usernameActual) {
        Usuario usuario = obtenerPorId(id);
        if (usuario.getUsername().equalsIgnoreCase(usernameActual)) {
            throw new ReglaNegocioException("No puede desactivar su propia sesión de usuario activa");
        }
        usuario.setActivo(!usuario.isActivo());
        return usuarioRepository.save(usuario);
    }
}
