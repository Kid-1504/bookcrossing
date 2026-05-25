import { createBrowserRouter } from 'react-router-dom'
import { AppLayout } from './layout/AppLayout'
import { RequireAuth, RequireModerator } from './routing/guards'
import { AppDashboardPage } from '../pages/AppDashboardPage'
import { BookDetailPage } from '../pages/BookDetailPage'
import { BookFormPage } from '../pages/BookFormPage'
import { CatalogPage } from '../pages/CatalogPage'
import { HomePage } from '../pages/HomePage'
import { LoginPage } from '../pages/LoginPage'
import { ModeratorPage } from '../pages/ModeratorPage'
import { IncomingRequestsPage } from '../pages/IncomingRequestsPage'
import { MyBooksPage } from '../pages/MyBooksPage'
import { OutgoingRequestsPage } from '../pages/OutgoingRequestsPage'
import { ProfilePage } from '../pages/ProfilePage'
import { RequestDetailPage } from '../pages/RequestDetailPage'
import { SignUpPage } from '../pages/SignUpPage'
import { TransactionDetailPage } from '../pages/TransactionDetailPage'
import { TransactionsPage } from '../pages/TransactionsPage'
import { NotificationsPage } from '../pages/NotificationsPage'

export const router = createBrowserRouter([
  {
    path: '/',
    element: <AppLayout />,
    children: [
      {
        index: true,
        element: <HomePage />,
      },
      {
        path: 'login',
        element: <LoginPage />,
      },
      {
        path: 'signup',
        element: <SignUpPage />,
      },
      {
        element: <RequireAuth />,
        children: [
          {
            path: 'profile',
            element: <ProfilePage />,
          },
          {
            path: 'books/new',
            element: <BookFormPage />,
          },
          {
            path: 'books/:bookId/edit',
            element: <BookFormPage />,
          },
          {
            path: 'books/:bookId',
            element: <BookDetailPage />,
          },
          {
            path: 'books',
            element: <CatalogPage />,
          },
          {
            path: 'my-books',
            element: <MyBooksPage />,
          },
          {
            path: 'requests/incoming',
            element: <IncomingRequestsPage />,
          },
          {
            path: 'requests/outgoing',
            element: <OutgoingRequestsPage />,
          },
          {
            path: 'requests/:requestId',
            element: <RequestDetailPage />,
          },
          {
            path: 'notifications',
            element: <NotificationsPage />,
          },
          {
            path: 'transactions',
            element: <TransactionsPage />,
          },
          {
            path: 'transactions/:transactionId',
            element: <TransactionDetailPage />,
          },
          {
            path: 'app',
            element: <AppDashboardPage />,
          },
          {
            element: <RequireModerator />,
            children: [
              {
                path: 'moderator',
                element: <ModeratorPage />,
              },
            ],
          },
        ],
      },
    ],
  },
])
