// Máscaras dos campos enquanto a pessoa digita (CPF e celular), sem React, para testar.
// A tela mostra o valor com pontuação; para a API vai só o que soDigitos devolve.

export function soDigitos(texto) {
  return String(texto || '').replace(/\D/g, '')
}

// "52998224725" -> "529.982.247-25"; parcial "5299" -> "529.9". Corta em 11 dígitos.
// A pontuação só entra quando vem um dígito depois dela: apagar nunca "trava" num ponto ou traço.
export function mascararCpf(texto) {
  const d = soDigitos(texto).slice(0, 11)
  let saida = d.slice(0, 3)
  if (d.length > 3) saida += '.' + d.slice(3, 6)
  if (d.length > 6) saida += '.' + d.slice(6, 9)
  if (d.length > 9) saida += '-' + d.slice(9, 11)
  return saida
}

// "31987654321" -> "(31) 98765-4321"; fixo "3133334444" -> "(31) 3333-4444". Corta em 11 dígitos.
// Até 10 dígitos o número fica 4 + 4 (fixo); com 11, 5 + 4 (celular).
// Colado com o código do país ("+55 31 98765-4321": 12 ou 13 dígitos começando com 55), o 55 sai.
export function mascararCelular(texto) {
  let d = soDigitos(texto)
  if ((d.length === 12 || d.length === 13) && d.startsWith('55')) d = d.slice(2)
  d = d.slice(0, 11)
  if (d.length === 0) return ''
  if (d.length <= 2) return '(' + d
  const numero = d.slice(2)
  const corte = d.length === 11 ? 5 : 4
  const fim = numero.length > corte ? '-' + numero.slice(corte) : ''
  return '(' + d.slice(0, 2) + ') ' + numero.slice(0, corte) + fim
}

// Onde o cursor fica no texto já mascarado: logo depois do enésimo dígito (0: no começo)
export function posicaoDoCursor(textoNovo, digitosAntesDoCursor) {
  if (digitosAntesDoCursor <= 0) return 0
  let vistos = 0
  for (let i = 0; i < textoNovo.length; i++) {
    if (/\d/.test(textoNovo[i])) {
      vistos++
      if (vistos === digitosAntesDoCursor) return i + 1
    }
  }
  return textoNovo.length
}

// Aplica a máscara ao que o campo tem agora (bruto), com o cursor em "cursor", e diz onde o cursor fica depois.
// Se a pessoa apagou só uma pontuação (Backspace logo depois de ponto, traço ou parêntese), apaga o dígito de
// antes, senão a máscara poria a pontuação de volta e o Backspace pareceria não funcionar.
export function aplicarMascara(anterior, bruto, cursor, mascarar) {
  let digitos = soDigitos(bruto)
  let antes = soDigitos(bruto.slice(0, cursor)).length
  const apagouSoPontuacao = bruto.length < anterior.length && digitos === soDigitos(anterior)
  if (apagouSoPontuacao && antes > 0) {
    digitos = digitos.slice(0, antes - 1) + digitos.slice(antes)
    antes -= 1
  }
  const texto = mascarar(digitos)
  // A máscara pode tirar dígitos do começo (o 55 do país) ou do fim (o limite de 11): o cursor acompanha
  const ficaram = soDigitos(texto)
  const tiradosDoComeco = digitos.startsWith(ficaram) ? 0 : digitos.indexOf(ficaram)
  const posicao = Math.min(Math.max(antes - Math.max(tiradosDoComeco, 0), 0), ficaram.length)
  return { texto, cursor: posicaoDoCursor(texto, posicao) }
}
