import { Clock, Gamepad } from 'lucide-react';

const SOURCE_COLORS = {
    HLTB:   'text-steam-accent',
    IGDB:   'text-steam-green',
    MANUAL: 'text-steam-orange',
};

export default function GameCard({ game }) {
    const hasHltb = game.hltbMainStory != null;

    return (
        <div className="card group hover:border-steam-accent/50 transition-all duration-200 h-full flex flex-col">
            {/* Cover image */}
            <div className="relative aspect-[460/215] overflow-hidden">
                {game.headerImageUrl ? (
                    <img src={game.headerImageUrl} alt={game.name}
                         className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300" />
                ) : (
                    <div className="w-full h-full bg-steam-surface flex items-center justify-center">
                        <Gamepad className="text-steam-border" size={32} />
                    </div>
                )}
                {/* Playtime badge */}
                {game.playtimeHours > 0 && (
                    <div className="absolute bottom-2 right-2 bg-black/70 backdrop-blur-sm
                          font-mono text-xs text-steam-orange px-2 py-0.5 rounded">
                        {game.playtimeHours.toFixed(1)}h played
                    </div>
                )}
                {/* TTB source badge */}
                {game.timeToBeatSource && (
                    <div className={`absolute top-2 left-2 bg-black/70 backdrop-blur-sm font-mono text-xs
                           px-2 py-0.5 rounded ${SOURCE_COLORS[game.timeToBeatSource] ?? 'text-steam-muted'}`}>
                        {game.timeToBeatSource}
                    </div>
                )}
            </div>

            {/* Info */}
            <div className="p-3 flex flex-col gap-2 flex-1">
                <h3 className="font-body font-semibold text-steam-text text-sm leading-snug line-clamp-2">
                    {game.name}
                </h3>

                {/* TTB row */}
                {hasHltb ? (
                    <div className="flex gap-3 text-xs font-mono mt-auto">
                        {game.hltbMainStory != null && (
                            <span className="text-steam-muted">
                Main <span className="text-steam-accent">{game.hltbMainStory}h</span>
              </span>
                        )}
                        {game.hltbCompletionist != null && (
                            <span className="text-steam-muted">
                100% <span className="text-steam-green">{game.hltbCompletionist}h</span>
              </span>
                        )}
                    </div>
                ) : (
                    <div className="flex items-center gap-1 text-xs text-steam-border font-mono mt-auto">
                        <Clock size={11} /> No TTB data
                    </div>
                )}
            </div>
        </div>
    );
}