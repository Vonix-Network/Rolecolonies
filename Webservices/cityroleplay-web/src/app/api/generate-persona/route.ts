import { NextResponse } from 'next/server';
import OpenAI from 'openai';

const openai = new OpenAI({ apiKey: process.env.OPENAI_API_KEY || "dummy_key_for_build" });
const SERVICE_API_KEY = process.env.SERVICE_API_KEY || "dev-secret-key";

export async function POST(req: Request) {
  try {
    const apiKey = req.headers.get('x-api-key') || req.headers.get('X-API-KEY');
    if (apiKey !== SERVICE_API_KEY) {
      return NextResponse.json({ detail: 'Invalid API Key' }, { status: 401 });
    }

    const body = await req.json();
    const npcType = body.npc_type;

    if (!npcType) {
      return NextResponse.json({ detail: 'npc_type is required' }, { status: 400 });
    }

    const prompt = `Generate a creative persona for a Minecraft NPC whose role/type is: ${npcType}. Return JSON with exactly these keys: 'name' (string), 'traits' (array of 2-3 strings), 'backstory' (short string), 'mood' (string).`;

    const response = await openai.chat.completions.create({
      model: "gpt-4o-mini",
      messages: [{ role: "user", content: prompt }],
      response_format: { type: "json_object" },
      max_tokens: 200,
      temperature: 0.8,
    });

    const content = response.choices[0].message.content;
    const data = content ? JSON.parse(content) : {};

    return NextResponse.json({
      name: data.name || "Citizen",
      traits: data.traits || ["neutral"],
      backstory: data.backstory || "Just a regular person.",
      mood: data.mood || "calm"
    });

  } catch (error) {
    console.error("Failed to generate persona:", error);
    return NextResponse.json({
      name: "Bob",
      traits: ["simple"],
      backstory: "A simple guy.",
      mood: "fine"
    });
  }
}
