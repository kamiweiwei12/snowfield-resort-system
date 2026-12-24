import { lazy } from 'react'

export const AdminResourcesPage = lazy(() => import('../pages/AdminResourcesPage').then(module => ({ default: module.AdminResourcesPage })))
export const AdminCalendarPage = lazy(() => import('../pages/AdminCalendarPage').then(module => ({ default: module.AdminCalendarPage })))
export const AdminPricePage = lazy(() => import('../pages/AdminPricePage').then(module => ({ default: module.AdminPricePage })))

export const AdminOrdersPage = lazy(() => import('../pages/AdminOrdersPage').then((module) => ({ default: module.AdminOrdersPage })))

export const AdminLayout = lazy(() => import('../layouts/AdminLayout').then((module) => ({ default: module.AdminLayout })))
export const AdminLoginPage = lazy(() => import('../pages/AuthPage').then((module) => ({ default: module.AdminLoginPage })))
export const CheckoutPage = lazy(() => import('../pages/CheckoutPage').then((module) => ({ default: module.CheckoutPage })))
export const SiteLayout = lazy(() => import('../layouts/SiteLayout').then((module) => ({ default: module.SiteLayout })))
export const ForbiddenPage = lazy(() => import('../pages/ForbiddenPage').then((module) => ({ default: module.ForbiddenPage })))
export const FoundationPage = lazy(() => import('../pages/FoundationPage').then((module) => ({ default: module.FoundationPage })))
export const LoginPage = lazy(() => import('../pages/AuthPage').then((module) => ({ default: module.LoginPage })))
export const MyOrdersPage = lazy(() => import('../pages/MyOrdersPage').then((module) => ({ default: module.MyOrdersPage })))
export const NotFoundPage = lazy(() => import('../pages/NotFoundPage').then((module) => ({ default: module.NotFoundPage })))
export const OrderDetailPage = lazy(() => import('../pages/OrderDetailPage').then((module) => ({ default: module.OrderDetailPage })))
export const PaymentPage = lazy(() => import('../pages/PaymentPage').then((module) => ({ default: module.PaymentPage })))
export const RoutePlaceholderPage = lazy(() => import('../pages/RoutePlaceholderPage').then((module) => ({ default: module.RoutePlaceholderPage })))
export const RegisterPage = lazy(() => import('../pages/AuthPage').then((module) => ({ default: module.RegisterPage })))
export const StayDetailPage = lazy(() => import('../pages/StayDetailPage').then((module) => ({ default: module.StayDetailPage })))
export const StayListPage = lazy(() => import('../pages/StayListPage').then((module) => ({ default: module.StayListPage })))

export const OverviewPage = lazy(() => import('../pages/OverviewPage').then(module => ({ default: module.OverviewPage })))
export const WinterPage = lazy(() => import('../pages/WinterPage').then(module => ({ default: module.WinterPage })))
export const VerificationPage = lazy(() => import('../pages/VerificationPage').then(module => ({ default: module.VerificationPage })))
export const EquipmentDeskPage = lazy(() => import('../pages/EquipmentDeskPage').then(module => ({ default: module.EquipmentDeskPage })))
