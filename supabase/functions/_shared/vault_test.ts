import { assertEquals, assertNotEquals } from "jsr:@std/assert@1";
import { decryptPassword, encryptPassword } from "./vault.ts";

Deno.test("password round-trip through AES-GCM", async () => {
  const raw = new Uint8Array(32);
  crypto.getRandomValues(raw);
  let binary = "";
  for (const byte of raw) binary += String.fromCharCode(byte);
  Deno.env.set("PASSWORD_VAULT_KEY", btoa(binary));

  const plain = "Мой-пароль-123";
  const first = await encryptPassword(plain);
  const second = await encryptPassword(plain);
  assertNotEquals(first, second);
  assertEquals(await decryptPassword(first), plain);
  assertEquals(await decryptPassword(second), plain);
});
