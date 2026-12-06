import { useEffect, useState } from 'react'
import { apiClient } from '../api/client'
import type { SystemStatusDto } from '../types'

export default function StatusBar() {
  const [status, setStatus] = useState<SystemStatusDto | null>(null)

  useEffect(() => {
    let mounted = true
    const load = async () => {
      try {
        const res = await apiClient.getStatus()
        if (mounted) setStatus(res.data)
      } catch {
        if (mounted) setStatus(null)
      }
    }
    load()
    const t = setInterval(load, 5000)
    return () => { mounted = false; clearInterval(t) }
  }, [])

  if (!status) return <div className="status status-error">Status unavailable</div>
  return (
    <div className="status">
      <span>Engine: {status.engineStatus}</span>
      <span>DB: {status.databaseStatus}</span>
      <span>Storage: {status.storageStatus}</span>
      <span>v{status.version}</span>
    </div>
  )
}
