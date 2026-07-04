import { http, type ApiResult } from '@/api/http';

const PASSWORD_PREFIX = 'rsa:v1:';

interface PasswordPublicKeyResponse {
  algorithm: string;
  publicKey: string;
}

export async function encryptPassword(password: string) {
  if (!password || password.startsWith(PASSWORD_PREFIX)) {
    return password;
  }
  const result = await http.get<unknown, ApiResult<PasswordPublicKeyResponse>>('/auth/password-public-key');
  const publicKey = await crypto.subtle.importKey(
    'spki',
    base64ToArrayBuffer(result.data.publicKey),
    { name: 'RSA-OAEP', hash: 'SHA-256' },
    false,
    ['encrypt']
  );
  const encrypted = await crypto.subtle.encrypt(
    { name: 'RSA-OAEP' },
    publicKey,
    new TextEncoder().encode(password)
  );
  return `${PASSWORD_PREFIX}${arrayBufferToBase64(encrypted)}`;
}

export async function encryptPasswordFields<T extends Record<string, any>>(data: T, fields: Array<keyof T>) {
  const next: Record<string, any> = { ...data };
  await Promise.all(fields.map(async (field) => {
    const key = String(field);
    if (typeof next[key] === 'string') {
      next[key] = await encryptPassword(next[key]);
    }
  }));
  return next as T;
}

function base64ToArrayBuffer(value: string) {
  const binary = window.atob(value);
  const bytes = new Uint8Array(binary.length);
  for (let index = 0; index < binary.length; index += 1) {
    bytes[index] = binary.charCodeAt(index);
  }
  return bytes.buffer;
}

function arrayBufferToBase64(value: ArrayBuffer) {
  const bytes = new Uint8Array(value);
  let binary = '';
  bytes.forEach((byte) => {
    binary += String.fromCharCode(byte);
  });
  return window.btoa(binary);
}
