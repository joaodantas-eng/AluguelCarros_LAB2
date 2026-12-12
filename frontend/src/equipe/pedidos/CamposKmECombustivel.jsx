import Campo from '../../ui/Campo'
import { NIVEIS_COMBUSTIVEL } from '../../utils/extras'

// Km do painel e nível de combustível (os dois opcionais), na retirada e na devolução.
// dicaKm e dicaCombustivel lembram, na devolução, o que foi anotado na retirada.
function CamposKmECombustivel({ km, combustivel, erroKm, dicaKm, dicaCombustivel, aoMudarKm, aoMudarCombustivel }) {
  return (
    <>
      <Campo
        rotulo="Km do painel (opcional)"
        dica={dicaKm}
        erro={erroKm}
        inputMode="numeric"
        autoComplete="off"
        maxLength={7}
        value={km}
        onChange={(e) => aoMudarKm(e.target.value)}
      />
      <Campo como="select" rotulo="Combustível (opcional)" dica={dicaCombustivel} value={combustivel} onChange={(e) => aoMudarCombustivel(e.target.value)}>
        <option value="">Não informar</option>
        {NIVEIS_COMBUSTIVEL.map((nivel) => (
          <option key={nivel.codigo} value={nivel.codigo}>
            {nivel.nome}
          </option>
        ))}
      </Campo>
    </>
  )
}

export default CamposKmECombustivel
