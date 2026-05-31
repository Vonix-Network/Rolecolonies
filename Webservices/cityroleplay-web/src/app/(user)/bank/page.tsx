import { Landmark, ArrowUpRight, ArrowDownLeft, ShieldCheck } from "lucide-react";

export default function BankAccount() {
  // Placeholder data for the bank account UI
  const balance = 12450; // $124.50
  const recentTransactions = [
    { id: "TX-9921", date: "Today, 14:30", description: "Pizza Palace Order", amount: -1250, type: "debit" },
    { id: "TX-9920", date: "Yesterday, 09:00", description: "Payroll Deposit (Downtown Mall)", amount: 45000, type: "credit" },
    { id: "TX-9919", date: "Yesterday, 08:15", description: "Hotel Rent (Room 204)", amount: -5000, type: "debit" },
  ];

  return (
    <div className="space-y-8 animate-in fade-in duration-500">
      <header className="border-b border-[#27272a] pb-6 flex justify-between items-end">
        <div>
          <h1 className="text-3xl font-semibold tracking-tight text-zinc-100 flex items-center gap-3 mb-1">
            <Landmark className="w-8 h-8" /> Saros Bank
          </h1>
          <p className="text-zinc-400 flex items-center gap-2 text-sm">
            <ShieldCheck className="w-4 h-4 text-emerald-500" /> Secure Financial Dashboard
          </p>
        </div>
      </header>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="md:col-span-1">
          <div className="glass-panel p-6 relative overflow-hidden h-full">
            <div className="absolute top-0 right-0 w-32 h-32 bg-emerald-500/10 rounded-bl-full -z-10 blur-xl"></div>
            <h2 className="text-sm font-medium text-zinc-400 uppercase tracking-wider mb-2">Available Balance</h2>
            <div className="text-4xl font-semibold text-zinc-100 tracking-tight">
              ${(balance / 100).toFixed(2)}
            </div>
            <div className="mt-8 pt-6 border-t border-zinc-800/50">
              <p className="text-xs text-zinc-500">
                Balances are synced with your in-game Saros wallet automatically.
              </p>
            </div>
          </div>
        </div>

        <div className="md:col-span-2 glass-panel p-6">
          <h2 className="text-lg font-semibold text-zinc-100 mb-6 border-b border-zinc-800/50 pb-3">Recent Transactions</h2>
          
          <div className="space-y-1">
            {recentTransactions.map((tx) => (
              <div key={tx.id} className="flex items-center justify-between p-3 rounded-lg hover:bg-zinc-800/30 transition-colors">
                <div className="flex items-center gap-4">
                  <div className={`p-2 rounded-full ${tx.type === 'credit' ? 'bg-emerald-500/10 text-emerald-500' : 'bg-red-500/10 text-red-500'}`}>
                    {tx.type === 'credit' ? <ArrowDownLeft className="w-4 h-4" /> : <ArrowUpRight className="w-4 h-4" />}
                  </div>
                  <div>
                    <div className="font-medium text-zinc-200">{tx.description}</div>
                    <div className="text-xs text-zinc-500">{tx.date} • {tx.id}</div>
                  </div>
                </div>
                <div className={`font-medium ${tx.type === 'credit' ? 'text-emerald-400' : 'text-zinc-100'}`}>
                  {tx.type === 'credit' ? '+' : '-'}${(Math.abs(tx.amount) / 100).toFixed(2)}
                </div>
              </div>
            ))}
          </div>
          
          <div className="mt-6 text-center">
            <button className="text-sm text-zinc-400 hover:text-zinc-200 transition-colors font-medium">
              View All History
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
