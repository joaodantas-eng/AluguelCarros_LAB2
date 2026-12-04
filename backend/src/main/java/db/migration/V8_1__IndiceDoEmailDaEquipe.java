package db.migration;

import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * E-mail da equipe único em qualquer caixa: índice único em lower(email) na tabela funcionarios.
 * O cadastro já grava em minúsculas e o login compara com lower(); o índice garante isso no banco.
 *
 * Fica em Java porque só o PostgreSQL aceita índice por expressão. No H2 dos testes a migração não faz
 * nada (lá vale o UNIQUE(email) da V1 e a conferência do EquipeService).
 * Se já existirem dois e-mails que só mudam na caixa, a criação falha e a aplicação não sobe:
 * acerte os e-mails à mão antes (nenhum dado é apagado aqui).
 */
public class V8_1__IndiceDoEmailDaEquipe extends BaseJavaMigration {

    @Override
    public void migrate(Context contexto) throws Exception {
        String banco = contexto.getConnection().getMetaData().getDatabaseProductName();
        if (!"PostgreSQL".equalsIgnoreCase(banco)) {
            return;
        }
        try (Statement comando = contexto.getConnection().createStatement()) {
            comando.execute("CREATE UNIQUE INDEX ux_funcionarios_email_minusculo ON funcionarios (lower(email))");
        }
    }
}
