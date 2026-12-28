import { createBrowserRouter } from 'react-router'
import Layout from '@/components/Layout'
import LoginPage from '@/features/auth/LoginPage'
import RequireAuth from '@/features/auth/RequireAuth'
import RequirePermission from '@/features/auth/RequirePermission'
import { EditCustomerPage, NewCustomerPage } from '@/features/customers/CustomerFormPage'
import CustomersPage from '@/features/customers/CustomersPage'
import DashboardPage from '@/features/dashboard/DashboardPage'
import InvoicePage from '@/features/invoices/InvoicePage'
import InvoicesPage from '@/features/invoices/InvoicesPage'
import NewInvoicePage from '@/features/invoices/NewInvoicePage'
import ErrorPage from './ErrorPage'
import NotFoundPage from './NotFoundPage'

export const router = createBrowserRouter([
  { path: '/login', element: <LoginPage />, errorElement: <ErrorPage /> },
  {
    element: <RequireAuth />,
    errorElement: <ErrorPage />,
    children: [
      {
        element: <Layout />,
        children: [
          {
            // Errors inside a page show in the layout, so the sidebar stays usable.
            errorElement: <ErrorPage />,
            children: [
              { index: true, element: <DashboardPage /> },
              {
                element: <RequirePermission permission="invoice:view" />,
                children: [
                  { path: 'invoices', element: <InvoicesPage /> },
                  { path: 'invoices/:id', element: <InvoicePage /> },
                ],
              },
              {
                element: <RequirePermission permission="invoice:add" />,
                children: [{ path: 'invoices/new', element: <NewInvoicePage /> }],
              },
              {
                element: <RequirePermission permission="customer:view" />,
                children: [{ path: 'customers', element: <CustomersPage /> }],
              },
              {
                element: <RequirePermission permission="customer:add" />,
                children: [{ path: 'customers/new', element: <NewCustomerPage /> }],
              },
              {
                element: <RequirePermission permission="customer:edit" />,
                children: [{ path: 'customers/:id', element: <EditCustomerPage /> }],
              },
              { path: '*', element: <NotFoundPage /> },
            ],
          },
        ],
      },
    ],
  },
])
