package com.samuelcuero.saborespacifico.service;

import com.samuelcuero.saborespacifico.dto.ClienteFormDTO;
import com.samuelcuero.saborespacifico.dto.RegistroClienteFormDTO;
import com.samuelcuero.saborespacifico.exception.RecursoNoEncontradoException;
import com.samuelcuero.saborespacifico.exception.ReglaNegocioException;
import com.samuelcuero.saborespacifico.mapper.ClienteUsuarioMapper;
import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.repository.ClienteRepository;
import com.samuelcuero.saborespacifico.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final ClienteUsuarioMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public ClienteService(ClienteRepository clienteRepository,
                          UsuarioRepository usuarioRepository,
                          ClienteUsuarioMapper mapper,
                          PasswordEncoder passwordEncoder) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Cliente> buscarPorFiltro(String filtro) {
        return clienteRepository.buscarPorFiltro(filtro);
    }

    @Transactional(readOnly = true)
    public List<Cliente> listarActivos() {
        return clienteRepository.findByActivoTrueOrderByNombreCompletoAsc();
    }

    @Transactional(readOnly = true)
    public Cliente obtenerPorId(Long id) {
        return clienteRepository.findWithUsuarioById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el cliente con ID " + id));
    }

    @Transactional(readOnly = true)
    public Optional<Cliente> buscarPorUsuarioId(Long usuarioId) {
        return clienteRepository.findByUsuarioId(usuarioId);
    }

    @Transactional
    public Cliente registrarCuentaPublica(RegistroClienteFormDTO dto) {
        if (!dto.getPassword().equals(dto.getConfirmarPassword())) {
            throw new ReglaNegocioException("confirmarPassword", "Las contraseñas ingresadas no coinciden");
        }

        String username = dto.getUsername().trim().toLowerCase();
        String email = dto.getEmail().trim().toLowerCase();
        String documento = dto.getDocumento().trim();

        if (usuarioRepository.existsByUsernameIgnoreCase(username)) {
            throw new ReglaNegocioException("username", "El nombre de usuario '" + username + "' ya está ocupado");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(email) || clienteRepository.existsByEmailIgnoreCase(email)) {
            throw new ReglaNegocioException("email", "El correo electrónico '" + email + "' ya se encuentra registrado");
        }
        if (clienteRepository.existsByDocumentoIgnoreCase(documento)) {
            throw new ReglaNegocioException("documento", "Ya existe un cliente con el documento '" + documento + "'");
        }

        String hash = passwordEncoder.encode(dto.getPassword());
        Usuario nuevoUsuario = usuarioRepository.save(mapper.crearUsuarioDesdeRegistroCliente(dto, hash));
        Cliente nuevoCliente = mapper.crearClienteDesdeRegistro(dto, nuevoUsuario);
        return clienteRepository.save(nuevoCliente);
    }

    @Transactional
    public Cliente guardar(ClienteFormDTO dto) {
        String documento = dto.getDocumento().trim();
        String email = dto.getEmail().trim().toLowerCase();

        clienteRepository.findByDocumentoIgnoreCase(documento)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(c -> {
                    throw new ReglaNegocioException("documento", "El documento '" + documento + "' ya pertenece a otro cliente");
                });

        clienteRepository.findByEmailIgnoreCase(email)
                .filter(existente -> !existente.getId().equals(dto.getId()))
                .ifPresent(c -> {
                    throw new ReglaNegocioException("email", "El correo '" + email + "' ya pertenece a otro cliente");
                });

        Cliente entidad = dto.getId() == null ? new Cliente() : obtenerPorId(dto.getId());
        mapper.actualizarCliente(entidad, dto);

        if (entidad.getUsuario() != null) {
            Usuario usuario = entidad.getUsuario();
            usuarioRepository.findByEmailIgnoreCase(email)
                    .filter(u -> !u.getId().equals(usuario.getId()))
                    .ifPresent(u -> {
                        throw new ReglaNegocioException("email", "El correo '" + email + "' ya está vinculado a otra cuenta de usuario");
                    });
            usuario.setNombreCompleto(entidad.getNombreCompleto());
            usuario.setEmail(entidad.getEmail());
            usuario.setActivo(entidad.isActivo());
            usuarioRepository.save(usuario);
        }

        return clienteRepository.save(entidad);
    }

    @Transactional
    public Cliente alternarEstado(Long id) {
        Cliente cliente = obtenerPorId(id);
        cliente.setActivo(!cliente.isActivo());
        if (cliente.getUsuario() != null) {
            cliente.getUsuario().setActivo(cliente.isActivo());
            usuarioRepository.save(cliente.getUsuario());
        }
        return clienteRepository.save(cliente);
    }
}
