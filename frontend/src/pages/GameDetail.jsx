import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { ArrowLeft, ExternalLink, Star, Clock, Trophy, Layers } from 'lucide-react';
import { getGameDetail, getDescription, updateTimeToBeat } from '../api';
import TimeToBeatEditor from '../components/TimeToBeatEditor';

export default function GameDetail() {
    const { steamId, appId } = useParams();
    const [game, setGame]         = useState(null);
    const [desc, setDesc]         = useState('');
    const [loading, setLoading]   = useState(true);
    const [editing, setEditing]   = useState(false);
    const [toast, setToast]       = useState(null);

    const showToast = (msg, type = 'success') => {
        setToast({ msg, type });
        setTimeout(() => setToast(null), 3000);
    };

    useEffect(() => {
        Promise.all([
            getGameDetail(steamId, appId),
            getDescription(steamId, appId).catch(() => ({ data: { detailedDescription: '' } })),
        ]).then(([gRes, dRes]) => {
            setGame(gRes.data);
            setDesc(dRes.data.detailedDescription || '');
        }).finally(() => setLoading(false));
    }, [steamId, appId]);

    const handleTTBSave = async (payload) => {
        try {
            const res = await updateTimeToBeat(steamId, appId, payload);
            setGame(res.data);
            setEditing(false);
            showToast('Time to beat updated');
        } catch { showToast('Update failed', 'error'); }
    };

    if (loading) return (
        <div className="max-w-5xl mx-auto px-6 py-10 space-y-4">
            <div className="h-64 shimmer rounded-xl" />
            <div className="h-8 shimmer rounded w-1/2" />
            <div className="h-4 shimmer rounded w-1/3" />
        </div>
    );

    if (!game) return (
        <div className="text-center py-24 text-steam-muted">Game not found.</div>
    );

    const ttbMax = Math.max(game.hltbMainStory ?? 0, game.hltbMainWithExtras ?? 0, game.hltbCompletionist ?? 0, 1);

    return (
        <div className="max-w-5xl mx-auto px-6 py-8">

            {toast && (
                <div className={`fixed top-4 right-4 z-50 px-5 py-3 rounded-lg text-sm font-medium shadow-xl
          ${toast.type === 'error' ? 'bg-red-500/90 text-white' : 'bg-steam-green/90 text-white'}`}>
                    {toast.msg}
                </div>
            )}

            <Link to={`/library/${steamId}`}
                  className="inline-flex items-center gap-2 text-steam-muted hover:text-steam-accent
                   text-sm mb-6 transition-colors">
                <ArrowLeft size={14} /> Back to Library
            </Link>

            {/* Hero */}
            <div className="card overflow-hidden mb-6">
                {game.headerImageUrl && (
                    <div className="relative h-52 overflow-hidden">
                        <img src={game.headerImageUrl} alt={game.name}
                             className="w-full h-full object-cover opacity-60" />
                        <div className="absolute inset-0 bg-gradient-to-t from-steam-card via-transparent to-transparent" />
                    </div>
                )}
                <div className="p-6">
                    <div className="flex flex-wrap items-start justify-between gap-4">
                        <div>
                            <h1 className="font-display text-4xl tracking-widest text-steam-text mb-1">{game.name}</h1>
                            <div className="flex flex-wrap gap-2 text-xs font-mono text-steam-muted">
                                {game.developers?.slice(0, 2).map(d => <span key={d}>{d}</span>)}
                                {game.releaseDate && <span>· {game.releaseDate}</span>}
                            </div>
                        </div>
                        <div className="flex gap-2">
                            {game.storeUrl && (
                                <a href={game.storeUrl} target="_blank" rel="noreferrer" className="btn-ghost flex items-center gap-1.5">
                                    <ExternalLink size={13} /> Steam
                                </a>
                            )}
                        </div>
                    </div>

                    {/* Genres */}
                    {game.genres?.length > 0 && (
                        <div className="flex flex-wrap gap-2 mt-4">
                            {game.genres.map(g => (
                                <span key={g} className="bg-steam-surface border border-steam-border
                                         text-steam-muted text-xs font-mono px-2.5 py-1 rounded-full">
                  {g}
                </span>
                            ))}
                        </div>
                    )}

                    {/* Short description */}
                    {game.shortDescription && (
                        <p className="text-steam-muted text-sm mt-4 leading-relaxed">{game.shortDescription}</p>
                    )}
                </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">

                {/* Playtime */}
                <div className="card p-5">
                    <h2 className="font-display tracking-widest text-steam-text text-lg mb-4 flex items-center gap-2">
                        <Layers size={16} className="text-steam-orange" /> PLAYTIME
                    </h2>
                    <div className="space-y-3">
                        <div className="flex justify-between text-sm">
                            <span className="text-steam-muted">Total Played</span>
                            <span className="font-mono text-steam-orange">{game.playtimeHours?.toFixed(1) ?? 0}h</span>
                        </div>
                        {game.playtimeTwoWeeks > 0 && (
                            <div className="flex justify-between text-sm">
                                <span className="text-steam-muted">Last 2 Weeks</span>
                                <span className="font-mono text-steam-accent">{(game.playtimeTwoWeeks / 60).toFixed(1)}h</span>
                            </div>
                        )}
                        {game.metacriticScore && (
                            <div className="flex justify-between text-sm">
                                <span className="text-steam-muted flex items-center gap-1"><Star size={12}/> Metacritic</span>
                                <span className="font-mono text-steam-green">{game.metacriticScore}</span>
                            </div>
                        )}
                    </div>
                </div>

                {/* Time to beat */}
                <div className="card p-5">
                    <div className="flex items-center justify-between mb-4">
                        <h2 className="font-display tracking-widest text-steam-text text-lg flex items-center gap-2">
                            <Clock size={16} className="text-steam-accent" /> TIME TO BEAT
                        </h2>
                        <div className="flex items-center gap-2">
                            {game.timeToBeatSource && (
                                <span className="font-mono text-xs text-steam-muted border border-steam-border px-2 py-0.5 rounded">
                  {game.timeToBeatSource}
                </span>
                            )}
                            <button onClick={() => setEditing(e => !e)} className="btn-ghost text-xs px-3 py-1">
                                {editing ? 'Cancel' : 'Edit'}
                            </button>
                        </div>
                    </div>

                    {editing ? (
                        <TimeToBeatEditor game={game} onSave={handleTTBSave} />
                    ) : (
                        <div className="space-y-4">
                            {[
                                { label: 'Main Story',    value: game.hltbMainStory,     color: 'bg-steam-accent' },
                                { label: 'Main + Extras', value: game.hltbMainWithExtras, color: 'bg-steam-orange' },
                                { label: 'Completionist', value: game.hltbCompletionist,  color: 'bg-steam-green' },
                            ].map(({ label, value, color }) => (
                                <div key={label}>
                                    <div className="flex justify-between text-xs mb-1.5">
                                        <span className="text-steam-muted">{label}</span>
                                        <span className="font-mono text-steam-text">
                      {value != null ? `${value}h` : <span className="text-steam-border">—</span>}
                    </span>
                                    </div>
                                    <div className="ttb-bar">
                                        <div className={`ttb-bar-fill ${color}`}
                                             style={{ width: value != null ? `${(value / ttbMax) * 100}%` : '0%' }} />
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            </div>

            {/* Detailed description */}
            {desc && (
                <div className="card p-6 mt-6">
                    <h2 className="font-display tracking-widest text-steam-text text-lg mb-4 flex items-center gap-2">
                        <Trophy size={16} className="text-steam-green" /> ABOUT
                    </h2>
                    <div className="text-steam-muted text-sm leading-relaxed prose prose-invert max-w-none"
                         dangerouslySetInnerHTML={{ __html: desc }} />
                </div>
            )}
        </div>
    );
}