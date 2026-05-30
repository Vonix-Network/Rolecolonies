import React from 'react';
import { LayoutDashboard, Store, Home, Bot, Settings, Users, Activity } from 'lucide-react';

function App() {
  return (
    <div className="min-h-screen flex bg-dark-900 text-slate-200">
      {/* Sidebar Navigation */}
      <aside className="w-64 border-r border-dark-700/50 bg-dark-800/30 flex flex-col">
        <div className="p-6">
          <h1 className="text-2xl font-bold bg-gradient-to-r from-primary to-accent bg-clip-text text-transparent">
            City Roleplay
          </h1>
          <p className="text-sm text-slate-400 mt-1">Admin Dashboard v1.0</p>
        </div>
        
        <nav className="flex-1 px-4 space-y-2 mt-4">
          <div className="nav-item active animate-fade-in">
            <LayoutDashboard size={20} />
            <span>Overview</span>
          </div>
          <div className="nav-item animate-fade-in" style={{animationDelay: '50ms'}}>
            <Store size={20} />
            <span>City Shops</span>
          </div>
          <div className="nav-item animate-fade-in" style={{animationDelay: '100ms'}}>
            <Home size={20} />
            <span>Real Estate</span>
          </div>
          <div className="nav-item animate-fade-in" style={{animationDelay: '150ms'}}>
            <Bot size={20} />
            <span>NPC AI Tuning</span>
          </div>
          <div className="nav-item animate-fade-in" style={{animationDelay: '200ms'}}>
            <Users size={20} />
            <span>Employees</span>
          </div>
        </nav>
        
        <div className="p-4 mt-auto">
          <div className="nav-item">
            <Settings size={20} />
            <span>Settings</span>
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <main className="flex-1 p-8 overflow-y-auto">
        <header className="flex justify-between items-center mb-8 animate-slide-up">
          <div>
            <h2 className="text-3xl font-semibold text-white">Welcome back, Admin</h2>
            <p className="text-slate-400 mt-1">Here is the latest status of your city.</p>
          </div>
          <button className="btn-primary flex items-center gap-2">
            <Activity size={18} />
            <span>Live Server Status</span>
          </button>
        </header>

        {/* Stat Cards */}
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
          <StatCard 
            title="Active NPCs" 
            value="42" 
            trend="+3 this week" 
            icon={<Bot className="text-primary" size={24} />} 
            delay="100ms"
          />
          <StatCard 
            title="Rented Properties" 
            value="18/24" 
            trend="75% occupancy" 
            icon={<Home className="text-accent" size={24} />} 
            delay="200ms"
          />
          <StatCard 
            title="Daily Shop Sales" 
            value="$14,250" 
            trend="+12% vs yesterday" 
            icon={<Store className="text-green-400" size={24} />} 
            delay="300ms"
          />
        </div>

        {/* Main Panels */}
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <div className="glass-panel p-6 animate-slide-up" style={{animationDelay: '400ms'}}>
            <div className="flex justify-between items-center mb-6">
              <h3 className="text-xl font-medium text-white">Recent AI Conversations</h3>
              <button className="text-primary hover:text-primary-hover text-sm">View all</button>
            </div>
            <div className="space-y-4">
              <LogEntry time="2 mins ago" npc="Chef Luigi" player="Pargon" preview="Asking about the soup of the day..." />
              <LogEntry time="15 mins ago" npc="Banker Bob" player="Saro" preview="Trying to take out a loan for a car." />
              <LogEntry time="1 hour ago" npc="Landlord" player="Steve" preview="Complaining about the rent prices." />
            </div>
          </div>

          <div className="glass-panel p-6 animate-slide-up" style={{animationDelay: '500ms'}}>
            <div className="flex justify-between items-center mb-6">
              <h3 className="text-xl font-medium text-white">Properties Awaiting Rent</h3>
              <button className="text-primary hover:text-primary-hover text-sm">View map</button>
            </div>
            <div className="space-y-4">
              <PropertyRow name="Downtown Apt 3B" tenant="Steve" status="Grace Period" due="$450.00" />
              <PropertyRow name="Market Stall 4" tenant="Pargon" status="Due Tomorrow" due="$125.00" />
              <PropertyRow name="Luxury Villa" tenant="Vacant" status="Available" due="$2,500.00" />
            </div>
          </div>
        </div>
      </main>
    </div>
  );
}

// Sub-components for cleaner code
function StatCard({ title, value, trend, icon, delay }: any) {
  return (
    <div className="glass-panel p-6 flex items-start justify-between animate-slide-up" style={{animationDelay: delay}}>
      <div>
        <p className="text-slate-400 text-sm font-medium">{title}</p>
        <h4 className="text-3xl font-bold text-white mt-2">{value}</h4>
        <p className="text-slate-500 text-sm mt-2">{trend}</p>
      </div>
      <div className="p-3 bg-dark-700/50 rounded-lg">{icon}</div>
    </div>
  );
}

function LogEntry({ time, npc, player, preview }: any) {
  return (
    <div className="p-3 bg-dark-700/30 rounded-lg border border-dark-700/50 flex flex-col gap-1 hover:bg-dark-700/50 transition-colors cursor-pointer">
      <div className="flex justify-between">
        <span className="text-white font-medium text-sm">{npc} ↔ {player}</span>
        <span className="text-slate-500 text-xs">{time}</span>
      </div>
      <p className="text-slate-400 text-sm truncate">{preview}</p>
    </div>
  );
}

function PropertyRow({ name, tenant, status, due }: any) {
  const statusColor = status === 'Available' ? 'text-green-400' : status === 'Grace Period' ? 'text-red-400' : 'text-yellow-400';
  return (
    <div className="flex items-center justify-between p-3 border-b border-dark-700/50 last:border-0 hover:bg-dark-700/30 rounded-lg transition-colors cursor-pointer">
      <div>
        <p className="text-white font-medium text-sm">{name}</p>
        <p className="text-slate-400 text-xs mt-1">Tenant: {tenant}</p>
      </div>
      <div className="text-right">
        <p className="text-white font-medium">{due}</p>
        <p className={`text-xs mt-1 ${statusColor}`}>{status}</p>
      </div>
    </div>
  );
}

export default App;
