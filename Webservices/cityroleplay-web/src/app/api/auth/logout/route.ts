import { NextResponse } from 'next/server';

export async function POST() {
  const response = NextResponse.json({ success: true });
  
  response.cookies.set({
    name: 'roleplay_token',
    value: '',
    httpOnly: false,
    path: '/',
    expires: new Date(0), // Expire immediately
  });

  return response;
}
