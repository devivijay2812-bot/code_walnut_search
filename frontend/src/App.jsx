import { useEffect, useRef, useState } from 'react';

export default function App() {
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('');
  const [page, setPage] = useState(0);
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const controllerRef = useRef(null);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      if (controllerRef.current) controllerRef.current.abort();
      const controller = new AbortController();
      controllerRef.current = controller;
      setLoading(true);
      setError('');

      const params = new URLSearchParams({ q: query, category, page: String(page), size: '20' });
      fetch(`/api/products/search?${params}`, { signal: controller.signal })
        .then(async response => {
          const body = await response.json().catch(() => ({}));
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

    return () => window.clearTimeout(timer);
  }, [query, category, page]);

  return <main className="container py-4">
    <h1 className="h3 mb-4">Catalog Search</h1>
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
          <thead><tr><th>Name</th><th>Category</th><th className="text-end">Price</th></tr></thead>
          <tbody>{results.items.map(item => <tr key={item.id}>
            <td>{item.name}</td><td>{item.category}</td><td className="text-end">${(item.priceCents / 100).toFixed(2)}</td>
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
