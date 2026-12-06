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

  useEffect(() => { apiClient.getSettings().then(r => setSettings(r.data)).catch(e => setErr(e.message)) }, [])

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
    </section>
  )
}
