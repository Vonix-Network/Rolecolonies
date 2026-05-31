"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { KeyRound, Server, Terminal, Loader2 } from "lucide-react";

export default function LoginPage() {
  const [pin, setPin] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const router = useRouter();

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    
    if (pin.length !== 6) {
      setError("PIN must be exactly 6 characters.");
      return;
    }

    setLoading(true);
    try {
      const res = await fetch("/api/auth/login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ pin: pin.toUpperCase() }),
      });

      const data = await res.json();

      if (!res.ok) {
        setError(data.error || "Failed to login. Ensure your PIN is correct and hasn't expired.");
      } else {
        // Success! Redirect to dashboard
        router.push("/");
        router.refresh();
      }
    } catch (err) {
      setError("An unexpected error occurred.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-[#09090b] text-foreground p-4 relative overflow-hidden">
      {/* Background glow effects */}
      <div className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[600px] h-[600px] bg-emerald-500/5 rounded-full blur-[100px] -z-10"></div>
      
      <div className="max-w-md w-full glass-panel p-8 relative z-10 border border-zinc-800/50">
        <div className="text-center mb-8">
          <div className="w-16 h-16 bg-emerald-500/10 rounded-2xl mx-auto flex items-center justify-center border border-emerald-500/20 mb-4 shadow-[0_0_30px_rgba(16,185,129,0.1)]">
            <KeyRound className="w-8 h-8 text-emerald-500" />
          </div>
          <h1 className="text-2xl font-bold text-zinc-100 tracking-tight">City Authentication</h1>
          <p className="text-sm text-zinc-400 mt-2">Link your Minecraft account to access the dashboard.</p>
        </div>

        <div className="bg-black/40 border border-zinc-800 rounded-lg p-4 mb-8">
          <h2 className="text-xs font-semibold text-zinc-500 uppercase tracking-wider mb-2 flex items-center gap-2">
            <Terminal className="w-4 h-4" /> Instructions
          </h2>
          <p className="text-sm text-zinc-300 leading-relaxed">
            Log into the Minecraft server and type <code className="bg-zinc-800 px-1.5 py-0.5 rounded text-emerald-400">/roleplaylogin</code>. 
            The server will provide you with a 6-character secure PIN. Enter it below to continue.
          </p>
        </div>

        <form onSubmit={handleLogin} className="space-y-4">
          <div>
            <label htmlFor="pin" className="block text-xs font-medium text-zinc-400 mb-1">SECURE PIN</label>
            <input
              id="pin"
              type="text"
              maxLength={6}
              value={pin}
              onChange={(e) => setPin(e.target.value.toUpperCase())}
              placeholder="XXXXXX"
              className="w-full bg-zinc-900/50 border border-zinc-800 focus:border-emerald-500 focus:ring-1 focus:ring-emerald-500 rounded-lg px-4 py-3 text-center text-2xl font-mono tracking-[0.25em] text-zinc-100 placeholder:text-zinc-700 transition-all outline-none"
              autoComplete="off"
            />
          </div>

          {error && (
            <div className="text-red-400 text-sm text-center bg-red-400/10 py-2 rounded-lg border border-red-400/20">
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={loading || pin.length !== 6}
            className="w-full bg-zinc-100 text-zinc-900 font-semibold py-3 rounded-lg hover:bg-white transition-colors disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
          >
            {loading ? <Loader2 className="w-5 h-5 animate-spin" /> : 'Authenticate'}
          </button>
        </form>

        <div className="mt-8 text-center text-xs text-zinc-600 flex items-center justify-center gap-2">
          <Server className="w-3 h-3" />
          Connected to Vonix City Network
        </div>
      </div>
    </div>
  );
}
