import { createClient, type SupabaseClient } from "npm:@supabase/supabase-js@2";

export const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

export function json(data: unknown, status = 200): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      ...corsHeaders,
      "Content-Type": "application/json",
    },
  });
}

export function handleOptions(req: Request): Response | null {
  if (req.method === "OPTIONS") {
    return new Response("ok", { status: 200, headers: corsHeaders });
  }
  return null;
}

export function getBearerToken(req: Request): string | null {
  const header = req.headers.get("Authorization") ?? "";
  if (!header.toLowerCase().startsWith("bearer ")) return null;
  return header.slice("bearer ".length).trim() || null;
}

export interface Caller {
  id: string;
  username: string;
  role: "owner" | "admin";
  admin: SupabaseClient;
}

export async function getCaller(req: Request): Promise<Caller | Response> {
  const token = getBearerToken(req);
  if (!token) return json({ message: "Требуется авторизация" }, 401);

  const url = Deno.env.get("SUPABASE_URL");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!url || !serviceKey) {
    return json({
      message:
        "Сервер не настроен: нет SUPABASE_URL или SUPABASE_SERVICE_ROLE_KEY",
    }, 500);
  }

  const admin = createClient(url, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: userData, error: userError } = await admin.auth.getUser(token);
  if (userError || !userData.user) {
    return json({ message: "Сессия недействительна" }, 401);
  }

  const { data: profile, error: profileError } = await admin
    .from("profiles")
    .select("id, username, role")
    .eq("id", userData.user.id)
    .maybeSingle();

  if (profileError || !profile || !["owner", "admin"].includes(profile.role)) {
    return json({ message: "Профиль не найден или роль не назначена" }, 403);
  }

  return {
    id: profile.id,
    username: profile.username,
    role: profile.role,
    admin,
  };
}
