import { useEffect, useState } from 'react'
import { Link, NavLink, Route, Routes, useNavigate } from 'react-router-dom'
import { useAuth } from './context/AuthContext'
import { BookmarksPage } from './pages/BookmarksPage'
import { FeedPage } from './pages/FeedPage'
import { LeaderboardPage } from './pages/LeaderboardPage'
import { LoginPage } from './pages/LoginPage'
import { QuestionDetailPage } from './pages/QuestionDetailPage'
import { RegisterPage } from './pages/RegisterPage'
import { TagsPage } from './pages/TagsPage'
import { UserProfilePage } from './pages/UserProfilePage'
import { UsersPage } from './pages/UsersPage'

const NAV_ITEMS = [
  { to: '/', label: 'Home' },
  { to: '/tags', label: 'Tags' },
  { to: '/users', label: 'Users' },
  { to: '/leaderboard', label: 'Leaderboard' },
  { to: '/bookmarks', label: 'Bookmarks' },
]

const THEME_KEY = 'studentoverflow_theme'

function initialTheme(): 'light' | 'dark' {
  try {
    const stored = localStorage.getItem(THEME_KEY)
    if (stored === 'dark' || stored === 'light') {
      return stored
    }
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
  } catch {
    return 'light'
  }
}

function TopBar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [searchInput, setSearchInput] = useState('')
  const [theme, setTheme] = useState<'light' | 'dark'>(initialTheme)

  useEffect(() => {
    document.documentElement.classList.toggle('dark', theme === 'dark')
    try {
      localStorage.setItem(THEME_KEY, theme)
    } catch {
      // Storage unavailable (e.g. private mode); theme still applies this session.
    }
  }, [theme])

  const handleSearch = (event: React.FormEvent) => {
    event.preventDefault()
    const query = searchInput.trim()
    navigate(query ? `/?q=${encodeURIComponent(query)}` : '/')
  }

  const handleLogout = () => {
    logout()
    navigate('/')
  }

  return (
    <header className="sticky top-0 z-30 bg-slate-900 shadow">
      <div className="mx-auto flex w-full max-w-7xl flex-wrap items-center gap-3 px-4 py-2.5">
        <Link to="/" className="flex items-center gap-2 text-white">
          <span className="flex h-8 w-8 items-center justify-center rounded bg-orange-600 text-base font-bold">
            S
          </span>
          <span className="text-lg font-bold tracking-tight">
            Student<span className="text-orange-500">Overflow</span>
          </span>
        </Link>

        <form onSubmit={handleSearch} className="order-3 w-full sm:order-none sm:w-auto sm:flex-1 sm:max-w-xl sm:mx-auto">
          <input
            value={searchInput}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Search questions, subjects, doubts…"
            aria-label="Search questions"
            className="w-full rounded-md border border-slate-600 bg-slate-800 px-3 py-1.5 text-sm text-white placeholder-slate-400 outline-none focus:border-orange-500"
          />
        </form>

        <nav className="ml-auto flex items-center gap-3 text-sm sm:ml-0">
          <button
            type="button"
            aria-pressed={theme === 'dark'}
            aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
            onClick={() => setTheme((current) => (current === 'dark' ? 'light' : 'dark'))}
            className="rounded-md border border-slate-600 px-3 py-1.5 font-medium text-slate-200 hover:border-slate-400 hover:text-white"
          >
            {theme === 'dark' ? 'Light mode' : 'Dark mode'}
          </button>
          {user ? (
            <>
              <Link to={`/users/${user.id}`} className="font-medium text-slate-200 hover:text-white">
                {user.name}
              </Link>
              <span className="rounded-full bg-slate-700 px-2 py-0.5 text-xs font-semibold text-amber-300">
                {user.reputation} rep
              </span>
              <button
                type="button"
                onClick={handleLogout}
                className="rounded-md border border-slate-600 px-3 py-1.5 font-medium text-slate-200 hover:border-slate-400 hover:text-white"
              >
                Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="font-medium text-slate-200 hover:text-white">
                Login
              </Link>
              <Link
                to="/register"
                className="rounded-md bg-orange-600 px-3 py-1.5 font-semibold text-white hover:bg-orange-700"
              >
                Sign up
              </Link>
            </>
          )}
        </nav>
      </div>
    </header>
  )
}

function SideNav({ mobile = false }: { mobile?: boolean }) {
  const linkClass = ({ isActive }: { isActive: boolean }) =>
    mobile
      ? isActive
        ? 'shrink-0 rounded-full bg-orange-600 px-3 py-1.5 text-sm font-semibold text-white'
        : 'shrink-0 rounded-full border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700'
      : isActive
        ? 'block rounded-md border-r-4 border-orange-600 bg-orange-50 px-3 py-2 text-sm font-semibold text-orange-800'
        : 'block rounded-md px-3 py-2 text-sm font-medium text-slate-600 hover:bg-slate-100 hover:text-slate-900'

  return (
    <nav className={mobile ? 'flex gap-2 overflow-x-auto py-3 lg:hidden' : 'space-y-0.5'} aria-label="Primary">
      {NAV_ITEMS.map((item) => (
        <NavLink key={item.to} to={item.to} end={item.to === '/'} className={linkClass}>
          {item.label}
        </NavLink>
      ))}
    </nav>
  )
}

export default function App() {
  return (
    <div className="min-h-screen bg-slate-50">
      <TopBar />
      <div className="mx-auto flex w-full max-w-7xl gap-6 px-4">
        <aside className="sticky top-16 hidden h-fit w-48 shrink-0 pt-6 lg:block">
          <SideNav />
        </aside>
        <main className="min-w-0 flex-1 py-5">
          <SideNav mobile />
          <Routes>
            <Route path="/" element={<FeedPage />} />
            <Route path="/questions/:id" element={<QuestionDetailPage />} />
            <Route path="/tags" element={<TagsPage />} />
            <Route path="/users" element={<UsersPage />} />
            <Route path="/users/:id" element={<UserProfilePage />} />
            <Route path="/bookmarks" element={<BookmarksPage />} />
            <Route path="/leaderboard" element={<LeaderboardPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
          </Routes>
        </main>
      </div>
    </div>
  )
}
