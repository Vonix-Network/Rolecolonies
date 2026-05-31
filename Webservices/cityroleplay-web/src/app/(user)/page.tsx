import { Landmark, Pizza, UserCircle, ArrowRight } from "lucide-react";
import Link from "next/link";

export default function UserDashboard() {
  return (
    <div className="space-y-8 animate-in fade-in duration-500">
      <header className="border-b border-[#27272a] pb-6">
        <h1 className="text-3xl font-semibold tracking-tight text-zinc-100 flex items-center gap-3">
          <UserCircle className="w-8 h-8 text-zinc-400" /> Welcome Citizen!
        </h1>
        <p className="text-zinc-400 mt-2">Access your personal city services and track active requests below.</p>
      </header>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        <Link href="/bank" className="group glass-panel p-8 hover:bg-zinc-800/50 transition-all border border-zinc-800 hover:border-zinc-700 block">
          <div className="flex items-start justify-between mb-4">
            <div className="p-3 bg-emerald-500/10 rounded-xl border border-emerald-500/20 text-emerald-500">
              <Landmark className="w-8 h-8" />
            </div>
            <ArrowRight className="w-5 h-5 text-zinc-600 group-hover:text-zinc-300 transition-colors transform group-hover:translate-x-1" />
          </div>
          <h2 className="text-xl font-semibold text-zinc-100 mb-2">Saros Bank Account</h2>
          <p className="text-zinc-400 text-sm leading-relaxed">
            View your current balance, review recent transactions, and manage your city finances securely.
          </p>
        </Link>

        <Link href="/pizza" className="group glass-panel p-8 hover:bg-zinc-800/50 transition-all border border-zinc-800 hover:border-zinc-700 block">
          <div className="flex items-start justify-between mb-4">
            <div className="p-3 bg-orange-500/10 rounded-xl border border-orange-500/20 text-orange-500">
              <Pizza className="w-8 h-8" />
            </div>
            <ArrowRight className="w-5 h-5 text-zinc-600 group-hover:text-zinc-300 transition-colors transform group-hover:translate-x-1" />
          </div>
          <h2 className="text-xl font-semibold text-zinc-100 mb-2">Pizza Tracker</h2>
          <p className="text-zinc-400 text-sm leading-relaxed">
            Track your recent pizza orders in real-time. See progress from kitchen to delivery.
          </p>
        </Link>
      </div>
    </div>
  );
}
