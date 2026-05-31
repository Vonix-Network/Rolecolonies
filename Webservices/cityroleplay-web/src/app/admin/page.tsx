import { Bot, Building, TrendingUp, Pizza, Activity, Clock } from 'lucide-react';

export default function Overview() {
  const stats = [
    { label: 'Active NPCs', value: '42', icon: Bot, trend: '+4 this week' },
    { label: 'Properties', value: '18', icon: Building, trend: '2 available' },
    { label: 'Daily Revenue', value: '$2,450', icon: TrendingUp, trend: '+12.5% vs yesterday' },
    { label: 'Pizza Orders', value: '12', icon: Pizza, trend: '4 in queue' },
  ];

  const recentConversations = [
    { name: 'Bob The Builder', time: '2 mins ago', excerpt: "I'll get to work on that delivery right away!" },
    { name: 'Alice (Receptionist)', time: '15 mins ago', excerpt: "Here are your keys to Room 204. Enjoy your stay." },
    { name: 'Charlie', time: '1 hour ago', excerpt: "Do you have any jobs available?" },
  ];

  const activeSchedules = [
    { name: 'Alice', status: 'At Work', location: 'Pizza Palace' },
    { name: 'Charlie', status: 'Commuting', location: 'Downtown Mall' },
    { name: 'Eve', status: 'Wandering', location: 'Residential District' }
  ];

  return (
    <div className="space-y-8 animate-in fade-in duration-500">
      <header className="flex justify-between items-end pb-4 border-b border-[#27272a]">
        <div>
          <h1 className="text-3xl font-semibold tracking-tight text-zinc-100 mb-1">City Overview</h1>
          <p className="text-zinc-400 text-sm">Real-time status and metrics of your roleplay colony.</p>
        </div>
      </header>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        {stats.map((stat, i) => {
          const Icon = stat.icon;
          return (
            <div key={i} className="glass-panel p-5 flex flex-col gap-3">
              <div className="flex justify-between items-start">
                <div className="p-2 bg-zinc-800/50 rounded-md border border-zinc-700/50 text-zinc-400">
                  <Icon className="w-5 h-5" />
                </div>
              </div>
              <div>
                <div className="text-2xl font-semibold text-zinc-100 tracking-tight">{stat.value}</div>
                <div className="text-sm text-zinc-400 font-medium mt-1">{stat.label}</div>
                <div className="text-xs text-zinc-500 mt-2 font-medium">{stat.trend}</div>
              </div>
            </div>
          );
        })}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="glass-panel p-6">
          <h2 className="text-lg font-semibold text-zinc-100 mb-4 flex items-center gap-2 border-b border-zinc-800 pb-3">
            <Activity className="w-4 h-4 text-zinc-400" /> Recent AI Conversations
          </h2>
          <div className="space-y-3 pt-2">
            {recentConversations.map((conv, i) => (
              <div key={i} className="p-4 rounded-md bg-zinc-800/30 border border-zinc-800 hover:bg-zinc-800/50 transition-colors">
                <div className="flex justify-between items-start mb-2">
                  <span className="font-medium text-zinc-200 text-sm">{conv.name}</span>
                  <span className="text-xs text-zinc-500 flex items-center gap-1">
                    <Clock className="w-3 h-3" /> {conv.time}
                  </span>
                </div>
                <p className="text-sm text-zinc-400 italic">"{conv.excerpt}"</p>
              </div>
            ))}
          </div>
        </div>

        <div className="glass-panel p-6">
          <h2 className="text-lg font-semibold text-zinc-100 mb-4 flex items-center gap-2 border-b border-zinc-800 pb-3">
            <Clock className="w-4 h-4 text-zinc-400" /> Active NPC Schedules
          </h2>
          <div className="space-y-2 pt-2">
            {activeSchedules.map((npc, i) => (
              <div key={i} className="flex items-center justify-between p-3 rounded-md border border-transparent hover:border-zinc-800 hover:bg-zinc-800/30 transition-colors">
                <div className="flex items-center gap-3">
                  <div className="w-9 h-9 rounded-full bg-zinc-800 flex items-center justify-center text-zinc-300 font-medium text-sm border border-zinc-700">
                    {npc.name[0]}
                  </div>
                  <div>
                    <div className="font-medium text-zinc-200 text-sm">{npc.name}</div>
                    <div className="text-xs text-zinc-500">{npc.location}</div>
                  </div>
                </div>
                <span className={`px-2.5 py-1 rounded-md text-xs font-medium border ${
                  npc.status === 'At Work' ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20' :
                  npc.status === 'Commuting' ? 'bg-blue-500/10 text-blue-400 border-blue-500/20' :
                  'bg-zinc-500/10 text-zinc-400 border-zinc-500/20'
                }`}>
                  {npc.status}
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
