import axios from 'axios';

const api = axios.create({
    baseURL: 'http://localhost:8080/api/steam',
    headers: { 'Content-Type': 'application/json' },
});

export const syncGames       = (steamId) => api.post(`/${steamId}/sync`);
export const getSummary      = (steamId) => api.get(`/${steamId}/summary`);
export const getGames        = (steamId) => api.get(`/${steamId}/games`);
export const getGameDetail   = (steamId, appId) => api.get(`/${steamId}/games/${appId}`);
export const getDescription  = (steamId, appId) => api.get(`/${steamId}/games/${appId}/description`);
export const refreshHltb     = (steamId) => api.post(`/${steamId}/hltb/refresh`);
export const enrichIgdb      = (steamId) => api.post(`/${steamId}/igdb`);
export const clearData       = (steamId) => api.delete(`/${steamId}/data`);
export const updateTimeToBeat = (steamId, appId, data) =>
    api.patch(`/${steamId}/games/${appId}/timetobeat`, data);
export const syncPlaytime = (steamId) => api.post(`/${steamId}/sync/playtime`);