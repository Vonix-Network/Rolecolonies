import { NextResponse } from 'next/server';
import fs from 'fs';
import path from 'path';

export async function GET(
  req: Request,
  { params }: { params: Promise<{ player_uuid: string }> }
) {
  try {
    const { player_uuid } = await params;
    
    // Parse token from searchParams
    const url = new URL(req.url);
    const token = url.searchParams.get('token');

    if (token !== player_uuid) {
      return NextResponse.json({ detail: 'Unauthorized' }, { status: 401 });
    }

    const memoryDir = path.join(process.cwd(), 'memory');
    const filePath = path.join(memoryDir, `pizza_${player_uuid}.json`);

    if (fs.existsSync(filePath)) {
      const data = fs.readFileSync(filePath, 'utf-8');
      return NextResponse.json(JSON.parse(data));
    }

    return NextResponse.json([]);
  } catch (error) {
    console.error("Failed to read pizza orders:", error);
    return NextResponse.json({ detail: "Internal Server Error" }, { status: 500 });
  }
}
