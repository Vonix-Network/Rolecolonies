import { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';

function PizzaTracker() {
  const [searchParams] = useSearchParams();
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
        const res = await fetch(`http://localhost:8000/api/pizza/orders/${token}?token=${token}`);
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
    const interval = setInterval(fetchOrders, 5000); // Poll every 5 seconds
    return () => clearInterval(interval);
  }, [token]);

  if (!token) {
    return (
      <div className="flex flex-col items-center justify-center h-[80vh] text-center">
        <span className="text-6xl mb-4">🍕</span>
        <h2 className="text-2xl font-bold text-white mb-2">Pizza Tracker</h2>
        <p className="text-slate-400 max-w-md">
          Please use the <code className="bg-slate-800 px-2 py-1 rounded text-blue-400">/pizzaaccount</code> command in-game to get your personal tracker link.
        </p>
      </div>
    );
  }

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'PENDING_CONFIRM': return 'text-yellow-400 border-yellow-400/20 bg-yellow-400/10';
      case 'PREPARING': return 'text-orange-400 border-orange-400/20 bg-orange-400/10';
      case 'OUT_FOR_DELIVERY': return 'text-blue-400 border-blue-400/20 bg-blue-400/10';
      case 'DELIVERED': return 'text-emerald-400 border-emerald-400/20 bg-emerald-400/10';
      case 'CANCELLED': return 'text-red-400 border-red-400/20 bg-red-400/10';
      default: return 'text-slate-400 border-slate-400/20 bg-slate-400/10';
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
    <div className="space-y-8 animate-in fade-in duration-700 relative z-20">
      <header>
        <h1 className="text-4xl font-extrabold tracking-tight text-white mb-2 flex items-center gap-3">
          <span>🍕</span> Live Pizza Tracker
        </h1>
        <p className="text-slate-400 text-lg">Real-time status of your deliveries.</p>
      </header>

      {loading ? (
        <div className="flex justify-center p-12">
          <div className="w-12 h-12 border-4 border-blue-500 border-t-transparent rounded-full animate-spin"></div>
        </div>
      ) : orders.length === 0 ? (
        <div className="glass-panel p-12 text-center">
          <span className="text-4xl mb-4 block opacity-50">📭</span>
          <h3 className="text-xl font-bold text-slate-300">No Orders Found</h3>
          <p className="text-slate-500 mt-2">You haven't placed any pizza orders yet.</p>
        </div>
      ) : (
        <div className="space-y-6">
          {orders.map((order, i) => (
            <div key={i} className="glass-panel p-6 relative overflow-hidden group">
              <div className="absolute top-0 right-0 w-64 h-64 bg-gradient-to-bl from-orange-500/10 to-transparent rounded-bl-full -z-10 group-hover:scale-110 transition-transform duration-700"></div>
              
              <div className="flex justify-between items-start mb-6">
                <div>
                  <h3 className="text-2xl font-bold text-white mb-1">
                    {order.quantity}x {order.itemDisplayName}
                  </h3>
                  <p className="text-slate-400">Order #{order.orderId.substring(0, 8)} • Store: {order.storeId}</p>
                </div>
                <div className={`px-4 py-2 rounded-xl border font-bold tracking-wide shadow-lg ${getStatusColor(order.status)}`}>
                  {order.status.replace(/_/g, ' ')}
                </div>
              </div>

              <div className="space-y-2 mb-6">
                <div className="flex justify-between text-sm font-medium">
                  <span className={order.status === 'CANCELLED' ? 'text-red-400' : 'text-slate-300'}>Progress</span>
                  <span className={order.status === 'CANCELLED' ? 'text-red-400' : 'text-blue-400'}>{getStatusProgress(order.status)}%</span>
                </div>
                <div className="h-3 w-full bg-slate-800 rounded-full overflow-hidden shadow-inner">
                  <div 
                    className={`h-full rounded-full transition-all duration-1000 ease-out ${
                      order.status === 'CANCELLED' ? 'bg-red-500' :
                      order.status === 'DELIVERED' ? 'bg-emerald-500 shadow-[0_0_10px_rgba(16,185,129,0.5)]' : 
                      'bg-gradient-to-r from-blue-500 to-cyan-400 shadow-[0_0_10px_rgba(59,130,246,0.5)]'
                    }`}
                    style={{ width: `${getStatusProgress(order.status)}%` }}
                  ></div>
                </div>
              </div>

              <div className="grid grid-cols-2 md:grid-cols-4 gap-4 pt-4 border-t border-slate-800/50">
                <div>
                  <div className="text-xs text-slate-500 uppercase tracking-wider mb-1">Total</div>
                  <div className="font-semibold text-emerald-400">${(order.totalCents / 100).toFixed(2)}</div>
                </div>
                {order.deliveryNpcUuid && (
                  <div className="col-span-2">
                    <div className="text-xs text-slate-500 uppercase tracking-wider mb-1">Driver</div>
                    <div className="font-semibold text-slate-300 flex items-center gap-2">
                      <span className="text-lg">🛵</span> NPC-{order.deliveryNpcUuid.substring(0, 4)}
                    </div>
                  </div>
                )}
                <div>
                  <div className="text-xs text-slate-500 uppercase tracking-wider mb-1">Destination</div>
                  <div className="font-semibold text-slate-300 truncate">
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

export default PizzaTracker;
