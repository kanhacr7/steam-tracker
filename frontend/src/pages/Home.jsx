import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, Zap, Clock, BarChart3 } from 'lucide-react';

export default function Home() {
    const [steamId, setSteamId] = useState('');
    const navigate = useNavigate();

    const handleSubmit = (e) => {
        e.preventDefault();
        if (steamId.trim()) navigate(`/library/${steamId.trim()}`);
    };

    return (
        <div className="flex flex-col items-center justify-center min-h-[85vh] px-6 text-center">
            {/* Hero */}
            <div className="animate-fade-up">
                <h1 className="font-display text-[clamp(3rem,10vw,8rem)] leading-none tracking-widest text-steam-text mb-2">
                    STEAM<span className="text-steam-accent">TRACKER</span>
                </h1>
                <p className="text-steam-muted font-body text-lg mb-10 max-w-md mx-auto">
                    Your complete Steam library explorer — playtime, game details, and how long to beat, all in one place.
                </p>

                <form onSubmit={handleSubmit} className="flex gap-3 justify-center max-w-md mx-auto">
                    <div className="relative flex-1">
                        <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-steam-muted" />
                        <input
                            value={steamId}
                            onChange={e => setSteamId(e.target.value)}
                            placeholder="Your 64-bit Steam ID…"
                            className="w-full bg-steam-surface border border-steam-border rounded-lg pl-9 pr-4 py-3
                         text-steam-text placeholder:text-steam-muted focus:outline-none
                         focus:border-steam-accent transition-colors font-mono text-sm"
                        />
                    </div>
                    <button type="submit" className="btn-primary px-7 py-3 text-base">
                        Explore
                    </button>
                </form>

                <p className="text-steam-muted text-xs mt-4 font-mono">
                    Find your ID at <span className="text-steam-accent">steamid.io</span>
                </p>
            </div>

            {/* Feature pills */}
            <div className="mt-20 grid grid-cols-1 sm:grid-cols-3 gap-4 max-w-2xl w-full"
                 style={{ animationDelay: '0.2s' }}>
                {[
                    { icon: <BarChart3 size={20} />, label: 'Library Stats',  desc: 'Total hours, games owned, most played' },
                    { icon: <Clock size={20} />,     label: 'Time to Beat',   desc: 'HLTB & IGDB data per game' },
                    { icon: <Zap size={20} />,       label: 'Instant Sync',   desc: 'Pull your full Steam library in seconds' },
                ].map(f => (
                    <div key={f.label} className="card p-5 text-left">
                        <div className="text-steam-accent mb-3">{f.icon}</div>
                        <div className="font-body font-semibold text-steam-text text-sm mb-1">{f.label}</div>
                        <div className="text-steam-muted text-xs">{f.desc}</div>
                    </div>
                ))}
            </div>
        </div>
    );
}