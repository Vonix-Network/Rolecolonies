import { Building2 } from 'lucide-react';

export default function RealEstate() {
  return (
    <div className="space-y-6 animate-in fade-in duration-500">
      <header className="border-b border-[#27272a] pb-4">
        <h1 className="text-2xl font-semibold tracking-tight text-zinc-100 flex items-center gap-2">
          <Building2 className="w-6 h-6" /> Real Estate
        </h1>
        <p className="text-zinc-400 text-sm mt-1">Manage properties, tenants, and rental income.</p>
      </header>

      <div className="glass-panel p-12 text-center flex flex-col items-center justify-center">
        <Building2 className="w-12 h-12 text-zinc-600 mb-4" />
        <h3 className="text-lg font-medium text-zinc-300">Real Estate Module Placeholder</h3>
        <p className="text-zinc-500 text-sm mt-1 max-w-sm">This module will be expanded with full property management capabilities in future updates.</p>
      </div>
    </div>
  );
}
