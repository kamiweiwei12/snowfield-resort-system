import { useLayoutEffect, useRef } from 'react'
import { Outlet, useLocation, useMatches, useNavigationType } from 'react-router-dom'

export function PageFrame() {
  const { pathname, hash } = useLocation()
  const previousPath = useRef(pathname)
  const navigation = useNavigationType()
  const title = useMatches().at(-1)?.handle
  useLayoutEffect(() => {
    document.title = `${title} · Snowfield Resort`
    const changed = previousPath.current !== pathname
    previousPath.current = pathname
    if (!changed || hash || navigation === 'POP') return
    window.scrollTo(0, 0)
    const main = document.querySelector('main')
    if (main) {
      main.tabIndex = -1
      main.focus({ preventScroll: true })
    }
  }, [pathname, hash, navigation, title])
  return <Outlet />
}
