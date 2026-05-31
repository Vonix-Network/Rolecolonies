import { BrainCircuit } from 'lucide-react';

export default function NpcAiTuning() {
  return (
    <div className="space-y-6 animate-in fade-in duration-500">
      <header className="border-b border-[#27272a] pb-4">
        <h1 className="text-2xl font-semibold tracking-tight text-zinc-100 flex items-center gap-2">
          <BrainCircuit className="w-6 h-6" /> NPC AI Tuning
        </h1>
        <p className="text-zinc-400 text-sm mt-1">Configure global AI behavior, tools, and constraints.</p>
      </header>

      <div className="glass-panel p-12 text-center flex flex-col items-center justify-center">
        <BrainCircuit className="w-12 h-12 text-zinc-600 mb-4" />
        <h3 className="text-lg font-medium text-zinc-300">AI Tuning Module Placeholder</h3>
        <p className="text-zinc-500 text-sm mt-1 max-w-sm">This module will be expanded with advanced AI persona and prompt tuning in future updates.</p>
      </div>
    </div>
  );
}
