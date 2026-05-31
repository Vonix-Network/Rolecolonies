import { NextResponse } from 'next/server';
import OpenAI from 'openai';
import fs from 'fs';
import path from 'path';

const openai = new OpenAI({ apiKey: process.env.OPENAI_API_KEY || "dummy_key_for_build" });
const SERVICE_API_KEY = process.env.SERVICE_API_KEY || "dev-secret-key";

const MEMORY_DIR = path.join(process.cwd(), 'memory');

// Ensure memory dir exists
if (!fs.existsSync(MEMORY_DIR)) {
  fs.mkdirSync(MEMORY_DIR, { recursive: true });
}

function getMemoryPath(npcUuid: string, playerUuid: string) {
  return path.join(MEMORY_DIR, `${npcUuid}_${playerUuid}.json`);
}

function loadSummary(npcUuid: string, playerUuid: string): string {
  const p = getMemoryPath(npcUuid, playerUuid);
  if (fs.existsSync(p)) {
    try {
      const data = JSON.parse(fs.readFileSync(p, 'utf-8'));
      return data.summary || "";
    } catch { return ""; }
  }
  return "";
}

function saveSummary(npcUuid: string, playerUuid: string, summary: string) {
  const p = getMemoryPath(npcUuid, playerUuid);
  fs.writeFileSync(p, JSON.stringify({ summary }), 'utf-8');
}

function getWorldMemoryPath(npcUuid: string) {
  return path.join(MEMORY_DIR, `npc_${npcUuid}_world.json`);
}

function loadWorldMemory(npcUuid: string): string {
  const p = getWorldMemoryPath(npcUuid);
  if (fs.existsSync(p)) {
    try {
      const data = JSON.parse(fs.readFileSync(p, 'utf-8'));
      return data.world_summary || "";
    } catch { return ""; }
  }
  return "";
}

function saveWorldMemory(npcUuid: string, summary: string) {
  const p = getWorldMemoryPath(npcUuid);
  fs.writeFileSync(p, JSON.stringify({ world_summary: summary }), 'utf-8');
}

async function summarizeBackground(
  npcUuid: string, 
  playerUuid: string, 
  oldSummary: string, 
  history: any[], 
  currentMsg: string, 
  currentReply: string
) {
  try {
    const lines = [];
    if (oldSummary) lines.push(`CURRENT PERSONAL MEMORY SUMMARY:\n${oldSummary}\n`);
    lines.push("RECENT CONVERSATION:");
    for (const msg of history) {
      lines.push(`${msg.role}: ${msg.content}`);
    }
    lines.push(`user: ${currentMsg}`);
    lines.push(`assistant: ${currentReply}`);

    const prompt = lines.join("\n") + "\n\nBased on the above conversation, write a concise but detailed updated long-term memory summary of the user. Focus on facts, their job, money, relationships, and promises made. Replace the old summary entirely with the new updated version. Do not write a conversational response, only write the summary.";

    const response = await openai.chat.completions.create({
      model: "gpt-4o-mini",
      messages: [{ role: "user", content: prompt }],
      max_tokens: 300,
      temperature: 0.3
    });
    
    const newSummary = response.choices[0].message.content?.trim() || "";
    saveSummary(npcUuid, playerUuid, newSummary);

    const worldOld = loadWorldMemory(npcUuid);
    const worldPrompt = `CURRENT WORLD MEMORY:\n${worldOld}\n\nRECENT EVENTS INVOLVING A PLAYER:\n` + lines.slice(1).join("\n") + "\n\nUpdate your general world memory based on this interaction. Only include new facts about the world, store, or general environment, not player-specific details. Keep it very brief.";
    
    const wResponse = await openai.chat.completions.create({
      model: "gpt-4o-mini",
      messages: [{ role: "user", content: worldPrompt }],
      max_tokens: 200,
      temperature: 0.3
    });
    const newWorld = wResponse.choices[0].message.content?.trim() || "";
    saveWorldMemory(npcUuid, newWorld);
  } catch (e) {
    console.error("Failed background summarization", e);
  }
}

const HOTEL_TOOLS = [
  {
    type: "function" as const,
    function: {
      name: "rent_property",
      description: "Rents a specific property room to the player.",
      parameters: { type: "object", properties: { property_id: { type: "string" } }, required: ["property_id"] }
    }
  },
  {
    type: "function" as const,
    function: {
      name: "checkout_property",
      description: "Checks the player out of a specific room, calculating and billing their stay.",
      parameters: { type: "object", properties: { property_id: { type: "string" } }, required: ["property_id"] }
    }
  },
  {
    type: "function" as const,
    function: {
      name: "pay_debt",
      description: "Accepts a debt payment from the player.",
      parameters: { type: "object", properties: { amount: { type: "integer" } }, required: ["amount"] }
    }
  }
];

const EMPLOYMENT_TOOLS = [
  {
    type: "function" as const,
    function: {
      name: "assign_task",
      description: "Assigns a crafting or delivery task to the player.",
      parameters: {
        type: "object",
        properties: {
          item_id: { type: "string", description: "Resource location of the item to craft/deliver e.g. farmersdelight:pizza" },
          quantity: { type: "integer", description: "How many items required" },
          reward_per_item_cents: { type: "integer", description: "Cents paid per item e.g. 1000 for $10.00" }
        },
        required: ["item_id", "quantity", "reward_per_item_cents"]
      }
    }
  },
  {
    type: "function" as const,
    function: {
      name: "process_payroll",
      description: "Processes payroll for the player, paying them for completed tasks.",
      parameters: { type: "object", properties: {} }
    }
  }
];

export async function POST(req: Request) {
  try {
    const apiKey = req.headers.get('x-api-key') || req.headers.get('X-API-KEY');
    if (apiKey !== SERVICE_API_KEY) {
      return NextResponse.json({ detail: 'Invalid API Key' }, { status: 401 });
    }

    const body = await req.json();
    const longTermSummary = loadSummary(body.npc_uuid, body.player_uuid);
    const worldMemory = loadWorldMemory(body.npc_uuid);

    let enhancedPrompt = body.system_prompt;
    if (body.npc_persona) {
      enhancedPrompt = body.npc_persona + "\n\n" + enhancedPrompt;
    }
    if (longTermSummary) {
      enhancedPrompt += `\n\nYOUR LONG-TERM MEMORY OF THIS PLAYER:\n${longTermSummary}`;
    }
    if (worldMemory) {
      enhancedPrompt += `\n\nYOUR MEMORY OF THE WORLD AND RECENT EVENTS:\n${worldMemory}`;
    }

    const messages: any[] = [{ role: "system", content: enhancedPrompt }];
    
    for (const msg of (body.history || [])) {
      const role = msg.role === "assistant" ? "assistant" : "user";
      messages.push({ role, content: msg.content });
    }
    messages.push({ role: "user", content: body.message });

    const toolsToUse = [];
    if (body.npc_role && body.npc_role.toLowerCase().includes("receptionist")) {
      toolsToUse.push(...HOTEL_TOOLS);
    }
    if (body.npc_role && body.npc_role.toLowerCase().includes("manager")) {
      toolsToUse.push(...EMPLOYMENT_TOOLS);
    }

    const completionKwargs: any = {
      model: "gpt-4o-mini",
      messages,
      max_tokens: 150,
      temperature: 0.7
    };

    if (toolsToUse.length > 0) {
      completionKwargs.tools = toolsToUse;
    }

    const response = await openai.chat.completions.create(completionKwargs);
    const replyMessage = response.choices[0].message;
    let replyText = replyMessage.content || "";

    let action = null;
    let action_target = null;
    let action_amount = null;
    let action_quantity = null;

    if (replyMessage.tool_calls && replyMessage.tool_calls.length > 0) {
      const toolCall = replyMessage.tool_calls[0] as any;
      action = toolCall.function.name;
      const args = JSON.parse(toolCall.function.arguments);

      if (action === "rent_property" || action === "checkout_property") {
        action_target = args.property_id;
      } else if (action === "pay_debt") {
        action_amount = args.amount;
      } else if (action === "assign_task") {
        action_target = args.item_id;
        action_quantity = args.quantity || 1;
        action_amount = args.reward_per_item_cents || 1000;
      }

      if (!replyText) {
        if (action === "rent_property") replyText = `*hands over the keys to ${action_target}*`;
        else if (action === "checkout_property") replyText = `*calculates your bill for ${action_target} and processes checkout*`;
        else if (action === "pay_debt") replyText = `*processes your payment of $${(action_amount / 100).toFixed(2)} towards your debt*`;
        else if (action === "assign_task") replyText = `*writes down a task for ${action_quantity}x ${action_target}*`;
        else if (action === "process_payroll") replyText = `*checks the ledger and hands you your pay*`;
      }
    }

    let clear_buffer = false;
    if (body.history && body.history.length >= 8) {
      // Fire and forget background task
      summarizeBackground(
        body.npc_uuid, 
        body.player_uuid, 
        longTermSummary, 
        body.history, 
        body.message, 
        replyText
      );
      clear_buffer = true;
    }

    return NextResponse.json({
      reply: replyText,
      clear_buffer,
      action,
      action_target,
      action_amount,
      action_quantity
    });

  } catch (error) {
    console.error("Error calling OpenAI:", error);
    return NextResponse.json({ detail: "Internal Server Error from AI provider" }, { status: 500 });
  }
}
