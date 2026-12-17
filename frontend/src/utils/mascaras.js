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
export function mascararCelular(texto) {
  const d = soDigitos(texto).slice(0, 11)
  if (d.length === 0) return ''
  if (d.length <= 2) return '(' + d
  const numero = d.slice(2)
  const corte = d.length === 11 ? 5 : 4
  const fim = numero.length > corte ? '-' + numero.slice(corte) : ''
  return '(' + d.slice(0, 2) + ') ' + numero.slice(0, corte) + fim
}
