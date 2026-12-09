import { useState } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router-dom';
import Navbar from './components/Navbar';
import ProtectedRoute from './components/ProtectedRoute';
import HomePage from './pages/HomePage';
import LookupPage from './pages/LookupPage';
import LoginPage from './pages/LoginPage';
import SignupPage from './pages/SignupPage';
import DashboardPage from './pages/DashboardPage';

export default function App() {
  const [, setAuthTick] = useState(0);
  const bumpAuth = () => setAuthTick((t) => t + 1);

  return (
    <BrowserRouter>
      <div className="app-shell">
        <Navbar onAuthChange={bumpAuth} />

        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/lookup" element={<LookupPage />} />
          <Route path="/login" element={<LoginPage onAuthChange={bumpAuth} />} />
          <Route path="/signup" element={<SignupPage onAuthChange={bumpAuth} />} />
          <Route
            path="/dashboard"
            element={
              <ProtectedRoute>
                <DashboardPage />
              </ProtectedRoute>
            }
          />
        </Routes>
      </div>
    </BrowserRouter>
  );
}
