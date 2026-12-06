import axios from 'axios'
import type { TorrentJobDto, PagedTorrentJobDto, FileDto, PagedFileDto, SettingsDto, SystemStatusDto } from '../types'

const api = axios.create({
  baseURL: '/api/v1',
  headers: { 'Content-Type': 'application/json' },
})

export const apiClient = {
  // Torrents
  listTorrents: (page = 0, size = 20) =>
    api.get<PagedTorrentJobDto>('/torrents', { params: { page, size } }),

  submitTorrent: (source: string) =>
    api.post<TorrentJobDto>('/torrents', { source }),

  uploadTorrentFile: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return api.post<TorrentJobDto>('/torrents', form, { headers: { 'Content-Type': 'multipart/form-data' } })
  },

  getTorrent: (id: string) =>
    api.get<TorrentJobDto>(`/torrents/${id}`),

  inspectTorrent: (id: string) =>
    api.post<TorrentJobDto>(`/torrents/${id}/inspect`),

  selectFiles: (id: string, fileIndices: number[]) =>
    api.post<TorrentJobDto>(`/torrents/${id}/select-files`, { fileIndices }),

  startTransfer: (id: string) =>
    api.post<TorrentJobDto>(`/torrents/${id}/start`),

  pauseTransfer: (id: string) =>
    api.post<TorrentJobDto>(`/torrents/${id}/pause`),

  resumeTransfer: (id: string) =>
    api.post<TorrentJobDto>(`/torrents/${id}/resume`),

  cancelTransfer: (id: string) =>
    api.post<TorrentJobDto>(`/torrents/${id}/cancel`),

  removeTorrent: (id: string) =>
    api.delete(`/torrents/${id}`),

  // Files
  listTorrentFiles: (jobId: string) =>
    api.get<FileDto[]>(`/torrents/${jobId}/files`),

  listFiles: (page = 0, size = 20) =>
    api.get<PagedFileDto>('/files', { params: { page, size } }),

  getFile: (id: string) =>
    api.get<FileDto>(`/files/${id}`),

  deleteFile: (id: string, confirm: boolean) =>
    api.delete(`/files/${id}`, { params: { confirm } }),

  // Settings
  getSettings: () =>
    api.get<SettingsDto>('/settings'),

  updateSettings: (settings: SettingsDto) =>
    api.put<SettingsDto>('/settings', settings),

  // System
  getStatus: () =>
    api.get<SystemStatusDto>('/system/status'),

  getHealth: () =>
    api.get<{ status: string }>('/system/health'),

  // Downloads
  createDownloadToken: (fileId: string) =>
    api.post<{ token: string; expiresAt: string }>(`/downloads/${fileId}/token`),

  downloadUrl: (fileId: string, token: string) =>
    `/api/v1/downloads/${fileId}?token=${token}`,

  // Updates
  checkForUpdates: () => api.get<{ currentVersion: string; updateAvailable: boolean; latestVersion: string | null; downloadUrl: string | null; releaseUrl: string | null; error: string | null }>('/system/update/check'),
  downloadUpdate: () => api.post<{ downloaded: boolean; path: string; sizeBytes: number }>('/system/update/download'),
}

export default apiClient