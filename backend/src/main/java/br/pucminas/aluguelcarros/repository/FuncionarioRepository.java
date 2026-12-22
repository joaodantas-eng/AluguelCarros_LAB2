package br.pucminas.aluguelcarros.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.PapelFuncionario;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Long> {

    // O e-mail da equipe vale em qualquer caixa: compara em minúsculas (quem chama passa já em minúsculas)
    @Query("select f from Funcionario f where lower(f.email) = :emailMinusculo")
    Optional<Funcionario> buscarPorEmail(@Param("emailMinusculo") String emailMinusculo);

    List<Funcionario> findByLocadoraId(Long locadoraId);

    Optional<Funcionario> findByIdAndLocadoraId(Long id, Long locadoraId);

    List<Funcionario> findByPapelOrderById(PapelFuncionario papel);

    Optional<Funcionario> findFirstByLocadoraIdAndPapelOrderById(Long locadoraId, PapelFuncionario papel);
}
