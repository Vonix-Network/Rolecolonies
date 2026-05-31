"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { Landmark, Pizza, UserCircle, LogOut } from "lucide-react";

export default function UserNav({ userName }: { userName: string }) {
  const pathname = usePathname();
  const router = useRouter();

  const navItems = [
    { name: "My Dashboard", path: "/", icon: UserCircle },
    { name: "Saros Bank", path: "/bank", icon: Landmark },
    { name: "Pizza Tracker", path: "/pizza", icon: Pizza },
  ];

  const handleLogout = async () => {
    await fetch('/api/auth/logout', { method: 'POST' });
    router.push('/login');
    router.refresh();
  };

  return (
    <header className="border-b border-[#27272a] bg-black/40 backdrop-blur-md sticky top-0 z-50">
      <div className="max-w-5xl mx-auto px-6 h-16 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="w-8 h-8 rounded bg-emerald-600 flex items-center justify-center text-white font-bold uppercase">
            {userName ? userName.charAt(0) : 'V'}
          </div>
          <h1 className="text-lg font-semibold text-zinc-100 tracking-tight">Vonix City</h1>
        </div>
        
        <nav className="flex items-center gap-6">
          {navItems.map((item) => {
            const isActive = pathname === item.path || (item.path !== '/' && pathname.startsWith(item.path));
            const Icon = item.icon;
            return (
              <Link
                key={item.path}
                href={item.path}
                className={`flex items-center gap-2 text-sm font-medium transition-colors ${
                  isActive ? "text-zinc-100" : "text-zinc-400 hover:text-zinc-200"
                }`}
              >
                <Icon className="w-4 h-4" />
                {item.name}
              </Link>
            );
          })}
          <div className="w-px h-4 bg-zinc-800 mx-2"></div>
          <div className="flex items-center gap-4">
            <span className="text-sm font-medium text-emerald-400">{userName}</span>
            <button onClick={handleLogout} className="text-zinc-400 hover:text-red-400 transition-colors" title="Logout">
              <LogOut className="w-4 h-4" />
            </button>
          </div>
        </nav>
      </div>
    </header>
  );
}
