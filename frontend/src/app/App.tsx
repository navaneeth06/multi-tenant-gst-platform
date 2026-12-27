import { Route, Routes } from 'react-router'
import RequireAuth from '@/features/auth/RequireAuth'
import RequirePermission from '@/features/auth/RequirePermission'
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
          <Route element={<RequirePermission permission="invoice:view" />}>
            <Route path="invoices" element={<InvoicesPage />} />
            <Route path="invoices/:id" element={<InvoicePage />} />
          </Route>
          <Route element={<RequirePermission permission="invoice:add" />}>
            <Route path="invoices/new" element={<NewInvoicePage />} />
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  )
}
