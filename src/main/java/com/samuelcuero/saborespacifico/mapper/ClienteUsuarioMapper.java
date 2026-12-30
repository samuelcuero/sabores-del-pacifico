package com.samuelcuero.saborespacifico.mapper;

import com.samuelcuero.saborespacifico.dto.ClienteFormDTO;
import com.samuelcuero.saborespacifico.dto.RegistroClienteFormDTO;
import com.samuelcuero.saborespacifico.dto.UsuarioFormDTO;
import com.samuelcuero.saborespacifico.model.entity.Cliente;
import com.samuelcuero.saborespacifico.model.entity.Usuario;
import com.samuelcuero.saborespacifico.model.enums.RolUsuario;
import org.springframework.stereotype.Component;

@Component
public class ClienteUsuarioMapper {

    public UsuarioFormDTO toUsuarioForm(Usuario entidad) {
        UsuarioFormDTO dto = new UsuarioFormDTO();
        dto.setId(entidad.getId());
        dto.setUsername(entidad.getUsername());
        dto.setNombreCompleto(entidad.getNombreCompleto());
        dto.setEmail(entidad.getEmail());
        dto.setRol(entidad.getRol());
        dto.setActivo(entidad.isActivo());
        return dto;
    }

    public void actualizarUsuario(Usuario entidad, UsuarioFormDTO dto) {
        entidad.setUsername(dto.getUsername().trim().toLowerCase());
        entidad.setNombreCompleto(dto.getNombreCompleto().trim());
        entidad.setEmail(dto.getEmail().trim().toLowerCase());
        entidad.setRol(dto.getRol());
        entidad.setActivo(dto.isActivo());
    }

    public ClienteFormDTO toClienteForm(Cliente entidad) {
        ClienteFormDTO dto = new ClienteFormDTO();
        dto.setId(entidad.getId());
        dto.setDocumento(entidad.getDocumento());
        dto.setNombreCompleto(entidad.getNombreCompleto());
        dto.setTelefono(entidad.getTelefono());
        dto.setEmail(entidad.getEmail());
        dto.setDireccion(entidad.getDireccion());
        dto.setReferenciaDireccion(entidad.getReferenciaDireccion());
        dto.setActivo(entidad.isActivo());
        return dto;
    }

    public void actualizarCliente(Cliente entidad, ClienteFormDTO dto) {
        entidad.setDocumento(dto.getDocumento().trim());
        entidad.setNombreCompleto(dto.getNombreCompleto().trim());
        entidad.setTelefono(dto.getTelefono().trim());
        entidad.setEmail(dto.getEmail().trim().toLowerCase());
        entidad.setDireccion(dto.getDireccion() != null ? dto.getDireccion().trim() : null);
        entidad.setReferenciaDireccion(dto.getReferenciaDireccion() != null ? dto.getReferenciaDireccion().trim() : null);
        entidad.setActivo(dto.isActivo());
    }

    public Usuario crearUsuarioDesdeRegistroCliente(RegistroClienteFormDTO dto, String passwordHash) {
        Usuario usuario = new Usuario();
        usuario.setUsername(dto.getUsername().trim().toLowerCase());
        usuario.setPasswordHash(passwordHash);
        usuario.setNombreCompleto(dto.getNombreCompleto().trim());
        usuario.setEmail(dto.getEmail().trim().toLowerCase());
        usuario.setRol(RolUsuario.CLIENTE);
        usuario.setActivo(true);
        return usuario;
    }

    public Cliente crearClienteDesdeRegistro(RegistroClienteFormDTO dto, Usuario usuario) {
        Cliente cliente = new Cliente();
        cliente.setUsuario(usuario);
        cliente.setDocumento(dto.getDocumento().trim());
        cliente.setNombreCompleto(dto.getNombreCompleto().trim());
        cliente.setTelefono(dto.getTelefono().trim());
        cliente.setEmail(dto.getEmail().trim().toLowerCase());
        cliente.setDireccion(dto.getDireccion().trim());
        cliente.setReferenciaDireccion(dto.getReferenciaDireccion() != null ? dto.getReferenciaDireccion().trim() : null);
        cliente.setActivo(true);
        return cliente;
    }
}
