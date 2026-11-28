package pe.edu.laboratorio.tecnico.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TecnicoRequest(
        @NotBlank(message = "el nombre es obligatorio") @Size(max = 120, message = "el nombre no puede superar 120 caracteres") String nombre,
        @NotBlank(message = "el email es obligatorio") @Email(message = "el email no tiene un formato válido") @Size(max = 150) String email,
        @NotBlank(message = "la especialidad es obligatoria") @Size(max = 80) String especialidad) {}
