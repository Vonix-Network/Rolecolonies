import { NextResponse } from 'next/server';
import fs from 'fs';
import path from 'path';

const AUTH_FILE = path.join(process.cwd(), 'memory', 'auth.json');

// Ensure the memory file exists
function ensureAuthFile() {
  const dir = path.dirname(AUTH_FILE);
  if (!fs.existsSync(dir)) {
    fs.mkdirSync(dir, { recursive: true });
  }
  if (!fs.existsSync(AUTH_FILE)) {
    fs.writeFileSync(AUTH_FILE, JSON.stringify({}), 'utf-8');
  }
}

export async function POST(request: Request) {
  try {
    const { pin, player_uuid, player_name } = await request.json();

    if (!pin || !player_uuid || !player_name) {
      return NextResponse.json({ error: 'Missing required fields' }, { status: 400 });
    }

    ensureAuthFile();
    const authData = JSON.parse(fs.readFileSync(AUTH_FILE, 'utf-8'));

    // Store PIN in memory, expires in 15 minutes
    authData[pin] = {
      player_uuid,
      player_name,
      expiresAt: Date.now() + 15 * 60 * 1000,
    };

    // Cleanup expired PINs
    const now = Date.now();
    for (const key of Object.keys(authData)) {
      if (authData[key].expiresAt < now) {
        delete authData[key];
      }
    }

    fs.writeFileSync(AUTH_FILE, JSON.stringify(authData, null, 2), 'utf-8');

    return NextResponse.json({ success: true });
  } catch (error) {
    console.error('Error linking auth pin:', error);
    return NextResponse.json({ error: 'Internal server error' }, { status: 500 });
  }
}
