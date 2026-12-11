import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { restaurantService } from "../services/restaurantService.js";
import { useAsync } from "../hooks/useAsync.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import Loading from "../components/Loading.jsx";
import Pill from "../components/Pill.jsx";

export default function RestaurantsPage() {
  const navigate = useNavigate();
  const [city, setCity] = useState("");
  const [cuisine, setCuisine] = useState("");
  const [applied, setApplied] = useState({ city: "", cuisine: "" });
  const { data, error, loading } = useAsync(() => restaurantService.list(applied), [applied]);

  return (
    <>
      <h1>Restaurants near you</h1>
      <form className="filters" onSubmit={(e) => { e.preventDefault(); setApplied({ city, cuisine }); }}>
        <input className="input" placeholder="City" value={city} onChange={(e) => setCity(e.target.value)} />
        <input className="input" placeholder="Cuisine" value={cuisine} onChange={(e) => setCuisine(e.target.value)} />
        <button className="btn">Search</button>
      </form>
      <ErrorMessage message={error} />
      {loading && <Loading />}
      {data?.length === 0 && <p className="muted">No restaurants match. Try a different city or cuisine.</p>}
      <div className="grid">
        {(data || []).map((r) => (
          <div key={r.id} className="card click" onClick={() => navigate(`/restaurants/${r.id}`)}>
           <div className="banner">{r.imageUrl ? <img src={r.imageUrl} alt={r.name} loading="lazy" /> : "🍽️"}</div>
           <div className="card-body">
              <h2>{r.name}</h2>
              <div className="muted">{r.cuisine} · {r.city}</div>
              <div style={{ marginTop: 10 }}><Pill tone={r.open ? "" : "closed"}>{r.open ? "Open now" : "Closed"}</Pill></div>
            </div>
          </div>
        ))}
      </div>
    </>
  );
}
