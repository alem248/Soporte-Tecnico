package pe.edu.laboratorio.tecnico.repository;

import pe.edu.laboratorio.tecnico.model.Tecnico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TecnicoRepository extends JpaRepository<Tecnico, Long> {
    Optional<Tecnico> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
