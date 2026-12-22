#!/bin/sh
# Roda os testes do servidor no PostgreSQL, o mesmo banco do site publicado (o "mvn test" comum usa o H2, em memória).
# Uso, uma vez:  createdb alugacar_teste
#      depois:   scripts/testar-no-postgres.sh [opções do mvn, ex.: -Dtest=PedidoIT]
set -eu

banco="${BANCO_DE_TESTE:-alugacar_teste}"
# Os testes apagam e recriam dados: nunca podem rodar no banco de verdade
case "$banco" in
    *_teste*) ;;
    *) echo "O nome do banco de teste precisa conter \"_teste\" (recebi \"$banco\")." >&2; exit 1 ;;
esac

export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/$banco"
export SPRING_DATASOURCE_USERNAME="${USUARIO_DE_TESTE:-$(whoami)}"
export SPRING_DATASOURCE_PASSWORD="${SENHA_DE_TESTE:-}"
export SPRING_DATASOURCE_DRIVERCLASSNAME=org.postgresql.Driver
export SPRING_TEST_DATABASE_REPLACE=none

cd "$(dirname "$0")/../backend"
exec mvn test "$@"
