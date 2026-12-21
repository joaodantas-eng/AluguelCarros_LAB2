package br.pucminas.aluguelcarros.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;


import br.pucminas.aluguelcarros.model.Cliente;

public interface ClienteRepository extends JpaRepository<Cliente, Long>, JpaSpecificationExecutor<Cliente> {

    Optional<Cliente> findByLocadoraIdAndCpf(Long locadoraId, String cpf);

    // Trava a linha do cliente até o fim da transação: dois pedidos dele ao mesmo tempo esperam um pelo outro
    Optional<Cliente> findByIdAndLocadoraId(Long id, Long locadoraId);

    boolean existsByLocadoraIdAndCpf(Long locadoraId, String cpf);

    Page<Cliente> findByLocadoraId(Long locadoraId, Pageable pageable);
}
