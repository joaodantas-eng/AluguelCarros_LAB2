// Link tel: da locadora: com DDD (10 ou 11 dígitos) ganha +55; com 55 na frente e 12 ou 13 dígitos ganha só o +
export function linkTelefone(numero) {
  const digitos = String(numero || '').replace(/\D/g, '')
  if (digitos.length === 10 || digitos.length === 11) return 'tel:+55' + digitos
  if (digitos.startsWith('55') && (digitos.length === 12 || digitos.length === 13)) return 'tel:+' + digitos
  return 'tel:' + digitos
}
