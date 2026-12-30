import { useEffect, useRef, useState } from 'react';

export default function App() {
  const [session, setSession] = useState(null);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [loginError, setLoginError] = useState('');
  const [loggingIn, setLoggingIn] = useState(false);
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('');
  const [page, setPage] = useState(0);
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const controllerRef = useRef(null);

  useEffect(() => {
    if (!session) return undefined;
    const timer = window.setTimeout(() => {
      if (controllerRef.current) controllerRef.current.abort();
      const controller = new AbortController();
      controllerRef.current = controller;
      setLoading(true);
      setError('');

      const params = new URLSearchParams({ q: query, category, page: String(page), size: '20' });
      fetch(`/api/products/search?${params}`, {
        headers: { Authorization: `Bearer ${session.accessToken}` },
        signal: controller.signal
      })
        .then(async response => {
          if (controllerRef.current !== controller) return;
          const body = await response.json().catch(() => ({}));
            if (controllerRef.current !== controller) return;
          if (response.status === 401) {
            setSession(null);
            setLoginError('Your session has expired. Please sign in again.');
            return;
          }
          if (!response.ok) throw new Error(body.detail || body.message || 'Search failed');
          setResults(body);
        })
        .catch(reason => {
          if (reason.name !== 'AbortError') setError(reason.message || 'Search failed');
        })
        .finally(() => {
          if (controllerRef.current === controller) setLoading(false);
        });
    }, 300);

    return () => {
      window.clearTimeout(timer);
      if (controllerRef.current) controllerRef.current.abort();
    };
  }, [session, query, category, page]);

  async function submitLogin(event) {
    event.preventDefault();
    setLoggingIn(true);
    setLoginError('');
    try {
      const response = await fetch('/api/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password })
      });
      const body = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error(body.detail || body.message || 'Sign-in failed');
      setSession({ accessToken: body.accessToken, role: body.role });
      setPassword('');
      setPage(0);
    } catch (reason) {
      setLoginError(reason.message || 'Sign-in failed');
    } finally {
      setLoggingIn(false);
    }
  }

  function signOut() {
    if (controllerRef.current) controllerRef.current.abort();
    setSession(null);
    setResults(null);
    setError('');
  }

  async function hideProduct(id) {
    setError('');
    try {
      const response = await fetch(`/api/products/${encodeURIComponent(id)}/visibility`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${session.accessToken}` },
        body: JSON.stringify({ active: false })
      });
      if (response.status === 401) {
        setSession(null);
        setLoginError('Your session has expired. Please sign in again.');
        return;
      }
      if (response.status === 403) throw new Error('You do not have permission to hide products');
      if (!response.ok) throw new Error('Unable to hide product');
      setResults(current => current ? {
        ...current,
        items: current.items.filter(item => item.id !== id),
        total: Math.max(0, current.total - 1)
      } : current);
    } catch (reason) {
      setError(reason.message || 'Unable to hide product');
    }
  }

  if (!session) {
    return <main className="container py-5" style={{ maxWidth: '440px' }}>
      <h1 className="h3 mb-4">Catalog Search</h1>
      <form onSubmit={submitLogin}>
        <div className="mb-3">
          <label className="form-label" htmlFor="username">Username</label>
          <input id="username" className="form-control" value={username}
            onChange={event => setUsername(event.target.value)} autoComplete="username" required />
        </div>
        <div className="mb-3">
          <label className="form-label" htmlFor="password">Password</label>
          <input id="password" type="password" className="form-control" value={password}
            onChange={event => setPassword(event.target.value)} autoComplete="current-password" required />
        </div>
        {loginError && <div className="alert alert-danger" role="alert">{loginError}</div>}
        <button className="btn btn-primary w-100" type="submit" disabled={loggingIn}>
          {loggingIn ? 'Signing in...' : 'Sign in'}
        </button>
      </form>
    </main>;
  }

  return <main className="container py-4">
    <header className="d-flex justify-content-between align-items-center border-bottom pb-3 mb-4">
      <h1 className="h3 mb-0">Catalog Search</h1>
      <div className="d-flex align-items-center gap-3">
        <span className="badge text-bg-secondary">{session.role}</span>
        <button className="btn btn-outline-secondary btn-sm" type="button" onClick={signOut}>Sign out</button>
      </div>
    </header>
    <div className="row g-3 mb-4">
      <div className="col-md-8">
        <label className="form-label" htmlFor="query">Name prefix</label>
        <input id="query" className="form-control" value={query} onChange={event => { setQuery(event.target.value); setPage(0); }} placeholder="Search names" />
      </div>
      <div className="col-md-4">
        <label className="form-label" htmlFor="category">Category</label>
        <select id="category" className="form-select" value={category} onChange={event => { setCategory(event.target.value); setPage(0); }}>
          <option value="">All categories</option>
          <option value="TOOLS">Tools</option>
          <option value="OFFICE">Office</option>
          <option value="ELECTRONICS">Electronics</option>
        </select>
      </div>
    </div>

    {error && <div className="alert alert-danger" role="alert">{error}</div>}
    {loading && <div className="text-secondary mb-3" role="status">Loading products...</div>}

    {!loading && results?.items?.length === 0 && <div className="border rounded p-4 text-center text-secondary">No products found.</div>}

    {results?.items?.length > 0 && <>
      <div className="d-flex justify-content-between mb-2">
        <span className="text-secondary">{results.total} result{results.total === 1 ? '' : 's'}</span>
        <span className="text-secondary">Page {results.page + 1} of {results.totalPages}</span>
      </div>
      <div className="table-responsive">
        <table className="table align-middle">
          <thead><tr><th>Name</th><th>Category</th><th className="text-end">Price</th>{session.role === 'ADMIN' && <th><span className="visually-hidden">Actions</span></th>}</tr></thead>
          <tbody>{results.items.map(item => <tr key={item.id}>
            <td>{item.name}</td><td>{item.category}</td><td className="text-end">${(item.priceCents / 100).toFixed(2)}</td>
            {session.role === 'ADMIN' && <td className="text-end"><button className="btn btn-sm btn-outline-danger" type="button" onClick={() => hideProduct(item.id)}>Hide</button></td>}
          </tr>)}</tbody>
        </table>
      </div>
      <nav className="d-flex justify-content-between" aria-label="Search pagination">
        <button className="btn btn-outline-primary" type="button" disabled={page === 0 || loading} onClick={() => setPage(value => value - 1)}>Previous</button>
        <button className="btn btn-outline-primary" type="button" disabled={page + 1 >= results.totalPages || loading} onClick={() => setPage(value => value + 1)}>Next</button>
      </nav>
    </>}
  </main>;
}
