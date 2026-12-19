import { Routes, Route, Link } from 'react-router-dom';
import Layout from './components/Layout';
import ProtectedRoute from './auth/ProtectedRoute';
import Home from './pages/Home';
import JobDetail from './pages/JobDetail';
import PostJob from './pages/PostJob';
import Login from './pages/Login';
import Register from './pages/Register';
import MyApplications from './pages/MyApplications';
import Profile from './pages/Profile';
import PosterDashboard from './pages/PosterDashboard';
import JobApplicants from './pages/JobApplicants';
import AdminDashboard from './pages/AdminDashboard';

function NotFound() {
  return (
    <div className="container narrow empty">
      <div className="empty-emoji">🧭</div>
      <h2>Page not found</h2>
      <Link to="/" className="btn btn-primary">
        Back to jobs
      </Link>
    </div>
  );
}

export default function App() {
  return (
    <Layout>
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/jobs/:id" element={<JobDetail />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />

        <Route
          path="/applications"
          element={
            <ProtectedRoute roles={['USER']}>
              <MyApplications />
            </ProtectedRoute>
          }
        />
        <Route
          path="/profile"
          element={
            <ProtectedRoute roles={['USER']}>
              <Profile />
            </ProtectedRoute>
          }
        />
        <Route
          path="/post"
          element={
            <ProtectedRoute roles={['POSTER', 'ADMIN']}>
              <PostJob />
            </ProtectedRoute>
          }
        />
        <Route
          path="/poster"
          element={
            <ProtectedRoute roles={['POSTER', 'ADMIN']}>
              <PosterDashboard />
            </ProtectedRoute>
          }
        />
        <Route
          path="/jobs/:id/applicants"
          element={
            <ProtectedRoute roles={['POSTER', 'ADMIN']}>
              <JobApplicants />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin"
          element={
            <ProtectedRoute roles={['ADMIN']}>
              <AdminDashboard />
            </ProtectedRoute>
          }
        />

        <Route path="*" element={<NotFound />} />
      </Routes>
    </Layout>
  );
}
