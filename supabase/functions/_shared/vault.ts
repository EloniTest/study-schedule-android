const encoder = new TextEncoder();
const decoder = new TextDecoder();

function bytesToBase64(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary);
}

function base64ToBytes(value: string): Uint8Array<ArrayBuffer> {
  const binary = atob(value);
  const buffer = new ArrayBuffer(binary.length);
  const bytes = new Uint8Array(buffer);
  for (let index = 0; index < binary.length; index += 1) {
    bytes[index] = binary.charCodeAt(index);
  }
  return bytes;
}

function getKey(): Promise<CryptoKey> {
  const raw = Deno.env.get("PASSWORD_VAULT_KEY");
  if (!raw) {
    throw new Error("PASSWORD_VAULT_KEY не задан");
  }
  const bytes = base64ToBytes(raw);
  if (bytes.length !== 32) {
    throw new Error("PASSWORD_VAULT_KEY должен быть 32 байтами в base64");
  }
  return crypto.subtle.importKey(
    "raw",
    bytes,
    { name: "AES-GCM" },
    false,
    ["encrypt", "decrypt"],
  );
}

export async function encryptPassword(plain: string): Promise<string> {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const cipher = await crypto.subtle.encrypt(
    { name: "AES-GCM", iv },
    await getKey(),
    encoder.encode(plain),
  );
  return `${bytesToBase64(iv)}.${bytesToBase64(new Uint8Array(cipher))}`;
}

export async function decryptPassword(ciphertext: string): Promise<string> {
  const [ivPart, dataPart] = ciphertext.split(".");
  if (!ivPart || !dataPart) {
    throw new Error("Некорректный формат зашифрованного пароля");
  }
  const plain = await crypto.subtle.decrypt(
    { name: "AES-GCM", iv: base64ToBytes(ivPart) },
    await getKey(),
    base64ToBytes(dataPart),
  );
  return decoder.decode(plain);
}
