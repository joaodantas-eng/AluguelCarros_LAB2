package br.pucminas.aluguelcarros.plataforma;

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Locadora;

/** Uma locadora na lista do administrador. dono nulo: a locadora não tem dono cadastrado. */
public record LocadoraDaPlataformaResponse(Long id, String nome, String slug, String cnpj, String whatsapp,
        boolean ativa, String donoNome, String donoEmail) {

    static LocadoraDaPlataformaResponse de(Locadora l, Funcionario dono) {
        return new LocadoraDaPlataformaResponse(l.getId(), l.getNome(), l.getSlug(), l.getCnpj(), l.getWhatsapp(),
                l.isAtiva(), dono == null ? null : dono.getNome(), dono == null ? null : dono.getEmail());
    }
}
