import { useCallback, useEffect, useState } from 'react'

/**
 * Loads data and tracks loading and error state.
 * Wrap `loader` in useCallback (or pass a stable function) so it only re-runs when needed.
 */
export default function useAsync(loader) {
  const [version, setVersion] = useState(0)
  const [result, setResult] = useState({})

  useEffect(() => {
    let cancelled = false
    loader().then(
      (data) => !cancelled && setResult({ loader, version, data }),
      (error) => !cancelled && setResult({ loader, version, error }),
    )
    return () => {
      cancelled = true
    }
  }, [loader, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])

  return {
    data: result.data,
    error: result.error,
    loading: result.loader !== loader || result.version !== version,
    reload,
  }
}
