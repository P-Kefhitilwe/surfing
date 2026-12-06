import { useEffect, useState } from 'react'
import { apiClient } from '../api/client'
import type { FileDto, TorrentJobDto } from '../types'

function fmtBytes(n: number) {
  if (!n) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let v = n, i = 0
  while (v >= 1024 && i < units.length - 1) { v /= 1024; i++ }
  return `${v.toFixed(i === 0 ? 0 : 1)} ${units[i]}`
}

export default function TorrentsPage() {
  const [source, setSource] = useState('')
  const [jobs, setJobs] = useState<TorrentJobDto[]>([])
  const [filesByJob, setFilesByJob] = useState<Record<string, FileDto[]>>({})
  const [selected, setSelected] = useState<Record<string, Set<number>>>({})
  const [expanded, setExpanded] = useState<Record<string, boolean>>({})
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')

  const load = async () => {
    try {
      const res = await apiClient.listTorrents(0, 50)
      setJobs(res.data.content)
    } catch (e: any) {
      setError(e?.response?.data?.message || e.message || 'Failed to load torrents')
    }
  }

  const loadFiles = async (jobId: string) => {
    try {
      const res = await apiClient.listTorrentFiles(jobId)
      setFilesByJob(m => ({ ...m, [jobId]: res.data }))
      setSelected(m => {
        if (m[jobId]) return m
        const s = new Set<number>()
        res.data.forEach((f, i) => { if (f.selected) s.add(i) })
        return { ...m, [jobId]: s }
      })
    } catch (e: any) {
      setError(e?.response?.data?.message || e.message || 'Failed to load files')
    }
  }

  useEffect(() => { load(); const t = setInterval(load, 4000); return () => clearInterval(t) }, [])

  const run = async (label: string, fn: () => Promise<any>, jobId?: string) => {
    setBusy(label); setError('')
    try { await fn(); await load(); if (jobId) await loadFiles(jobId) }
    catch (e: any) { setError(e?.response?.data?.message || e.message || 'Action failed') }
    finally { setBusy('') }
  }

  const toggleFile = (jobId: string, idx: number) => {
    setSelected(m => {
      const next = new Set(m[jobId] || [])
      if (next.has(idx)) next.delete(idx); else next.add(idx)
      return { ...m, [jobId]: next }
    })
  }

  return (
    <section>
      <h2>Torrents</h2>
      <div className="card row">
        <input className="input" placeholder="Magnet URI or .torrent path" value={source} onChange={e => setSource(e.target.value)} />
        <button disabled={!source.trim() || !!busy} onClick={() => run('submit', async () => { await apiClient.submitTorrent(source.trim()); setSource('') })}>Add</button>
        <label className="button file-btn">
          Upload .torrent
          <input type="file" accept=".torrent" style={{ display: 'none' }} onChange={e => { const f = e.target.files?.[0]; if (f) run('upload', async () => { await apiClient.uploadTorrentFile(f); e.target.value = '' }) }} />
        </label>
      </div>
      {error && <div className="error">{error}</div>}
      <div className="card">
        <table className="table">
          <thead><tr><th>Name</th><th>Status</th><th>Progress</th><th>Size</th><th>Speed</th><th>Actions</th></tr></thead>
          <tbody>
            {jobs.map(j => {
              const files = filesByJob[j.id] || []
              const isExpanded = !!expanded[j.id]
              return (
                <FragmentRow key={j.id} job={j} files={files} isExpanded={isExpanded} selected={selected[j.id] || new Set<number>()}
                  busy={busy}
                  onToggleExpand={() => { const next = !isExpanded; setExpanded(m => ({ ...m, [j.id]: next })); if (next) loadFiles(j.id) }}
                  onToggleFile={(idx) => toggleFile(j.id, idx)}
                  onInspect={() => run('inspect', () => apiClient.inspectTorrent(j.id), j.id)}
                  onStart={() => run('start', () => apiClient.startTransfer(j.id), j.id)}
                  onPause={() => run('pause', () => apiClient.pauseTransfer(j.id), j.id)}
                  onResume={() => run('resume', () => apiClient.resumeTransfer(j.id), j.id)}
                  onCancel={() => run('cancel', () => apiClient.cancelTransfer(j.id), j.id)}
                  onRemove={() => run('remove', () => apiClient.removeTorrent(j.id))}
                  onSelectFiles={() => run('select', () => apiClient.selectFiles(j.id, Array.from(selected[j.id] || [])), j.id)}
                />
              )
            })}
            {jobs.length === 0 && <tr><td colSpan={6} className="muted">No torrents yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </section>
  )
}

function FragmentRow(props: {
  job: TorrentJobDto; files: FileDto[]; isExpanded: boolean; selected: Set<number>; busy: string;
  onToggleExpand: () => void; onToggleFile: (idx: number) => void;
  onInspect: () => void; onStart: () => void; onPause: () => void; onResume: () => void; onCancel: () => void; onRemove: () => void; onSelectFiles: () => void;
}) {
  const { job: j, files, isExpanded, selected, busy } = props
  return (
    <>
      <tr>
        <td title={j.sourceReference}><div className="name">{j.name || j.sourceReference}</div><div className="muted">{j.id.slice(0, 8)} {j.infohash ? `· ${j.infohash.slice(0, 12)}` : ''}</div></td>
        <td><span className={`badge badge-${j.status.toLowerCase()}`}>{j.status}</span>{j.errorMessage && <div className="muted error-text">{j.errorMessage}</div>}</td>
        <td>{(j.progress * 100).toFixed(1)}%</td>
        <td>{fmtBytes(j.downloadedSize)} / {fmtBytes(j.totalSize)}</td>
        <td>↓ {fmtBytes(j.downloadSpeed)}/s<br />↑ {fmtBytes(j.uploadSpeed)}/s</td>
        <td className="actions">
          <button disabled={!!busy} onClick={props.onToggleExpand}>{isExpanded ? 'Hide files' : 'Files'}</button>
          <button disabled={!!busy} onClick={props.onInspect}>Inspect</button>
          <button disabled={!!busy} onClick={props.onSelectFiles}>Select</button>
          <button disabled={!!busy} onClick={props.onStart}>Start</button>
          <button disabled={!!busy} onClick={props.onPause}>Pause</button>
          <button disabled={!!busy} onClick={props.onResume}>Resume</button>
          <button disabled={!!busy} onClick={props.onCancel}>Cancel</button>
          <button disabled={!!busy} onClick={props.onRemove}>Remove</button>
        </td>
      </tr>
      {isExpanded && (
        <tr>
          <td colSpan={6}>
            <div className="file-list">
              {files.length === 0 ? <div className="muted">No files loaded. Run Inspect after metadata is available.</div> :
                files.map((f, idx) => (
                  <label key={f.id} className="file-row">
                    <input type="checkbox" checked={selected.has(idx)} onChange={() => props.onToggleFile(idx)} />
                    <span className="file-path">{f.relativePath}</span>
                    <span className="muted">{fmtBytes(f.fileSize)}</span>
                    <span className="muted">{f.completionStatus}</span>
                  </label>
                ))}
            </div>
          </td>
        </tr>
      )}
    </>
  )
}
