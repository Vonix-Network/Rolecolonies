"use client";

import { useState, useEffect, Suspense } from 'react';
import { useSearchParams } from 'next/navigation';
import { Pizza, PackageSearch, Loader2, Motorbike } from 'lucide-react';

function PizzaTrackerContent() {
  const searchParams = useSearchParams();
  const token = searchParams.get('token');
  const [orders, setOrders] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!token) {
      setLoading(false);
      return;
    }

    const fetchOrders = async () => {
      try {
        const res = await fetch(`/api/pizza/orders/${token}?token=${token}`);
        if (res.ok) {
          const data = await res.json();
          setOrders(data);
        }
      } catch (e) {
        console.error("Failed to fetch orders", e);
      } finally {
        setLoading(false);
      }
    };

    fetchOrders();
    const interval = setInterval(fetchOrders, 5000);
    return () => clearInterval(interval);
  }, [token]);

  if (!token) {
    return (
      <div className="flex flex-col items-center justify-center h-[60vh] text-center">
        <Pizza className="w-16 h-16 text-zinc-700 mb-6" />
        <h2 className="text-2xl font-semibold text-zinc-100 mb-2 tracking-tight">Active Deliveries</h2>
        <p className="text-zinc-400 max-w-md text-sm">
          Please use the <code className="bg-zinc-800/50 border border-zinc-700 px-1.5 py-0.5 rounded text-zinc-300">/pizzaaccount</code> command in-game to get your secure tracker link.
        </p>
      </div>
    );
  }

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'PENDING_CONFIRM': return 'text-amber-500 bg-amber-500/10 border-amber-500/20';
      case 'PREPARING': return 'text-orange-500 bg-orange-500/10 border-orange-500/20';
      case 'OUT_FOR_DELIVERY': return 'text-blue-500 bg-blue-500/10 border-blue-500/20';
      case 'DELIVERED': return 'text-emerald-500 bg-emerald-500/10 border-emerald-500/20';
      case 'CANCELLED': return 'text-red-500 bg-red-500/10 border-red-500/20';
      default: return 'text-zinc-400 bg-zinc-800/50 border-zinc-700';
    }
  };

  const getStatusProgress = (status: string) => {
    switch (status) {
      case 'PENDING_CONFIRM': return 10;
      case 'PREPARING': return 40;
      case 'OUT_FOR_DELIVERY': return 75;
      case 'DELIVERED': return 100;
      case 'CANCELLED': return 0;
      default: return 0;
    }
  };

  return (
    <div className="space-y-6 animate-in fade-in duration-500">
      <header className="border-b border-[#27272a] pb-4">
        <h1 className="text-2xl font-semibold tracking-tight text-zinc-100 flex items-center gap-2">
          <Pizza className="w-6 h-6" /> Live Pizza Tracker
        </h1>
        <p className="text-zinc-400 text-sm mt-1">Real-time status of your orders.</p>
      </header>

      {loading ? (
        <div className="flex justify-center p-12">
          <Loader2 className="w-8 h-8 text-zinc-500 animate-spin" />
        </div>
      ) : orders.length === 0 ? (
        <div className="glass-panel p-16 text-center flex flex-col items-center">
          <PackageSearch className="w-12 h-12 text-zinc-600 mb-4" />
          <h3 className="text-lg font-medium text-zinc-300">No Active Orders</h3>
          <p className="text-zinc-500 text-sm mt-1">You haven't placed any pizza orders recently.</p>
        </div>
      ) : (
        <div className="space-y-4">
          {orders.map((order, i) => (
            <div key={i} className="glass-panel p-6 relative overflow-hidden">
              <div className="flex justify-between items-start mb-6">
                <div>
                  <h3 className="text-lg font-medium text-zinc-100 mb-1">
                    {order.quantity}x {order.itemDisplayName}
                  </h3>
                  <p className="text-zinc-500 text-sm">Order #{order.orderId.substring(0, 8)} • Store: {order.storeId}</p>
                </div>
                <div className={`px-3 py-1 rounded-md border text-xs font-medium tracking-wide ${getStatusColor(order.status)}`}>
                  {order.status.replace(/_/g, ' ')}
                </div>
              </div>

              <div className="space-y-2 mb-6">
                <div className="flex justify-between text-xs font-medium">
                  <span className={order.status === 'CANCELLED' ? 'text-red-400' : 'text-zinc-400'}>Progress</span>
                  <span className={order.status === 'CANCELLED' ? 'text-red-400' : 'text-zinc-300'}>{getStatusProgress(order.status)}%</span>
                </div>
                <div className="h-2 w-full bg-zinc-800 rounded-full overflow-hidden">
                  <div 
                    className={`h-full rounded-full transition-all duration-1000 ease-out ${
                      order.status === 'CANCELLED' ? 'bg-red-500' :
                      order.status === 'DELIVERED' ? 'bg-emerald-500' : 
                      'bg-zinc-200'
                    }`}
                    style={{ width: `${getStatusProgress(order.status)}%` }}
                  ></div>
                </div>
              </div>

              <div className="grid grid-cols-2 md:grid-cols-4 gap-4 pt-4 border-t border-zinc-800/50">
                <div>
                  <div className="text-[10px] text-zinc-500 uppercase tracking-wider mb-1">Total</div>
                  <div className="font-medium text-emerald-400/90 text-sm">${(order.totalCents / 100).toFixed(2)}</div>
                </div>
                {order.deliveryNpcUuid && (
                  <div className="col-span-2">
                    <div className="text-[10px] text-zinc-500 uppercase tracking-wider mb-1">Driver</div>
                    <div className="font-medium text-zinc-300 text-sm flex items-center gap-1.5">
                      <Motorbike className="w-4 h-4 text-zinc-500" /> NPC-{order.deliveryNpcUuid.substring(0, 4)}
                    </div>
                  </div>
                )}
                <div>
                  <div className="text-[10px] text-zinc-500 uppercase tracking-wider mb-1">Destination</div>
                  <div className="font-medium text-zinc-400 text-sm truncate">
                    {order.deliveryX}, {order.deliveryY}, {order.deliveryZ}
                  </div>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default function PizzaTracker() {
  return (
    <Suspense fallback={<div className="flex justify-center p-12"><Loader2 className="w-8 h-8 text-zinc-500 animate-spin" /></div>}>
      <PizzaTrackerContent />
    </Suspense>
  );
}
