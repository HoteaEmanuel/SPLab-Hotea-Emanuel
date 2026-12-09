import { Navigate, Route, Routes } from 'react-router'
import { ErrorBanner } from '@/components/ErrorBanner'
import { MissionListPage } from '@/features/missions/MissionListPage'
import { MissionPage } from '@/features/plan/MissionPage'

export default function App() {
  return (
    <>
      <ErrorBanner />
      <Routes>
        <Route path="/" element={<MissionListPage />} />
        <Route path="/missions/:id" element={<MissionPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </>
  )
}
