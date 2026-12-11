import { useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { restaurantService } from "../services/restaurantService.js";
import { orderService } from "../services/orderService.js";
import { useAsync } from "../hooks/useAsync.js";
import { useCart } from "../hooks/useCart.js";
import { money, newKey } from "../utils/format.js";
import ErrorMessage from "../components/ErrorMessage.jsx";
import Loading from "../components/Loading.jsx";
import Pill from "../components/Pill.jsx";

export default function MenuPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data, error, loading } = useAsync(
    async () => {
      const [restaurant, items] = await Promise.all([restaurantService.get(id), restaurantService.menu(id)]);
      return { restaurant, items };
    },
    [id]
  );
  const { cart, change, version } = useCart();
  const [address, setAddress] = useState("");
  const [placeErr, setPlaceErr] = useState("");
  const [busy, setBusy] = useState(false);
  // Same key for retries of the same cart; a new key once the cart changes
  const idemKey = useMemo(() => newKey(), [version]); // eslint-disable-line react-hooks/exhaustive-deps

  if (loading) return <Loading />;
  if (error) return <ErrorMessage message={error} />;
  const { restaurant, items } = data;

  const lines = items.filter((i) => cart[i.id]);
  const count = lines.reduce((s, i) => s + cart[i.id], 0);
  const total = lines.reduce((s, i) => s + i.price * cart[i.id], 0);

  async function place() {
    setPlaceErr(""); setBusy(true);
    try {
      await orderService.place(
        {
          restaurantId: restaurant.id,
          deliveryAddress: address.trim(),
          items: lines.map((i) => ({ menuItemId: i.id, quantity: cart[i.id] })),
        },
        idemKey
      );
      navigate("/orders");
    } catch (e) { setPlaceErr(e.message); }
    setBusy(false);
  }

  return (
    <>
      {restaurant.imageUrl && (<div className="banner hero"> <img src={restaurant.imageUrl} alt={restaurant.name} /></div>)}
      <h1>{restaurant.name}</h1>
      <p className="muted">{restaurant.cuisine} · {restaurant.address}</p>
      {!restaurant.open && <ErrorMessage message="This restaurant is closed, so orders can't be placed right now." />}
      {items.length === 0 && <p className="muted">This menu is empty.</p>}
      <div className="card">
        {items.map((i) => (
          <div className="row" key={i.id}>
            {i.imageUrl && <img src={i.imageUrl} alt={i.name} className="dish-img" loading="lazy" />}
            <div className="grow">
              <div><span className={`veg ${i.veg ? "" : "non"}`} /><strong>{i.name}</strong></div>
              <div className="muted">{i.description}</div>
              <div style={{ fontWeight: 700, marginTop: 4 }}>{money(i.price)}</div>
            </div>
            {i.available ? (
              <div className="qty">
                {cart[i.id] > 0 && (<><button onClick={() => change(i.id, -1)} aria-label="Remove one">−</button><span>{cart[i.id]}</span></>)}
                <button onClick={() => change(i.id, 1)} aria-label="Add one">+</button>
              </div>
            ) : <Pill tone="closed">Unavailable</Pill>}
          </div>
        ))}
      </div>
      {count > 0 && (
        <div className="cart-bar">
          <div className="cart-in">
            <input className="input" placeholder="Delivery address" maxLength={255} value={address} onChange={(e) => setAddress(e.target.value)} />
            <button className="btn" disabled={busy || !address.trim() || !restaurant.open} onClick={place}>
              Place order · {money(total)}
            </button>
            {placeErr && <div style={{ width: "100%" }}><ErrorMessage message={placeErr} /></div>}
          </div>
        </div>
      )}
    </>
  );
}
