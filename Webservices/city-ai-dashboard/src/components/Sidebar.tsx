import { NavLink } from 'react-router-dom';

function Sidebar() {
  const links = [
    { name: 'Overview', path: '/', icon: '📊' },
    { name: 'City Shops', path: '/shops', icon: '🏪' },
    { name: 'Real Estate', path: '/realestate', icon: '🏢' },
    { name: 'Employees', path: '/employees', icon: '👥' },
    { name: 'NPC AI Tuning', path: '/npc-ai', icon: '🧠' },
    { name: 'Pizza Tracker', path: '/pizza', icon: '🍕' },
  ];

  return (
    <aside className="w-64 bg-slate-900/50 backdrop-blur-xl border-r border-slate-800/50 flex flex-col shadow-2xl relative z-20">
      <div className="p-6 border-b border-slate-800/50 flex items-center gap-3">
        <div className="w-8 h-8 rounded-lg bg-gradient-to-br from-blue-500 to-indigo-600 flex items-center justify-center text-white font-bold shadow-lg shadow-blue-500/20">
          C
        </div>
        <h1 className="text-xl font-bold bg-clip-text text-transparent bg-gradient-to-r from-white to-slate-400">
          City Admin
        </h1>
      </div>
      
      <nav className="flex-1 p-4 space-y-1 overflow-y-auto">
        {links.map((link) => (
          <NavLink
            key={link.path}
            to={link.path}
            className={({ isActive }) =>
              `flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-300 ${
                isActive
                  ? 'bg-blue-500/10 text-blue-400 shadow-[inset_0_0_20px_rgba(59,130,246,0.1)] border border-blue-500/20'
                  : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/50'
              }`
            }
          >
            <span className="text-xl drop-shadow-md">{link.icon}</span>
            <span className="font-medium tracking-wide">{link.name}</span>
          </NavLink>
        ))}
      </nav>
      
      <div className="p-4 border-t border-slate-800/50">
        <div className="px-4 py-3 rounded-xl bg-slate-800/30 flex items-center gap-3 text-sm text-slate-400">
          <div className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse shadow-[0_0_10px_rgba(16,185,129,0.8)]"></div>
          Server Online
        </div>
      </div>
    </aside>
  );
}

export default Sidebar;
