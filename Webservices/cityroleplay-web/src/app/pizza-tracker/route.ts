import { NextResponse } from 'next/server';

export async function GET(req: Request) {
  const url = new URL(req.url);
  const token = url.searchParams.get('token') || '';
  
  // Redirect to the internal pizza tracker page instead of the old localhost:5173
  const targetUrl = new URL(`/pizza?token=${token}`, req.url);
  return NextResponse.redirect(targetUrl);
}
