import { useEffect, useState, useMemo } from 'react';
import { useParams, Link } from 'react-router-dom';
import { RefreshCw, Trash2, Cpu, Zap, Search, Clock, Trophy, Timer } from 'lucide-react';
import { syncGames, syncPlaytime, getSummary, getGames,
    refreshHltb, enrichIgdb, clearData } from '../api';
import GameCard from '../components/GameCard';
import LoadingOverlay from '../components/LoadingOverlay';

// Maps operation key → display label shown in the overlay
const OP_LABELS = {
    sync:         'Syncing library…',
    syncPlaytime: 'Syncing playtime…',
    hltb:         'Refreshing HLTB…',
    igdb:         'Enriching via IGDB…',
    clear:        'Clearing data…',
};

export default function Library() {
    const { steamId }           = useParams();
    const [summary, setSummary] = useState(null);
    const [games, setGames]     = useState([]);
    const [loading, setLoading] = useState(true);
    const [activeOp, setActiveOp] = useState(null); // key from OP_LABELS or null
    const [query, setQuery]     = useState('');
    const [sort, setSort]       = useState('playtime');
    const [toast, setToast]     = useState(null);

    const isBusy = activeOp !== null;

    const showToast = (msg, type = 'success') => {
        setToast({ msg, type });
        setTimeout(() => setToast(null), 3500);
    };

    const loadData = async () => {
        setLoading(true);
        try {
            const [sumRes, gamesRes] = await Promise.all([
                getSummary(steamId),
                getGames(steamId),
            ]);
            setSummary(sumRes.data);
            setGames(gamesRes.data || []);
        } catch {
            setGames([]);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => { loadData(); }, [steamId]);

    // Generic operation runner — sets overlay, runs fn, reloads, clears overlay
    const run = (opKey, fn, successMsg, errorMsg) => async () => {
        if (isBusy) return;
        setActiveOp(opKey);
        try {
            await fn();
            await loadData();
            showToast(successMsg);
        } catch {
            showToast(errorMsg, 'error');
        } finally {
            setActiveOp(null);
        }
    };

    const handleSync         = run('sync',         () => syncGames(steamId),    'Library synced',          'Sync failed');
    const handleSyncPlaytime = run('syncPlaytime',  () => syncPlaytime(steamId), 'Playtime updated',        'Playtime sync failed');
    const handleHltb         = run('hltb',          () => refreshHltb(steamId),  'HLTB data refreshed',     'HLTB refresh failed');
    const handleIgdb         = run('igdb',          () => enrichIgdb(steamId),   'IGDB enrichment complete', 'IGDB enrichment failed');

    const handleClear = async () => {
        if (isBusy) return;
        if (!confirm('Clear all data for this account?')) return;
        setActiveOp('clear');
        try {
            await clearData(steamId);
            setGames([]);
            setSummary(null);
            showToast('Data cleared');
        } catch {
            showToast('Clear failed', 'error');
        } finally {
            setActiveOp(null);
        }
    };

    const filtered = useMemo(() => {
        let list = [...games];
        if (query) list = list.filter(g => g.name.toLowerCase().includes(query.toLowerCase()));
        if (sort === 'playtime') list.sort((a, b) => (b.playtimeHours ?? 0) - (a.playtimeHours ?? 0));
        if (sort === 'name')     list.sort((a, b) => a.name.localeCompare(b.name));
        if (sort === 'hltb')     list.sort((a, b) => (b.hltbMainStory ?? 0) - (a.hltbMainStory ?? 0));
        return list;
    }, [games, query, sort]);

    return (
        <div className="max-w-7xl mx-auto px-6 py-8">

            {/* Global loading overlay */}
            {isBusy && <LoadingOverlay message={OP_LABELS[activeOp]} />}

            {/* Toast */}
            {toast && (
                <div className={`fixed top-4 right-4 z-[200] px-5 py-3 rounded-lg text-sm font-medium shadow-xl
          transition-all duration-300
          ${toast.type === 'error' ? 'bg-red-500/90 text-white' : 'bg-steam-green/90 text-white'}`}>
                    {toast.msg}
                </div>
            )}

            {/* Header */}
            <div className="flex flex-wrap items-start justify-between gap-4 mb-8">
                <div>
                    <h1 className="font-display text-4xl tracking-widest text-steam-text">LIBRARY</h1>
                    <p className="font-mono text-steam-muted text-xs mt-1">{steamId}</p>
                </div>

                <div className="flex flex-wrap gap-2">
                    {/* Full sync */}
                    <button onClick={handleSync} disabled={isBusy}
                            className="btn-primary flex items-center gap-2 disabled:opacity-40 disabled:cursor-not-allowed">
                        <RefreshCw size={14} className={activeOp === 'sync' ? 'animate-spin' : ''} />
                        Full Sync
                    </button>

                    {/* Playtime only */}
                    <button onClick={handleSyncPlaytime} disabled={isBusy}
                            className="btn-primary flex items-center gap-2 disabled:opacity-40 disabled:cursor-not-allowed
                       !bg-steam-orange/90 hover:!bg-steam-orange">
                        <Timer size={14} className={activeOp === 'syncPlaytime' ? 'animate-spin' : ''} />
                        Sync Playtime
                    </button>

                    <button onClick={handleHltb} disabled={isBusy}
                            className="btn-ghost flex items-center gap-2 disabled:opacity-40 disabled:cursor-not-allowed">
                        <Clock size={14} /> HLTB
                    </button>

                    <button onClick={handleIgdb} disabled={isBusy}
                            className="btn-ghost flex items-center gap-2 disabled:opacity-40 disabled:cursor-not-allowed">
                        <Cpu size={14} /> IGDB
                    </button>

                    <button onClick={handleClear} disabled={isBusy}
                            className="btn-ghost flex items-center gap-2 disabled:opacity-40 disabled:cursor-not-allowed
                       hover:border-red-500 hover:text-red-400">
                        <Trash2 size={14} /> Clear
                    </button>
                </div>
            </div>

            {/* Summary stats */}
            {summary && (
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-8">
                    <div className="stat-pill">
                        <span className="text-steam-muted text-xs">Total Games</span>
                        <span className="font-display text-3xl text-steam-accent tracking-widest">{summary.totalGames}</span>
                    </div>
                    <div className="stat-pill">
                        <span className="text-steam-muted text-xs">Hours Played</span>
                        <span className="font-display text-3xl text-steam-orange tracking-widest">{summary.totalHoursPlayed?.toFixed(0)}</span>
                    </div>
                    <div className="stat-pill">
                        <span className="text-steam-muted text-xs">Never Played</span>
                        <span className="font-display text-3xl text-steam-muted tracking-widest">{summary.neverPlayedCount}</span>
                    </div>
                    <div className="stat-pill">
                        <span className="text-steam-muted text-xs">HLTB Matched</span>
                        <span className="font-display text-3xl text-steam-green tracking-widest">{summary.hltbEnrichedCount}</span>
                    </div>
                </div>
            )}

            {/* Most played banner */}
            {summary?.mostPlayedGame?.name && (
                <div className="card p-4 mb-8 flex items-center gap-4">
                    <Trophy size={20} className="text-steam-orange shrink-0" />
                    <div>
                        <div className="text-steam-muted text-xs mb-0.5">Most Played</div>
                        <div className="font-body font-semibold text-steam-text">{summary.mostPlayedGame.name}</div>
                    </div>
                    <div className="ml-auto font-mono text-steam-orange text-sm">
                        {summary.mostPlayedGame.hoursPlayed?.toFixed(1)}h
                    </div>
                </div>
            )}

            {/* Filters */}
            <div className="flex flex-wrap gap-3 mb-6">
                <div className="relative flex-1 min-w-48">
                    <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-steam-muted" />
                    <input value={query} onChange={e => setQuery(e.target.value)}
                           placeholder="Search games…"
                           className="w-full bg-steam-surface border border-steam-border rounded-lg pl-8 pr-4 py-2
                       text-sm text-steam-text placeholder:text-steam-muted focus:outline-none
                       focus:border-steam-accent transition-colors" />
                </div>
                <select value={sort} onChange={e => setSort(e.target.value)}
                        className="bg-steam-surface border border-steam-border rounded-lg px-3 py-2 text-sm
                     text-steam-text focus:outline-none focus:border-steam-accent cursor-pointer">
                    <option value="playtime">Sort: Most Played</option>
                    <option value="name">Sort: Name</option>
                    <option value="hltb">Sort: HLTB Hours</option>
                </select>
                <span className="text-steam-muted text-sm self-center font-mono">{filtered.length} games</span>
            </div>

            {/* Game grid */}
            {loading ? (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
                    {Array.from({ length: 12 }).map((_, i) => (
                        <div key={i} className="card h-48 shimmer" />
                    ))}
                </div>
            ) : filtered.length === 0 ? (
                <div className="text-center py-24 text-steam-muted">
                    <Zap size={32} className="mx-auto mb-3 opacity-30" />
                    <p className="font-body">No games found. Try syncing your library.</p>
                </div>
            ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
                    {filtered.map((game, i) => (
                        <Link key={game.appId} to={`/library/${steamId}/${game.appId}`}
                              style={{ animationDelay: `${Math.min(i * 0.03, 0.5)}s` }}
                              className="animate-fade-up block">
                            <GameCard game={game} />
                        </Link>
                    ))}
                </div>
            )}
        </div>
    );
}