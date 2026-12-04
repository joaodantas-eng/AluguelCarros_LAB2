package br.pucminas.aluguelcarros.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.pucminas.aluguelcarros.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /** Só a hora da última troca de senha, sem carregar o usuário (vazio = usuário não existe mais). */
    @Query("select new br.pucminas.aluguelcarros.repository.SenhaAlterada(u.senhaAlteradaEm) "
            + "from Usuario u where u.id = :id")
    Optional<SenhaAlterada> senhaAlteradaEm(@Param("id") Long id);
}
