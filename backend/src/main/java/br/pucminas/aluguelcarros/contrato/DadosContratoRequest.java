package br.pucminas.aluguelcarros.contrato;

/** Dados que o cliente informa para gerar o contrato. Só entram no PDF: nunca são gravados nem registrados em log. */
public record DadosContratoRequest(
        String endereco,
        String cnh,
        String rg) {

    // Evita que o endereço, a CNH e o RG apareçam em log por acidente
    @Override
    public String toString() {
        return "DadosContratoRequest[...]";
    }
}
