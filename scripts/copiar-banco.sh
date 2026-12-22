#!/bin/sh
# Guarda uma cópia de segurança do banco num arquivo só.
# Uso:  DATABASE_URL='postgres://usuario:senha@servidor:5432/banco' scripts/copiar-banco.sh
#
# O arquivo tem CPF, telefone e contratos dos clientes: fica fora do projeto, legível só por você. Guarde-o em lugar
# protegido e nunca mande por mensagem.
#   PASTA_DAS_COPIAS   onde guardar (padrão: ~/copias-alugacar)
#   COPIAS_GUARDADAS   quantas manter; as mais antigas saem (padrão: 30)
set -eu
umask 077

: "${DATABASE_URL:?Informe o endereço do banco em DATABASE_URL}"
pasta="${PASTA_DAS_COPIAS:-$HOME/copias-alugacar}"
manter="${COPIAS_GUARDADAS:-30}"
case "$manter" in ''|*[!0-9]*|0) echo "COPIAS_GUARDADAS precisa ser um número maior que zero." >&2; exit 1 ;; esac

mkdir -p "$pasta"
arquivo="$pasta/alugacar-$(date +%Y-%m-%d-%H%M%S).dump"
parcial="$arquivo.parcial"
# Cópia pela metade não pode passar por cópia boa: só ganha o nome final depois de conferida
trap 'rm -f "$parcial"' EXIT

pg_dump --format=custom --schema=public --no-owner --no-privileges --file="$parcial" "$DATABASE_URL"
pg_restore --list "$parcial" | grep -q 'TABLE DATA public flyway_schema_history' || {
    echo "A cópia saiu sem as tabelas do AlugaCar: confira o endereço do banco." >&2
    exit 1
}
mv "$parcial" "$arquivo"
echo "Cópia guardada: $arquivo ($(du -h "$arquivo" | cut -f1 | tr -d ' '))"

# A data no nome deixa a lista em ordem: as mais antigas ficam no fim
ls -1r "$pasta"/alugacar-*.dump | tail -n "+$((manter + 1))" | while IFS= read -r antiga; do
    rm -f "$antiga"
    echo "Cópia antiga removida: $antiga"
done
