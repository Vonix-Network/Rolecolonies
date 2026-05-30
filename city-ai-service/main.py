from fastapi import FastAPI, Header, HTTPException, Depends, BackgroundTasks
from pydantic import BaseModel
from typing import List, Optional
import os
import json
import uvicorn
from openai import AsyncOpenAI
from dotenv import load_dotenv

load_dotenv()

app = FastAPI(title="City Roleplay AI Service")

# Setup OpenAI client (using standard env var OPENAI_API_KEY)
client = AsyncOpenAI()

# Simple static API key for the Minecraft server to authenticate with us
SERVICE_API_KEY = os.getenv("SERVICE_API_KEY", "dev-secret-key")

MEMORY_DIR = "memory"
os.makedirs(MEMORY_DIR, exist_ok=True)

def verify_api_key(x_api_key: str = Header(...)):
    if x_api_key != SERVICE_API_KEY:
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

class ChatResponse(BaseModel):
    reply: str
    clear_buffer: bool = False
    action: Optional[str] = None
    action_target: Optional[str] = None
    action_amount: Optional[int] = None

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

async def summarize_background(npc_uuid: str, player_uuid: str, old_summary: str, history: List[ChatMessage], current_msg: str, current_reply: str):
    # Construct a prompt for the LLM to update its memory
    lines = []
    if old_summary:
        lines.append(f"CURRENT MEMORY SUMMARY:\n{old_summary}\n")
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
        print(f"Updated memory for {player_uuid} -> {npc_uuid}")
    except Exception as e:
        print(f"Failed to summarize memory: {e}")

@app.post("/chat", response_model=ChatResponse, dependencies=[Depends(verify_api_key)])
async def chat_endpoint(request: ChatRequest, background_tasks: BackgroundTasks):
    
    long_term_summary = load_summary(request.npc_uuid, request.player_uuid)
    
    enhanced_prompt = request.system_prompt
    if long_term_summary:
        enhanced_prompt += f"\n\nYOUR LONG-TERM MEMORY OF THIS PLAYER:\n{long_term_summary}"

    # Construct the message array for OpenAI
    messages = [{"role": "system", "content": enhanced_prompt}]
    
    # Add history
    for msg in request.history:
        role = "assistant" if msg.role == "assistant" else "user"
        messages.append({"role": role, "content": msg.content})
        
    # Add the current message
    messages.append({"role": "user", "content": request.message})

    # Define hotel tools
    HOTEL_TOOLS = [
        {
            "type": "function",
            "function": {
                "name": "rent_property",
                "description": "Rents a specific property room to the player.",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "property_id": {"type": "string", "description": "The ID of the property to rent."}
                    },
                    "required": ["property_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "checkout_property",
                "description": "Checks the player out of a specific room, calculating and billing their stay.",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "property_id": {"type": "string", "description": "The ID of the property to checkout from."}
                    },
                    "required": ["property_id"]
                }
            }
        },
        {
            "type": "function",
            "function": {
                "name": "pay_debt",
                "description": "Accepts a debt payment from the player.",
                "parameters": {
                    "type": "object",
                    "properties": {
                        "amount": {"type": "integer", "description": "The amount in cents (e.g. 500 for $5.00) to pay off."}
                    },
                    "required": ["amount"]
                }
            }
        }
    ]

    try:
        response = await client.chat.completions.create(
            model="gpt-4o-mini",
            messages=messages,
            tools=HOTEL_TOOLS,
            max_tokens=150,
            temperature=0.7
        )
        
        reply_message = response.choices[0].message
        reply_text = reply_message.content if reply_message.content else ""
        
        # Check for tool calls
        action = None
        action_target = None
        action_amount = None
        
        if reply_message.tool_calls:
            tool_call = reply_message.tool_calls[0]
            action = tool_call.function.name
            args = json.loads(tool_call.function.arguments)
            if action in ["rent_property", "checkout_property"]:
                action_target = args.get("property_id")
            elif action == "pay_debt":
                action_amount = args.get("amount")
                
            if not reply_text:
                if action == "rent_property": reply_text = f"*hands over the keys to {action_target}*"
                elif action == "checkout_property": reply_text = f"*calculates your bill for {action_target} and processes checkout*"
                elif action == "pay_debt": reply_text = f"*processes your payment of ${action_amount/100:.2f} towards your debt*"
        
        clear_buffer = False
        # If history gets too long, trigger a summary
        # 8 messages + 1 current + 1 reply = 10 messages (5 turns)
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
            action_amount=action_amount
        )
        
    except Exception as e:
        print(f"Error calling OpenAI: {e}")
        raise HTTPException(status_code=500, detail="Internal Server Error from AI provider")

if __name__ == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=True)
