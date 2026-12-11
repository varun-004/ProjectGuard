import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ActiveProjectProvider } from './context/ActiveProjectContext';
import Navbar from './components/Navbar';
import Landing from './pages/Landing';
import Login from './pages/Login';
import Register from './pages/Register';
import Dashboard from './pages/Dashboard';
import StudentProfile from './pages/StudentProfile';
import Assessments from './pages/Assessments';
import ProjectRecommendations from './pages/ProjectRecommendations';
import AdminDashboard from './pages/AdminDashboard';
import MlDatasetManagement from './pages/MlDatasetManagement';
import MlModelManagement from './pages/MlModelManagement';
import ProjectFeasibilityPredictor from './pages/ProjectFeasibilityPredictor';
import ProjectRiskDashboard from './pages/ProjectRiskDashboard';
import AdminRiskOverview from './pages/AdminRiskOverview';
import ProjectPlanningRoadmap from './pages/ProjectPlanningRoadmap';
import TeamCollaboration from './pages/TeamCollaboration';
import LearningAssistant from './pages/LearningAssistant';
import ProjectQualityDefense from './pages/ProjectQualityDefense';
import PlatformAdmin from './pages/PlatformAdmin';
import ChangeImpactAnalysis from './pages/ChangeImpactAnalysis';
import TraceabilityMatrix from './pages/TraceabilityMatrix';
import ProjectReadinessReport from './pages/ProjectReadinessReport';
import ProtectedRoute from './components/ProtectedRoute';
import OAuth2RedirectHandler from './pages/OAuth2RedirectHandler';

function App() {
  return (
    <AuthProvider>
      <ActiveProjectProvider>
        <Router>
          <div className="min-h-screen flex flex-col">
          <Navbar />
          <main className="flex-1 w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
            <Routes>
              {/* Public Routes */}
              <Route path="/" element={<Landing />} />
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />
              <Route path="/oauth2/redirect" element={<OAuth2RedirectHandler />} />
              
              {/* Shared Authenticated Routes */}
              <Route element={<ProtectedRoute />}>
                <Route path="/dashboard" element={<Dashboard />} />
                <Route path="/predict" element={<ProjectFeasibilityPredictor />} />
                <Route path="/risks" element={<ProjectRiskDashboard />} />
                <Route path="/risks/:projectId" element={<ProjectRiskDashboard />} />
                <Route path="/roadmap" element={<ProjectPlanningRoadmap />} />
                <Route path="/roadmap/:projectId" element={<ProjectPlanningRoadmap />} />
                <Route path="/projects/:projectId/roadmap" element={<ProjectPlanningRoadmap />} />
                <Route path="/teams" element={<TeamCollaboration />} />
              </Route>

              {/* Student-Only Routes (redirect admins cleanly to /admin) */}
              <Route element={<ProtectedRoute allowedRoles={['STUDENT', 'ROLE_STUDENT']} redirectTo="/admin" />}>
                <Route path="/profile" element={<StudentProfile />} />
                <Route path="/assessments" element={<Assessments />} />
                <Route path="/recommendations" element={<ProjectRecommendations />} />
                <Route path="/learning" element={<LearningAssistant />} />
                <Route path="/changes" element={<ChangeImpactAnalysis />} />
                <Route path="/traceability" element={<TraceabilityMatrix />} />
                <Route path="/quality" element={<ProjectQualityDefense />} />
                <Route path="/readiness" element={<ProjectReadinessReport />} />
              </Route>

              {/* Admin-Only Routes */}
              <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'ROLE_ADMIN']} redirectTo="/dashboard" />}>
                <Route path="/admin" element={<AdminDashboard />} />
                <Route path="/admin/ml-dataset" element={<MlDatasetManagement />} />
                <Route path="/ml-dataset" element={<MlDatasetManagement />} />
                <Route path="/admin/ml-model" element={<MlModelManagement />} />
                <Route path="/ml-model" element={<MlModelManagement />} />
                <Route path="/admin/risks" element={<AdminRiskOverview />} />
                <Route path="/admin/platform" element={<PlatformAdmin />} />
              </Route>
              
              {/* Fallback */}
              <Route path="*" element={<Navigate to="/dashboard" replace />} />
            </Routes>
          </main>
        </div>
        </Router>
      </ActiveProjectProvider>
    </AuthProvider>
  );
}

export default App;
