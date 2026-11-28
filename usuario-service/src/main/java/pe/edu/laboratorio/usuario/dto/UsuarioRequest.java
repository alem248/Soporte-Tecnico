package pe.edu.laboratorio.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UsuarioRequest(
        @NotBlank(message = "el nombre es obligatorio") @Size(max = 120, message = "el nombre no puede superar 120 caracteres") String nombre,
        @NotBlank(message = "el email es obligatorio") @Email(message = "el email no tiene un formato válido") @Size(max = 150) String email,
        @Pattern(regexp = "\\+?[0-9\\s-]{6,20}", message = "el teléfono debe tener entre 6 y 20 caracteres numéricos") String telefono) {}
