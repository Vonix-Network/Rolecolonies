import UserNav from "@/components/UserNav";
import { cookies } from "next/headers";

export default async function UserLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const cookieStore = await cookies();
  const token = cookieStore.get('roleplay_token')?.value;
  
  let userName = "Citizen";
  if (token) {
    try {
      const decoded = JSON.parse(Buffer.from(token, 'base64').toString('utf-8'));
      if (decoded.name) userName = decoded.name;
    } catch(e) {}
  }

  return (
    <div className="min-h-screen flex flex-col relative bg-[#09090b]">
      <UserNav userName={userName} />
      {/* Main Content Area */}
      <main className="flex-1 w-full max-w-5xl mx-auto px-6 py-10 relative z-10">
        {children}
      </main>
    </div>
  );
}
