import { useEffect, useState } from 'react'
import { apiClient } from '../api/client'
import type { FileDto } from '../types'

function fmtBytes(n: number) {
  if (!n) return '0 B'
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let v = n, i = 0
  while (v >= 1024 && i < units.length - 1) { v /= 1024; i++ }
  return `${v.toFixed(i === 0 ? 0 : 1)} ${units[i]}`
}

export default function FilesPage() {
  const [files, setFiles] = useState<FileDto[]>([])
  const [error, setError] = useState('')

  const load = async () => {
    try {
      const res = await apiClient.listFiles(0, 100)
      setFiles(res.data.content)
    } catch (e: any) {
      setError(e?.response?.data?.message || e.message || 'Failed to load files')
    }
  }

  useEffect(() => { load(); const t = setInterval(load, 5000); return () => clearInterval(t) }, [])

  const download = async (fileId: string) => {
    setError('')
    try {
      const res = await apiClient.createDownloadToken(fileId)
      window.open(apiClient.downloadUrl(fileId, res.data.token), '_blank')
    } catch (e: any) {
      setError(e?.response?.data?.message || e.message || 'Download failed')
    }
  }

  return (
    <section>
      <h2>Files</h2>
      {error && <div className="error">{error}</div>}
      <div className="card">
        <table className="table">
          <thead><tr><th>Path</th><th>Job</th><th>Size</th><th>Status</th><th>Selected</th><th>Action</th></tr></thead>
          <tbody>
            {files.map(f => (
              <tr key={f.id}>
                <td>{f.relativePath}</td>
                <td className="muted">{f.jobId.slice(0, 8)}</td>
                <td>{fmtBytes(f.downloadedSize)} / {fmtBytes(f.fileSize)}</td>
                <td>{f.completionStatus}</td>
                <td>{f.selected ? 'Yes' : 'No'}</td>
                <td><button onClick={() => download(f.id)}>Download</button></td>
              </tr>
            ))}
            {files.length === 0 && <tr><td colSpan={6} className="muted">No files yet. Inspect a torrent after metadata is ready.</td></tr>}
          </tbody>
        </table>
      </div>
    </section>
  )
}
