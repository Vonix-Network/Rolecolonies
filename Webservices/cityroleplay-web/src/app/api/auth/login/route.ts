import { NextResponse } from 'next/server';
import fs from 'fs';
import path from 'path';

const AUTH_FILE = path.join(process.cwd(), 'memory', 'auth.json');

export async function POST(request: Request) {
  try {
    const { pin } = await request.json();

    if (!pin) {
      return NextResponse.json({ error: 'PIN is required' }, { status: 400 });
    }

    if (!fs.existsSync(AUTH_FILE)) {
      return NextResponse.json({ error: 'Invalid PIN' }, { status: 401 });
    }

    const authData = JSON.parse(fs.readFileSync(AUTH_FILE, 'utf-8'));
    const session = authData[pin];

    if (!session || session.expiresAt < Date.now()) {
      return NextResponse.json({ error: 'Invalid or expired PIN' }, { status: 401 });
    }

    // PIN is valid, remove it (one-time use)
    delete authData[pin];
    fs.writeFileSync(AUTH_FILE, JSON.stringify(authData, null, 2), 'utf-8');

    // Create response and set cookie
    const response = NextResponse.json({ 
      success: true, 
      user: { uuid: session.player_uuid, name: session.player_name } 
    });

    // We store user data in cookie simply as base64 for the frontend to read, and for middleware
    const cookieData = Buffer.from(JSON.stringify({ uuid: session.player_uuid, name: session.player_name })).toString('base64');
    
    response.cookies.set({
      name: 'roleplay_token',
      value: cookieData,
      httpOnly: false, // False so client can read their own name
      path: '/',
      secure: process.env.NODE_ENV === 'production',
      maxAge: 60 * 60 * 24 * 30, // 30 days
    });

    return response;
  } catch (error) {
    console.error('Error logging in:', error);
    return NextResponse.json({ error: 'Internal server error' }, { status: 500 });
  }
}
