import { Route, Routes } from 'react-router'
import RequireAuth from '@/features/auth/RequireAuth'
import Layout from '@/components/Layout'
import InvoicePage from '@/features/invoices/InvoicePage'
import InvoicesPage from '@/features/invoices/InvoicesPage'
import NewInvoicePage from '@/features/invoices/NewInvoicePage'
import DashboardPage from '@/features/dashboard/DashboardPage'
import LoginPage from '@/features/auth/LoginPage'
import NotFoundPage from './NotFoundPage'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<Layout />}>
          <Route index element={<DashboardPage />} />
          <Route path="invoices" element={<InvoicesPage />} />
          <Route path="invoices/new" element={<NewInvoicePage />} />
          <Route path="invoices/:id" element={<InvoicePage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  )
}
