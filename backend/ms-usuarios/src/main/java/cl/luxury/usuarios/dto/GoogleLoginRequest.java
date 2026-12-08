package cl.luxury.usuarios.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record GoogleLoginRequest(@NotBlank String credential,
    @Size(max = 15) String run, @Size(min = 4, max = 10) String password) {}
