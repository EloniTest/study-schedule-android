import { getCaller, handleOptions, json } from "../_shared/edge.ts";
import { decryptPassword, encryptPassword } from "../_shared/vault.ts";

const USERNAME_REGEX = /^(?=.{3,32}$)[a-z0-9_-]+(?:\.[a-z0-9_-]+)*$/;

type ProfileRow = {
  id: string;
  username: string;
  role: string;
  created_at: string;
};

function normalizeUsername(value: unknown): string | null {
  if (typeof value !== "string") return null;
  const username = value.trim().toLowerCase();
  return USERNAME_REGEX.test(username) ? username : null;
}

function validPassword(value: unknown): value is string {
  return typeof value === "string" && value.length >= 6;
}

Deno.serve(async (req) => {
  const options = handleOptions(req);
  if (options) return options;
  if (req.method !== "POST") {
    return json({ message: "Метод не поддерживается" }, 405);
  }

  try {
    const caller = await getCaller(req);
    if (caller instanceof Response) return caller;

    const body = await req.json().catch(() => null);
    const action = typeof body?.action === "string" ? body.action : "";
    const admin = caller.admin;

    if (action === "change_password") {
      if (!validPassword(body?.new_password)) {
        return json(
          { message: "Пароль должен быть не короче 6 символов" },
          400,
        );
      }
      const ciphertext = caller.role === "admin"
        ? await encryptPassword(body.new_password)
        : null;
      const { error: updateError } = await admin.auth.admin.updateUserById(
        caller.id,
        { password: body.new_password },
      );
      if (updateError) {
        return json({ message: updateError.message }, 400);
      }
      if (ciphertext) {
        const { error: vaultError } = await admin
          .from("admin_password_vault")
          .upsert({ user_id: caller.id, ciphertext });
        if (vaultError) {
          return json({
            message:
              "Пароль изменён, но не сохранён в хранилище: попробуйте сбросить его владельцем",
          }, 500);
        }
      }
      return json({ message: "Пароль изменён" });
    }

    // Остальные действия доступны только владельцу.
    if (caller.role !== "owner") {
      return json({ message: "Действие доступно только владельцу" }, 403);
    }

    if (action === "list") {
      const { data: profiles, error: profilesError } = await admin
        .from("profiles")
        .select("id, username, role, created_at")
        .eq("role", "admin")
        .order("username");
      if (profilesError) {
        return json({ message: profilesError.message }, 500);
      }
      const rows = (profiles ?? []) as ProfileRow[];
      if (rows.length === 0) return json({ accounts: [] });

      const { data: vault, error: vaultError } = await admin
        .from("admin_password_vault")
        .select("user_id, ciphertext")
        .in("user_id", rows.map((row) => row.id));
      if (vaultError) {
        return json({ message: vaultError.message }, 500);
      }
      const passwords = new Map<string, string | null>();
      for (const item of (vault ?? [])) {
        try {
          passwords.set(item.user_id, await decryptPassword(item.ciphertext));
        } catch {
          passwords.set(item.user_id, null);
        }
      }
      return json({
        accounts: rows.map((row) => ({
          id: row.id,
          username: row.username,
          password: passwords.get(row.id) ?? null,
          created_at: row.created_at,
        })),
      });
    }

    if (action === "create") {
      const username = normalizeUsername(body?.username);
      if (!username) {
        return json({
          message:
            "Логин: 3–32 символа, латиница, цифры, точка, дефис и подчёркивание",
        }, 400);
      }
      if (!validPassword(body?.password)) {
        return json(
          { message: "Пароль должен быть не короче 6 символов" },
          400,
        );
      }

      const { data: existing } = await admin
        .from("profiles")
        .select("id")
        .eq("username", username)
        .maybeSingle();
      if (existing) {
        return json({ message: "Такой логин уже занят" }, 409);
      }

      const ciphertext = await encryptPassword(body.password);
      const { data: created, error: createError } = await admin.auth.admin
        .createUser({
          email: `${username}@schedule.local`,
          password: body.password,
          email_confirm: true,
        });
      if (createError || !created.user) {
        return json({
          message: createError?.message ?? "Не удалось создать пользователя",
        }, 400);
      }

      const { data: profile, error: profileError } = await admin
        .from("profiles")
        .insert({ id: created.user.id, username, role: "admin" })
        .select("id, username, created_at")
        .single();
      if (profileError || !profile) {
        await admin.auth.admin.deleteUser(created.user.id);
        return json({
          message: profileError?.message ?? "Не удалось создать профиль",
        }, 500);
      }

      const { error: vaultError } = await admin
        .from("admin_password_vault")
        .insert({ user_id: created.user.id, ciphertext });
      if (vaultError) {
        await admin.auth.admin.deleteUser(created.user.id);
        return json({ message: vaultError.message }, 500);
      }

      return json({
        account: {
          id: profile.id,
          username: profile.username,
          password: body.password,
          created_at: profile.created_at,
        },
      }, 201);
    }

    if (action === "delete") {
      const userId = typeof body?.user_id === "string" ? body.user_id : "";
      if (!userId) return json({ message: "Не указан user_id" }, 400);
      if (userId === caller.id) {
        return json({ message: "Нельзя удалить самого себя" }, 400);
      }

      const { data: target, error: targetError } = await admin
        .from("profiles")
        .select("id, role")
        .eq("id", userId)
        .maybeSingle();
      if (targetError || !target) {
        return json({ message: "Администратор не найден" }, 404);
      }
      if (target.role !== "admin") {
        return json({ message: "Удалять можно только администраторов" }, 400);
      }

      const { error: deleteError } = await admin.auth.admin.deleteUser(userId);
      if (deleteError) return json({ message: deleteError.message }, 500);
      return json({ message: "Администратор удалён" });
    }

    if (action === "reset_password") {
      const userId = typeof body?.user_id === "string" ? body.user_id : "";
      if (!userId) return json({ message: "Не указан user_id" }, 400);
      if (!validPassword(body?.new_password)) {
        return json(
          { message: "Пароль должен быть не короче 6 символов" },
          400,
        );
      }

      const { data: target, error: targetError } = await admin
        .from("profiles")
        .select("id, role")
        .eq("id", userId)
        .maybeSingle();
      if (targetError || !target) {
        return json({ message: "Администратор не найден" }, 404);
      }
      if (target.role !== "admin") {
        return json({
          message: "Сбрасывать пароль можно только администратору",
        }, 400);
      }

      const ciphertext = await encryptPassword(body.new_password);
      const { error: updateError } = await admin.auth.admin.updateUserById(
        userId,
        { password: body.new_password },
      );
      if (updateError) return json({ message: updateError.message }, 400);

      const { error: vaultError } = await admin
        .from("admin_password_vault")
        .upsert({ user_id: userId, ciphertext });
      if (vaultError) {
        return json({
          message:
            "Пароль изменён, но не сохранён в хранилище: сбросьте его ещё раз",
        }, 500);
      }
      return json({ message: "Пароль изменён" });
    }

    return json({ message: "Неизвестное действие" }, 400);
  } catch (error) {
    console.error(error);
    return json({ message: "Внутренняя ошибка сервера" }, 500);
  }
});
