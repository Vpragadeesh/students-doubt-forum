import { Link, Route, Routes, useNavigate } from 'react-router-dom'
import { useAuth } from './context/AuthContext'
import { FeedPage } from './pages/FeedPage'
import { LeaderboardPage } from './pages/LeaderboardPage'
import { LoginPage } from './pages/LoginPage'
import { QuestionDetailPage } from './pages/QuestionDetailPage'
import { RegisterPage } from './pages/RegisterPage'

function Header() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/')
  }

  return (
    <header className="mb-6 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4">
      <Link to="/" className="text-lg font-bold text-slate-900">
        Doubt Forum
      </Link>
      <nav className="flex items-center gap-4 text-sm">
        <Link to="/leaderboard" className="font-medium text-slate-700 hover:text-blue-700">
          Leaderboard
        </Link>
        {user ? (
          <>
            <span className="text-slate-600">
              {user.name} · {user.reputation} rep
            </span>
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 font-medium text-slate-700 hover:border-red-300 hover:text-red-600"
            >
              Logout
            </button>
          </>
        ) : (
          <>
            <Link to="/login" className="font-medium text-slate-700 hover:text-blue-700">
              Login
            </Link>
            <Link
              to="/register"
              className="rounded-lg bg-blue-600 px-3 py-1.5 font-semibold text-white hover:bg-blue-700"
            >
              Register
            </Link>
          </>
        )}
      </nav>
    </header>
  )
}

export default function App() {
  return (
    <div className="mx-auto min-h-screen w-full max-w-6xl px-4 py-5">
      <Header />
      <Routes>
        <Route path="/" element={<FeedPage />} />
        <Route path="/questions/:id" element={<QuestionDetailPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/leaderboard" element={<LeaderboardPage />} />
      </Routes>
    </div>
  )
}
