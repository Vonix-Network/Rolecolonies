import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import Sidebar from './components/Sidebar';
import Overview from './pages/Overview';
import CityShops from './pages/CityShops';
import RealEstate from './pages/RealEstate';
import Employees from './pages/Employees';
import NpcAiTuning from './pages/NpcAiTuning';
import PizzaTracker from './pages/PizzaTracker';
import './App.css';

function App() {
  return (
    <Router>
      <div className="flex h-screen w-full bg-slate-900 text-slate-100 overflow-hidden font-sans">
        <Sidebar />
        <main className="flex-1 overflow-y-auto p-8 bg-slate-900 relative">
          <div className="absolute top-0 left-0 right-0 h-96 bg-gradient-to-b from-blue-900/20 to-transparent pointer-events-none" />
          <div className="relative z-10 max-w-7xl mx-auto">
            <Routes>
              <Route path="/" element={<Overview />} />
              <Route path="/shops" element={<CityShops />} />
              <Route path="/realestate" element={<RealEstate />} />
              <Route path="/employees" element={<Employees />} />
              <Route path="/npc-ai" element={<NpcAiTuning />} />
              <Route path="/pizza" element={<PizzaTracker />} />
            </Routes>
          </div>
        </main>
      </div>
    </Router>
  );
}

export default App;
