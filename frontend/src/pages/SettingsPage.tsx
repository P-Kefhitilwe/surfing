import { useEffect, useState } from 'react'
import { apiClient } from '../api/client'
import type { SettingsDto } from '../types'

const empty: SettingsDto = {
  downloadDirectory: '', incompleteDirectory: '', completedDirectory: '',
  maxActiveTorrents: 2, maxConnectionsPerTorrent: 8,
  downloadBandwidthLimit: 0, uploadBandwidthLimit: 0,
  freeSpaceWarningThreshold: 10737418240, downloadTokenLifetimeMinutes: 60,
}

export default function SettingsPage() {
  const [settings, setSettings] = useState<SettingsDto>(empty)
  const [msg, setMsg] = useState('')
  const [err, setErr] = useState('')
  const [update, setUpdate] = useState<{ currentVersion: string; updateAvailable: boolean; latestVersion: string | null; downloadUrl: string | null; releaseUrl: string | null; error: string | null } | null>(null)
  const [updateMsg, setUpdateMsg] = useState('')
  const [updateErr, setUpdateErr] = useState('')
  const [checking, setChecking] = useState(false)
  const [downloading, setDownloading] = useState(false)

  useEffect(() => { apiClient.getSettings().then(r => setSettings(r.data)).catch(e => setErr(e.message)) }, [])

  const checkForUpdates = async () => {
    setChecking(true); setUpdateMsg(''); setUpdateErr(''); setUpdate(null)
    try {
      const res = await apiClient.checkForUpdates()
      setUpdate(res.data)
      if (res.data.updateAvailable) {
        setUpdateMsg(`Update available: v${res.data.latestVersion}`)
      } else if (res.data.error) {
        setUpdateErr(res.data.error)
      } else {
        setUpdateMsg('You are on the latest version.')
      }
    } catch (e: any) {
      setUpdateErr(e?.response?.data?.message || e.message || 'Update check failed')
    } finally {
      setChecking(false)
    }
  }

  const downloadUpdate = async () => {
    setDownloading(true); setUpdateMsg(''); setUpdateErr('')
    try {
      const res = await apiClient.downloadUpdate()
      setUpdateMsg(`Downloaded to ${res.data.path} (${res.data.sizeBytes} bytes). Run the installer to update.`)
    } catch (e: any) {
      setUpdateErr(e?.response?.data?.message || e.message || 'Download failed')
    } finally {
      setDownloading(false)
    }
  }

  const save = async () => {
    setMsg(''); setErr('')
    try {
      const res = await apiClient.updateSettings(settings)
      setSettings(res.data)
      setMsg('Settings saved')
    } catch (e: any) {
      setErr(e?.response?.data?.message || e.message || 'Save failed')
    }
  }

  const set = (k: keyof SettingsDto, v: string | number) => setSettings(s => ({ ...s, [k]: v }))

  return (
    <section>
      <h2>Settings</h2>
      {msg && <div className="success">{msg}</div>}
      {err && <div className="error">{err}</div>}
      <div className="card form">
        <label>Download directory<input className="input" value={settings.downloadDirectory} onChange={e => set('downloadDirectory', e.target.value)} /></label>
        <label>Incomplete directory<input className="input" value={settings.incompleteDirectory} onChange={e => set('incompleteDirectory', e.target.value)} /></label>
        <label>Completed directory<input className="input" value={settings.completedDirectory} onChange={e => set('completedDirectory', e.target.value)} /></label>
        <label>Max active torrents<input className="input" type="number" value={settings.maxActiveTorrents} onChange={e => set('maxActiveTorrents', Number(e.target.value))} /></label>
        <label>Max connections per torrent<input className="input" type="number" value={settings.maxConnectionsPerTorrent} onChange={e => set('maxConnectionsPerTorrent', Number(e.target.value))} /></label>
        <label>Download bandwidth limit (B/s, 0=unlimited)<input className="input" type="number" value={settings.downloadBandwidthLimit} onChange={e => set('downloadBandwidthLimit', Number(e.target.value))} /></label>
        <label>Upload bandwidth limit (B/s, 0=unlimited)<input className="input" type="number" value={settings.uploadBandwidthLimit} onChange={e => set('uploadBandwidthLimit', Number(e.target.value))} /></label>
        <label>Free space warning threshold (bytes)<input className="input" type="number" value={settings.freeSpaceWarningThreshold} onChange={e => set('freeSpaceWarningThreshold', Number(e.target.value))} /></label>
        <label>Download token lifetime (minutes)<input className="input" type="number" value={settings.downloadTokenLifetimeMinutes} onChange={e => set('downloadTokenLifetimeMinutes', Number(e.target.value))} /></label>
        <div><button onClick={save}>Save settings</button></div>
      </div>

      <div className="card">
        <h3>Updates</h3>
        <div>Current version: <b>1.0.0</b></div>
        <button onClick={checkForUpdates} disabled={checking}>
          {checking ? 'Checking...' : 'Check for updates'}
        </button>
        {update && update.updateAvailable && update.downloadUrl && (
          <div style={{ marginTop: 10 }}>
            <div>Update available: <b>v{update.latestVersion}</b></div>
            <button onClick={downloadUpdate} disabled={downloading}>
              {downloading ? 'Downloading...' : 'Download update'}
            </button>
            {update.releaseUrl && (
              <a href={update.releaseUrl} target="_blank" rel="noopener noreferrer" style={{ marginLeft: 10 }}>View release notes</a>
            )}
          </div>
        )}
        {updateMsg && <div className="success">{updateMsg}</div>}
        {updateErr && <div className="error">{updateErr}</div>}
        {update && update.error && !update.updateAvailable && <div className="error">{update.error}</div>}
      </div>
    </section>
  )
}
