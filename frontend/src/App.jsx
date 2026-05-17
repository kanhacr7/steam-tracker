import { Routes, Route } from 'react-router-dom';
import Home from './pages/Home';
import Library from './pages/Library';
import GameDetail from './pages/GameDetail';
import Navbar from './components/Navbar';

export default function App() {
  return (
      <div className="min-h-screen flex flex-col">
        <Navbar />
        <main className="flex-1">
          <Routes>
            <Route path="/"                            element={<Home />} />
            <Route path="/library/:steamId"            element={<Library />} />
            <Route path="/library/:steamId/:appId"     element={<GameDetail />} />
          </Routes>
        </main>
      </div>
  );
}