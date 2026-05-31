"use client";

import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { LayoutDashboard, Store, Building2, Users, BrainCircuit, Pizza } from 'lucide-react';

export default function Sidebar() {
  const pathname = usePathname();
  
  const links = [
    { name: 'Overview', path: '/admin', icon: LayoutDashboard },
    { name: 'City Shops', path: '/admin/shops', icon: Store },
    { name: 'Real Estate', path: '/admin/realestate', icon: Building2 },
    { name: 'Employees', path: '/admin/employees', icon: Users },
    { name: 'NPC AI Tuning', path: '/admin/npc-ai', icon: BrainCircuit },
  ];

  return (
    <aside className="w-64 bg-[#09090b] border-r border-[#27272a] flex flex-col h-full">
      <div className="p-6 border-b border-[#27272a] flex items-center gap-3">
        <div className="w-8 h-8 rounded-md bg-zinc-800 border border-zinc-700 flex items-center justify-center text-zinc-100 font-bold shadow-sm">
          V
        </div>
        <h1 className="text-lg font-semibold text-zinc-100 tracking-tight">
          Vonix Admin
        </h1>
      </div>
      
      <nav className="flex-1 p-4 space-y-2 overflow-y-auto">
        {links.map((link) => {
          const isActive = pathname === link.path || (link.path !== '/' && pathname.startsWith(link.path));
          const Icon = link.icon;
          return (
            <Link
              key={link.path}
              href={link.path}
              className={`flex items-center gap-3 px-3 py-2 rounded-md transition-colors text-sm font-medium ${
                isActive
                  ? 'bg-zinc-800 text-zinc-100'
                  : 'text-zinc-400 hover:text-zinc-100 hover:bg-zinc-800/50'
              }`}
            >
              <Icon className="w-4 h-4" />
              {link.name}
            </Link>
          );
        })}
      </nav>
      
      <div className="p-4 border-t border-[#27272a]">
        <div className="px-3 py-2 rounded-md bg-zinc-800/50 flex items-center gap-2 text-xs font-medium text-zinc-400">
          <div className="w-2 h-2 rounded-full bg-emerald-500"></div>
          Service Online
        </div>
      </div>
    </aside>
  );
}
