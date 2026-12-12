import { useEffect, useState } from 'react'
import { fipeMarcas, fipeModelos, fipeAnos, fipeVeiculo, ehSessaoVencida } from '../services/api'
import Aviso from '../ui/Aviso'
import Campo from '../ui/Campo'

/**
 * Três listas em sequência (Marca, Modelo, Ano) que consultam a tabela FIPE.
 * Ao escolher o ano, devolve { marca, modelo, ano, combustivel, codigoFipe, valor } por onSelecionar.
 * Se a consulta falhar, mostra o aviso e os campos do formulário continuam livres para digitar.
 */
function SeletorFipe({ onSelecionar }) {
  const [marcas, setMarcas] = useState([])
  const [modelos, setModelos] = useState([])
  const [anos, setAnos] = useState([])
  const [marca, setMarca] = useState('')
  const [modelo, setModelo] = useState('')
  const [ano, setAno] = useState('')
  const [erro, setErro] = useState('')

  useEffect(() => {
    fipeMarcas()
      .then(setMarcas)
      .catch((e) => !ehSessaoVencida(e) && setErro(e.message))
  }, [])

  function escolherMarca(codigo) {
    setMarca(codigo)
    setModelo('')
    setAno('')
    setModelos([])
    setAnos([])
    setErro('')
    if (!codigo) return
    fipeModelos(codigo)
      .then(setModelos)
      .catch((e) => !ehSessaoVencida(e) && setErro(e.message))
  }

  function escolherModelo(codigo) {
    setModelo(codigo)
    setAno('')
    setAnos([])
    setErro('')
    if (!codigo) return
    fipeAnos(marca, codigo)
      .then(setAnos)
      .catch((e) => !ehSessaoVencida(e) && setErro(e.message))
  }

  function escolherAno(codigo) {
    setAno(codigo)
    setErro('')
    if (!codigo) return
    fipeVeiculo(marca, modelo, codigo)
      .then((veiculo) => {
        if (veiculo) onSelecionar(veiculo)
      })
      .catch((e) => !ehSessaoVencida(e) && setErro(e.message))
  }

  return (
    <div>
      <div className="ac-form-grade">
        <Campo rotulo="Marca (FIPE)" como="select" value={marca} onChange={(e) => escolherMarca(e.target.value)}>
          <option value="">Escolha a marca</option>
          {marcas.map((m) => (
            <option key={m.codigo} value={m.codigo}>
              {m.nome}
            </option>
          ))}
        </Campo>
        <Campo
          rotulo="Modelo (FIPE)"
          como="select"
          value={modelo}
          onChange={(e) => escolherModelo(e.target.value)}
          disabled={!marca}
        >
          <option value="">Escolha o modelo</option>
          {modelos.map((m) => (
            <option key={m.codigo} value={m.codigo}>
              {m.nome}
            </option>
          ))}
        </Campo>
        <Campo rotulo="Ano (FIPE)" como="select" value={ano} onChange={(e) => escolherAno(e.target.value)} disabled={!modelo}>
          <option value="">Escolha o ano</option>
          {anos.map((a) => (
            <option key={a.codigo} value={a.codigo}>
              {a.nome.replace(/^32000\b/, 'Zero km')}
            </option>
          ))}
        </Campo>
      </div>
      {erro && (
        <Aviso tom="atencao" icone="alerta" titulo="Não deu para consultar a tabela FIPE." role="alert" className="ac-form-aviso">
          {erro} Você pode preencher os dados do carro à mão.
        </Aviso>
      )}
    </div>
  )
}

export default SeletorFipe
