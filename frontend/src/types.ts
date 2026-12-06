export interface TorrentJobDto {
  id: string
  infohash: string
  sourceType: 'MAGNET' | 'TORRENT_FILE'
  sourceReference: string
  name: string
  status: string
  totalSize: number
  downloadedSize: number
  progress: number
  downloadSpeed: number
  uploadSpeed: number
  createdAt: string
  updatedAt: string
  errorMessage?: string
}

export interface PagedTorrentJobDto {
  content: TorrentJobDto[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface FileDto {
  id: string
  jobId: string
  relativePath: string
  fileSize: number
  downloadedSize: number
  selected: boolean
  completionStatus: string
  storageLocation?: string
}

export interface PagedFileDto {
  content: FileDto[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface SettingsDto {
  downloadDirectory: string
  incompleteDirectory: string
  completedDirectory: string
  maxActiveTorrents: number
  maxConnectionsPerTorrent: number
  downloadBandwidthLimit: number
  uploadBandwidthLimit: number
  freeSpaceWarningThreshold: number
  downloadTokenLifetimeMinutes: number
}

export interface SystemStatusDto {
  backendStatus: string
  engineStatus: string
  databaseStatus: string
  storageStatus: string
  activeTransferCount: number
  availableStorageBytes: number
  version: string
}

export interface ErrorResponse {
  code: string
  message: string
  timestamp: string
  details?: Record<string, unknown>
}