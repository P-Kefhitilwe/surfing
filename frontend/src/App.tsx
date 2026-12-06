import { NavLink, Route, Routes } from 'react-router-dom'
import TorrentsPage from './pages/TorrentsPage'
import FilesPage from './pages/FilesPage'
import SettingsPage from './pages/SettingsPage'
import StatusBar from './components/StatusBar'

export default function App() {
  return (
    <div className="app">
      <header className="header">
        <div>
          <h1>SURFING</h1>
          <p className="subtitle">Local torrent retrieval</p>
        </div>
        <StatusBar />
      </header>
      <nav className="nav">
        <NavLink to="/" end>Torrents</NavLink>
        <NavLink to="/files">Files</NavLink>
        <NavLink to="/settings">Settings</NavLink>
      </nav>
      <main className="main">
        <Routes>
          <Route path="/" element={<TorrentsPage />} />
          <Route path="/files" element={<FilesPage />} />
          <Route path="/settings" element={<SettingsPage />} />
        </Routes>
      </main>
    </div>
  )
}
