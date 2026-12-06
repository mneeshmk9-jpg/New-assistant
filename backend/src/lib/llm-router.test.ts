import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const generateContentMock = vi.fn();

vi.mock("@google/genai", () => ({
  GoogleGenAI: class {
    models = { generateContent: generateContentMock };
  }
}));

import { formatCurrentDateContext, routeAssistantRequest } from "./llm-router";

describe("llm-router", () => {
  const originalKey = process.env.GEMINI_API_KEY;
  const originalModel = process.env.GEMINI_MODEL;

  beforeEach(() => {
    vi.useFakeTimers();
    process.env.GEMINI_API_KEY = "test-key";
    delete process.env.GEMINI_MODEL;
    generateContentMock.mockReset();
  });

  afterEach(() => {
    vi.useRealTimers();
    if (originalKey === undefined) delete process.env.GEMINI_API_KEY;
    else process.env.GEMINI_API_KEY = originalKey;
    if (originalModel === undefined) delete process.env.GEMINI_MODEL;
    else process.env.GEMINI_MODEL = originalModel;
  });

  it("formats ISO date (en-CA), English weekday (en-US), and time in Asia/Kolkata across UTC midnight", () => {
    // 2026-12-02 20:00:00 UTC == 2026-12-03 01:30:00 AM IST (Thursday)
    const utcEvening = new Date("2026-12-02T20:00:00Z");
    const formatted = formatCurrentDateContext(utcEvening);
    expect(formatted).toBe("Current date/time (Asia/Kolkata): 2026-12-03, Thursday, 01:30 AM");
  });

  it("prepends server-side Asia/Kolkata date context to Gemini contents on every request", async () => {
    vi.setSystemTime(new Date("2026-12-03T06:45:00Z")); // 12:15 PM IST on Thursday
    generateContentMock.mockResolvedValue({
      text: JSON.stringify({ reply: "Aaj Thursday, 3 December 2026 hai.", actions: [] })
    });

    const out = await routeAssistantRequest({ text: "Aaj ka din kya hai?", history: [] });

    expect(out.reply).toBe("Aaj Thursday, 3 December 2026 hai.");
    expect(generateContentMock).toHaveBeenCalledTimes(1);
    const callArg = generateContentMock.mock.calls[0][0];
    expect(callArg.model).toBe("gemini-2.5-flash");
    expect(callArg.contents).toMatch(
      /^Current date\/time \(Asia\/Kolkata\): 2026-12-03, Thursday, 12:15 PM\n\{"conversation_history":\[\],"latest_user_message":"Aaj ka din kya hai\?"\}$/
    );
    expect(callArg.config.systemInstruction).toContain(
      "Use the server-provided current date and time context (Asia/Kolkata)"
    );
    expect(callArg.config.systemInstruction).toContain(
      `Current epoch milliseconds: ${new Date("2026-12-03T06:45:00Z").getTime()}.`
    );
  });
});
