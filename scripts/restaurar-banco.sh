#!/bin/sh
# Devolve uma cópia de segurança para um banco VAZIO (o script não mexe em banco que já tem tabelas).
# Uso:  DATABASE_URL='postgres://usuario:senha@servidor:5432/banco_vazio' scripts/restaurar-banco.sh arquivo.dump
set -eu

: "${DATABASE_URL:?Informe o endereço do banco vazio em DATABASE_URL}"
arquivo="${1:?Informe o arquivo da cópia (alugacar-....dump)}"
[ -f "$arquivo" ] || { echo "Arquivo não encontrado: $arquivo" >&2; exit 1; }

contar="select count(*) from pg_tables where schemaname = 'public'"
tabelas=$(psql "$DATABASE_URL" -XAtc "$contar")
if [ "$tabelas" != "0" ]; then
    echo "Esse banco já tem $tabelas tabelas. Crie um banco vazio e restaure nele, para não perder nada." >&2
    exit 1
fi

# Tudo ou nada: se algo falhar no meio, o banco continua vazio. O esquema "public" já existe em todo banco
lista=$(mktemp)
trap 'rm -f "$lista"' EXIT
pg_restore --list "$arquivo" | grep -v ' SCHEMA - public ' > "$lista"
pg_restore --use-list="$lista" --no-owner --no-privileges --single-transaction --exit-on-error \
    --dbname="$DATABASE_URL" "$arquivo"
echo "Cópia restaurada: $(psql "$DATABASE_URL" -XAtc "$contar") tabelas."
