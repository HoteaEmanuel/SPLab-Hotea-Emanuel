import { Navigate, Route, Routes } from 'react-router'
import { ErrorBanner } from '@/components/ErrorBanner'
import { HelpPage } from '@/features/help/HelpPage'
import { MissionListPage } from '@/features/missions/MissionListPage'
import { MissionPage } from '@/features/plan/MissionPage'
import { ArtGallery } from '@/features/simulation/art/ArtGallery'

export default function App() {
  return (
    <>
      <ErrorBanner />
      <Routes>
        <Route path="/" element={<MissionListPage />} />
        <Route path="/help" element={<HelpPage />} />
        <Route path="/missions/:id" element={<MissionPage />} />
        {import.meta.env.DEV && <Route path="/gallery" element={<ArtGallery />} />}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </>
  )
}
