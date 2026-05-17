import { useEffect } from 'react';

export default function LoadingOverlay({ message = 'Loading…' }) {
    // Prevent scroll when overlay is active... actually allow scroll per requirement
    // Just block pointer events via CSS, scroll still works
    return (
        <div className="fixed inset-0 z-[100] pointer-events-none">
            {/* Dim layer — blocks clicks but not scroll */}
            <div className="absolute inset-0 bg-steam-bg/60 backdrop-blur-sm pointer-events-auto
                      [&]:overflow-y-auto" style={{ touchAction: 'pan-y' }} />

            {/* Centered spinner */}
            <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
                <div className="relative">
                    {/* Outer ring */}
                    <div className="w-16 h-16 rounded-full border-2 border-steam-border animate-spin
                          border-t-steam-accent" />
                    {/* Inner pulse */}
                    <div className="absolute inset-0 flex items-center justify-center">
                        <div className="w-3 h-3 rounded-full bg-steam-accent animate-pulse" />
                    </div>
                </div>
                <p className="mt-5 font-mono text-steam-accent text-sm tracking-widest uppercase">
                    {message}
                </p>
            </div>
        </div>
    );
}