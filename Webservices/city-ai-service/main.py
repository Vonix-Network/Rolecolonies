from fastapi import FastAPI, Header, HTTPException, Depends, BackgroundTasks, Request
from fastapi.responses import HTMLResponse, RedirectResponse
from pydantic import BaseModel
from typing import List, Optional, Dict
import os
import json
import uvicorn
from openai import AsyncOpenAI
from dotenv import load_dotenv

load_dotenv()

app = FastAPI(title="City Roleplay AI Service")

client = AsyncOpenAI()

SERVICE_API_KEY = os.getenv("SERVICE_API_KEY", "dev-secret-key")

MEMORY_DIR = "memory"
os.makedirs(MEMORY_DIR, exist_ok=True)

def verify_api_key(x_api_key: str = Header(None)):
    # Since some endpoints might not have headers easily (like simple GETs), we allow custom logic
    if x_api_key and x_api_key != SERVICE_API_KEY:
        raise HTTPException(status_code=401, detail="Invalid API Key")

class ChatMessage(BaseModel):
    role: str
    content: str

class ChatRequest(BaseModel):
    player_uuid: str
    npc_uuid: str
    npc_role: str
    store_uuid: Optional[str] = None
    message: str
    history: List[ChatMessage]
    system_prompt: str
    npc_persona: Optional[str] = None

class ChatResponse(BaseModel):
    reply: str
    clear_buffer: bool = False
    action: Optional[str] = None
    action_target: Optional[str] = None
    action_amount: Optional[int] = None
    action_quantity: Optional[int] = None

class PersonaRequest(BaseModel):
    npc_type: str

class PersonaResponse(BaseModel):
    name: str
    traits: List[str]
    backstory: str
    mood: str

def get_memory_path(npc_uuid: str, player_uuid: str):
    return os.path.join(MEMORY_DIR, f"{npc_uuid}_{player_uuid}.json")

def load_summary(npc_uuid: str, player_uuid: str) -> str:
    path = get_memory_path(npc_uuid, player_uuid)
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            data = json.load(f)
            return data.get("summary", "")
    return ""

def save_summary(npc_uuid: str, player_uuid: str, summary: str):
    path = get_memory_path(npc_uuid, player_uuid)
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"summary": summary}, f)

def get_world_memory_path(npc_uuid: str):
    return os.path.join(MEMORY_DIR, f"npc_{npc_uuid}_world.json")

def load_world_memory(npc_uuid: str) -> str:
    path = get_world_memory_path(npc_uuid)
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            data = json.load(f)
            return data.get("world_summary", "")
    return ""

def save_world_memory(npc_uuid: str, summary: str):
    path = get_world_memory_path(npc_uuid)
    with open(path, "w", encoding="utf-8") as f:
        json.dump({"world_summary": summary}, f)

async def summarize_background(npc_uuid: str, player_uuid: str, old_summary: str, history: List[ChatMessage], current_msg: str, current_reply: str):
    # Personal memory
    lines = []
    if old_summary:
        lines.append(f"CURRENT PERSONAL MEMORY SUMMARY:\n{old_summary}\n")
    lines.append("RECENT CONVERSATION:")
    for msg in history:
        lines.append(f"{msg.role}: {msg.content}")
    lines.append(f"user: {current_msg}")
    lines.append(f"assistant: {current_reply}")
    
    prompt = "\n".join(lines) + "\n\nBased on the above conversation, write a concise but detailed updated long-term memory summary of the user. Focus on facts, their job, money, relationships, and promises made. Replace the old summary entirely with the new updated version. Do not write a conversational response, only write the summary."
    
    try:
        response = await client.chat.completions.create(
            model="gpt-4o-mini",
            messages=[{"role": "user", "content": prompt}],
            max_tokens=300,
            temperature=0.3
        )
        new_summary = response.choices[0].message.content.strip()
        save_summary(npc_uuid, player_uuid, new_summary)
    except Exception as e:
        print(f"Failed to summarize personal memory: {e}")

    # World memory
    world_old = load_world_memory(npc_uuid)
    world_prompt = f"CURRENT WORLD MEMORY:\n{world_old}\n\nRECENT EVENTS INVOLVING A PLAYER:\n" + "\n".join(lines[1:]) + "\n\nUpdate your general world memory based on this interaction. Only include new facts about the world, store, or general environment, not player-specific details. Keep it very brief."
    try:
        w_response = await client.chat.completions.create(
            model="gpt-4o-mini",
            messages=[{"role": "user", "content": world_prompt}],
            max_tokens=200,
            temperature=0.3
        )
        new_world = w_response.choices[0].message.content.strip()
        save_world_memory(npc_uuid, new_world)
    except Exception as e:
        print(f"Failed to summarize world memory: {e}")


@app.post("/generate-persona", response_model=PersonaResponse)
async def generate_persona(req: PersonaRequest, x_api_key: str = Header(None)):
    if x_api_key != SERVICE_API_KEY:
        raise HTTPException(status_code=401, detail="Invalid API Key")
        
    prompt = f"Generate a creative persona for a Minecraft NPC whose role/type is: {req.npc_type}. Return JSON with exactly these keys: 'name' (string), 'traits' (array of 2-3 strings), 'backstory' (short string), 'mood' (string)."
    
    try:
        response = await client.chat.completions.create(
            model="gpt-4o-mini",
            messages=[{"role": "user", "content": prompt}],
            response_format={"type": "json_object"},
            max_tokens=200,
            temperature=0.8
        )
        data = json.loads(response.choices[0].message.content)
        return PersonaResponse(
            name=data.get("name", "Citizen"),
            traits=data.get("traits", ["neutral"]),
            backstory=data.get("backstory", "Just a regular person."),
            mood=data.get("mood", "calm")
        )
    except Exception as e:
        return PersonaResponse(name="Bob", traits=["simple"], backstory="A simple guy.", mood="fine")

@app.get("/api/pizza/orders/{player_uuid}")
async def get_pizza_orders(player_uuid: str, token: str):
    if token != player_uuid: # rudimentary auth
        raise HTTPException(status_code=401, detail="Unauthorized")
    path = os.path.join(MEMORY_DIR, f"pizza_{player_uuid}.json")
    if os.path.exists(path):
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    return []

@app.get("/pizza-tracker")
async def pizza_tracker_redirect(token: str):
    # Redirect to the dashboard URL
    return RedirectResponse(url=f"http://localhost:5173/pizza?token={token}")


HOTEL_TOOLS = [
    {
        "type": "function",
        "function": {
            "name": "rent_property",
            "description": "Rents a specific property room to the player.",
            "parameters": {"type": "object", "properties": {"property_id": {"type": "string"}}, "required": ["property_id"]}
        }
    },
    {
        "type": "function",
        "function": {
            "name": "checkout_property",
            "description": "Checks the player out of a specific room, calculating and billing their stay.",
            "parameters": {"type": "object", "properties": {"property_id": {"type": "string"}}, "required": ["property_id"]}
        }
    },
    {
        "type": "function",
        "function": {
            "name": "pay_debt",
            "description": "Accepts a debt payment from the player.",
            "parameters": {"type": "object", "properties": {"amount": {"type": "integer"}}, "required": ["amount"]}
        }
    }
]

EMPLOYMENT_TOOLS = [
    {
        "type": "function",
        "function": {
            "name": "assign_task",
            "description": "Assigns a crafting or delivery task to the player.",
            "parameters": {
                "type": "object", 
                "properties": {
                    "item_id": {"type": "string", "description": "Resource location of the item to craft/deliver e.g. farmersdelight:pizza"},
                    "quantity": {"type": "integer", "description": "How many items required"},
                    "reward_per_item_cents": {"type": "integer", "description": "Cents paid per item e.g. 1000 for $10.00"}
                },
                "required": ["item_id", "quantity", "reward_per_item_cents"]
            }
        }
    },
    {
        "type": "function",
        "function": {
            "name": "process_payroll",
            "description": "Processes payroll for the player, paying them for completed tasks.",
            "parameters": {"type": "object", "properties": {}}
        }
    }
]

@app.post("/chat", response_model=ChatResponse)
async def chat_endpoint(request: ChatRequest, background_tasks: BackgroundTasks, x_api_key: str = Header(None)):
    if x_api_key != SERVICE_API_KEY:
        raise HTTPException(status_code=401, detail="Invalid API Key")
        
    long_term_summary = load_summary(request.npc_uuid, request.player_uuid)
    world_memory = load_world_memory(request.npc_uuid)
    
    enhanced_prompt = request.system_prompt
    if request.npc_persona:
        enhanced_prompt = request.npc_persona + "\n\n" + enhanced_prompt
    if long_term_summary:
        enhanced_prompt += f"\n\nYOUR LONG-TERM MEMORY OF THIS PLAYER:\n{long_term_summary}"
    if world_memory:
        enhanced_prompt += f"\n\nYOUR MEMORY OF THE WORLD AND RECENT EVENTS:\n{world_memory}"

    messages = [{"role": "system", "content": enhanced_prompt}]
    
    for msg in request.history:
        role = "assistant" if msg.role == "assistant" else "user"
        messages.append({"role": role, "content": msg.content})
        
    messages.append({"role": "user", "content": request.message})

    tools_to_use = []
    if request.npc_role and "receptionist" in request.npc_role.lower():
        tools_to_use.extend(HOTEL_TOOLS)
    if request.npc_role and "manager" in request.npc_role.lower():
        tools_to_use.extend(EMPLOYMENT_TOOLS)

    try:
        completion_kwargs = {
            "model": "gpt-4o-mini",
            "messages": messages,
            "max_tokens": 150,
            "temperature": 0.7
        }
        if tools_to_use:
            completion_kwargs["tools"] = tools_to_use

        response = await client.chat.completions.create(**completion_kwargs)
        
        reply_message = response.choices[0].message
        reply_text = reply_message.content if reply_message.content else ""
        
        action = None
        action_target = None
        action_amount = None
        action_quantity = None
        
        if reply_message.tool_calls:
            tool_call = reply_message.tool_calls[0]
            action = tool_call.function.name
            args = json.loads(tool_call.function.arguments)
            if action in ["rent_property", "checkout_property"]:
                action_target = args.get("property_id")
            elif action == "pay_debt":
                action_amount = args.get("amount")
            elif action == "assign_task":
                action_target = args.get("item_id")
                action_quantity = args.get("quantity", 1)
                action_amount = args.get("reward_per_item_cents", 1000)
            elif action == "process_payroll":
                pass # No args needed
                
            if not reply_text:
                if action == "rent_property": reply_text = f"*hands over the keys to {action_target}*"
                elif action == "checkout_property": reply_text = f"*calculates your bill for {action_target} and processes checkout*"
                elif action == "pay_debt": reply_text = f"*processes your payment of ${action_amount/100:.2f} towards your debt*"
                elif action == "assign_task": reply_text = f"*writes down a task for {action_quantity}x {action_target}*"
                elif action == "process_payroll": reply_text = f"*checks the ledger and hands you your pay*"
        
        clear_buffer = False
        if len(request.history) >= 8: 
            background_tasks.add_task(
                summarize_background, 
                request.npc_uuid, 
                request.player_uuid, 
                long_term_summary, 
                request.history, 
                request.message, 
                reply_text
            )
            clear_buffer = True

        return ChatResponse(
            reply=reply_text, 
            clear_buffer=clear_buffer,
            action=action,
            action_target=action_target,
            action_amount=action_amount,
            action_quantity=action_quantity
        )
        
    except Exception as e:
        print(f"Error calling OpenAI: {e}")
        raise HTTPException(status_code=500, detail="Internal Server Error from AI provider")

if __name__ == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)
