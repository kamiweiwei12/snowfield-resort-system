import { lazy } from 'react'

export const AdminLayout = lazy(() => import('../layouts/AdminLayout').then((module) => ({ default: module.AdminLayout })))
export const AdminLoginPage = lazy(() => import('../pages/AuthPage').then((module) => ({ default: module.AdminLoginPage })))
export const SiteLayout = lazy(() => import('../layouts/SiteLayout').then((module) => ({ default: module.SiteLayout })))
export const ForbiddenPage = lazy(() => import('../pages/ForbiddenPage').then((module) => ({ default: module.ForbiddenPage })))
export const FoundationPage = lazy(() => import('../pages/FoundationPage').then((module) => ({ default: module.FoundationPage })))
export const LoginPage = lazy(() => import('../pages/AuthPage').then((module) => ({ default: module.LoginPage })))
export const NotFoundPage = lazy(() => import('../pages/NotFoundPage').then((module) => ({ default: module.NotFoundPage })))
export const RoutePlaceholderPage = lazy(() => import('../pages/RoutePlaceholderPage').then((module) => ({ default: module.RoutePlaceholderPage })))
export const RegisterPage = lazy(() => import('../pages/AuthPage').then((module) => ({ default: module.RegisterPage })))
