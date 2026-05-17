import { useState } from 'react';
import { Save } from 'lucide-react';

const SOURCES = ['HLTB', 'IGDB', 'MANUAL'];

export default function TimeToBeatEditor({ game, onSave }) {
    const [form, setForm] = useState({
        hltbMainStory:     game.hltbMainStory     ?? '',
        hltbMainWithExtras: game.hltbMainWithExtras ?? '',
        hltbCompletionist: game.hltbCompletionist  ?? '',
        timeToBeatSource:  game.timeToBeatSource   ?? 'MANUAL',
    });

    const set = (k, v) => setForm(f => ({ ...f, [k]: v }));

    const handleSave = () => {
        const payload = {
            timeToBeatSource: form.timeToBeatSource,
        };
        if (form.hltbMainStory     !== '') payload.hltbMainStory     = parseFloat(form.hltbMainStory);
        if (form.hltbMainWithExtras !== '') payload.hltbMainWithExtras = parseFloat(form.hltbMainWithExtras);
        if (form.hltbCompletionist !== '') payload.hltbCompletionist = parseFloat(form.hltbCompletionist);
        onSave(payload);
    };

    const field = (label, key) => (
        <div>
            <label className="text-xs text-steam-muted block mb-1">{label}</label>
            <input
                type="number" step="0.5" min="0"
                value={form[key]}
                onChange={e => set(key, e.target.value)}
                placeholder="hours"
                className="w-full bg-steam-surface border border-steam-border rounded-lg px-3 py-2 text-sm
                   text-steam-text font-mono focus:outline-none focus:border-steam-accent transition-colors"
            />
        </div>
    );

    return (
        <div className="space-y-3">
            {field('Main Story (hours)',     'hltbMainStory')}
            {field('Main + Extras (hours)',  'hltbMainWithExtras')}
            {field('Completionist (hours)',  'hltbCompletionist')}

            <div>
                <label className="text-xs text-steam-muted block mb-1">Data Source</label>
                <div className="flex gap-2">
                    {SOURCES.map(s => (
                        <button key={s} onClick={() => set('timeToBeatSource', s)}
                                className={`flex-1 text-xs font-mono py-2 rounded-lg border transition-colors
                ${form.timeToBeatSource === s
                                    ? 'border-steam-accent text-steam-accent bg-steam-accent/10'
                                    : 'border-steam-border text-steam-muted hover:border-steam-muted'}`}>
                            {s}
                        </button>
                    ))}
                </div>
            </div>

            <button onClick={handleSave} className="btn-primary w-full flex items-center justify-center gap-2 mt-1">
                <Save size={14} /> Save Changes
            </button>
        </div>
    );
}