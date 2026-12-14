import { getCaller, handleOptions, json } from "../_shared/edge.ts";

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
    const expectedRevision = Number(body?.expected_revision);
    if (!Number.isInteger(expectedRevision) || expectedRevision < 0) {
      return json({ message: "Не указан expected_revision" }, 400);
    }

    const { data: draft, error: draftError } = await caller.admin
      .from("draft_schedule")
      .select("document, revision")
      .eq("id", 1)
      .single();
    if (draftError || !draft) {
      return json({ message: "Черновик не найден" }, 404);
    }
    if (draft.revision !== expectedRevision) {
      return json({
        message: "Черновик уже изменился. Обновите его и попробуйте снова.",
      }, 409);
    }

    const document = draft.document;
    if (
      !document ||
      typeof document !== "object" ||
      typeof document.semesterStart !== "string" ||
      !document.semesterStart.trim()
    ) {
      return json({
        message: "Нельзя опубликовать расписание без даты начала семестра",
      }, 400);
    }

    const now = new Date().toISOString();
    const { data: published, error: publishError } = await caller.admin
      .from("published_schedule")
      .update({
        document,
        revision: draft.revision,
        published_at: now,
      })
      .eq("id", 1)
      .select("document, revision, published_at")
      .single();
    if (publishError || !published) {
      return json({
        message: publishError?.message ?? "Не удалось опубликовать",
      }, 500);
    }

    return json(published);
  } catch (error) {
    console.error(error);
    return json({ message: "Внутренняя ошибка сервера" }, 500);
  }
});
