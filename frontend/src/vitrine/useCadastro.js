import { useState } from 'react'
import { DADOS_VAZIOS, campoDoErro, errosDoCadastro } from '../utils/cadastro'

// Estado do formulário de cadastro (tela de cadastro e revisão do pedido): os dados, os erros de cada campo e a
// "tentativa" que leva o foco ao primeiro campo com erro (ver CamposDeCadastro).
// conferir(): confere antes de enviar; false quando apontou algum campo.
// erroDaApi(mensagem): põe a mensagem no campo dela e devolve true; false quando não é de um campo só.
export function useCadastro(inicial = DADOS_VAZIOS) {
  const [dados, setDados] = useState(inicial)
  const [erros, setErros] = useState({})
  const [tentativa, setTentativa] = useState(0)

  function recusar(novos) {
    setErros(novos)
    setTentativa((atual) => atual + 1)
  }

  // Ao mexer num campo, o erro dele sai (os outros ficam até a pessoa corrigir)
  function mudar(novos, campo) {
    setDados(novos)
    setErros((atuais) => {
      if (!atuais[campo]) return atuais
      const resto = { ...atuais }
      delete resto[campo]
      return resto
    })
  }

  function conferir() {
    const encontrados = errosDoCadastro(dados)
    if (Object.keys(encontrados).length === 0) {
      setErros({})
      return true
    }
    recusar(encontrados)
    return false
  }

  function erroDaApi(mensagem) {
    const campo = campoDoErro(mensagem)
    if (!campo) return false
    recusar({ [campo]: mensagem })
    return true
  }

  return { dados, setDados, erros, tentativa, mudar, conferir, erroDaApi }
}
