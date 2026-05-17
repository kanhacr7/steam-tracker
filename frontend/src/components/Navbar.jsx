import { Link, useNavigate } from 'react-router-dom';
import { Gamepad2 } from 'lucide-react';
import { useState } from 'react';

export default function Navbar() {
    const [id, setId] = useState('');
    const navigate = useNavigate();

    const go = (e) => {
        e.preventDefault();
        if (id.trim()) navigate(`/library/${id.trim()}`);
    };

    return (
        <nav className="sticky top-0 z-50 bg-steam-bg/80 backdrop-blur border-b border-steam-border">
            <div className="max-w-7xl mx-auto px-6 h-14 flex items-center justify-between gap-6">
                <Link to="/" className="flex items-center gap-2 text-steam-accent font-display text-2xl tracking-widest shrink-0">
                    <Gamepad2 size={22} />
                    STEAMTRACKER
                </Link>

                <form onSubmit={go} className="flex gap-2 w-full max-w-sm">
                    <input
                        value={id}
                        onChange={e => setId(e.target.value)}
                        placeholder="Enter Steam ID…"
                        className="flex-1 bg-steam-surface border border-steam-border rounded-lg px-3 py-1.5
                       text-sm text-steam-text placeholder:text-steam-muted focus:outline-none
                       focus:border-steam-accent transition-colors"
                    />
                    <button type="submit" className="btn-primary py-1.5">Go</button>
                </form>
            </div>
        </nav>
    );
}