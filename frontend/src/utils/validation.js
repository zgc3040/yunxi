export function isValidPhone(phone) {
  return /^1[3-9]\d{9}$/.test(phone)
}
