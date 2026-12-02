package atelie_api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import atelie_api.model.Atelie;

public interface AtelieRepository extends JpaRepository<Atelie, Integer> {

    Optional<Atelie> findByIdUsuario(Integer idUsuario);

    boolean existsByIdUsuario(Integer idUsuario);

    List<Atelie> findByCidadeIgnoreCaseAndEstadoIgnoreCase(
            String cidade, String estado
    );

    List<Atelie> findByEspecialidadeIgnoreCase(
            String especialidade
    );

    List<Atelie> findByCidadeIgnoreCaseAndEstadoIgnoreCaseAndEspecialidadeIgnoreCase(
            String cidade, String estado, String especialidade
    );
}