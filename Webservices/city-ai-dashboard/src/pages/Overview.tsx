function Overview() {
  const stats = [
    { label: 'Active NPCs', value: '42', icon: '🤖', color: 'from-blue-500 to-cyan-500' },
    { label: 'Properties', value: '18', icon: '🏢', color: 'from-purple-500 to-pink-500' },
    { label: 'Daily Sales', value: '$2,450', icon: '📈', color: 'from-emerald-500 to-teal-500' },
    { label: 'Pizza Orders', value: '12', icon: '🍕', color: 'from-orange-500 to-red-500' },
  ];

  return (
    <div className="space-y-8 animate-in fade-in slide-in-from-bottom-4 duration-700 relative z-20">
      <header className="flex justify-between items-end">
        <div>
          <h1 className="text-4xl font-extrabold tracking-tight text-white mb-2">City Overview</h1>
          <p className="text-slate-400 text-lg">Real-time status of your roleplay colony.</p>
        </div>
      </header>

      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
        {stats.map((stat, i) => (
          <div key={i} className="relative group">
            <div className={`absolute inset-0 bg-gradient-to-r ${stat.color} rounded-2xl blur opacity-20 group-hover:opacity-40 transition duration-500`}></div>
            <div className="relative glass-panel p-6 flex flex-col gap-4 overflow-hidden">
              <div className="flex justify-between items-center">
                <span className="text-4xl drop-shadow-lg">{stat.icon}</span>
                <span className={`w-3 h-3 rounded-full bg-gradient-to-r ${stat.color} shadow-[0_0_10px_currentColor] opacity-50`}></span>
              </div>
              <div>
                <div className="text-3xl font-bold text-white tracking-tight">{stat.value}</div>
                <div className="text-sm text-slate-400 font-medium mt-1">{stat.label}</div>
              </div>
            </div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        <div className="glass-panel p-6">
          <h2 className="text-xl font-bold text-white mb-4 flex items-center gap-2">
            <span className="text-blue-400">⚡</span> Recent AI Conversations
          </h2>
          <div className="space-y-4">
            {[1, 2, 3].map((i) => (
              <div key={i} className="p-4 rounded-xl bg-slate-800/30 border border-slate-700/50 hover:bg-slate-800/50 transition-colors">
                <div className="flex justify-between items-start mb-2">
                  <span className="font-semibold text-slate-200">Bob The Builder</span>
                  <span className="text-xs text-slate-500">2 mins ago</span>
                </div>
                <p className="text-sm text-slate-400">"I'll get to work on that delivery right away!"</p>
              </div>
            ))}
          </div>
        </div>

        <div className="glass-panel p-6">
          <h2 className="text-xl font-bold text-white mb-4 flex items-center gap-2">
            <span className="text-emerald-400">📍</span> Active NPC Schedules
          </h2>
          <div className="space-y-4">
            {[
              { name: 'Alice', status: 'At Work', store: 'Pizza Palace' },
              { name: 'Charlie', status: 'Commuting', store: 'Downtown Mall' },
              { name: 'Eve', status: 'Wandering', store: '-' }
            ].map((npc, i) => (
              <div key={i} className="flex items-center justify-between p-3 rounded-xl hover:bg-slate-800/30 transition-colors">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-full bg-slate-800 flex items-center justify-center text-slate-300 font-bold border border-slate-700">
                    {npc.name[0]}
                  </div>
                  <div>
                    <div className="font-medium text-slate-200">{npc.name}</div>
                    <div className="text-xs text-slate-500">{npc.store}</div>
                  </div>
                </div>
                <span className={`px-3 py-1 rounded-full text-xs font-medium border ${
                  npc.status === 'At Work' ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20' :
                  npc.status === 'Commuting' ? 'bg-blue-500/10 text-blue-400 border-blue-500/20' :
                  'bg-slate-500/10 text-slate-400 border-slate-500/20'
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

export default Overview;
