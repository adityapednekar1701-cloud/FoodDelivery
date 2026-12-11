import { useRef, useState } from "react";
import { restaurantService } from "../../services/restaurantService.js";
import { uploadImage } from "../../services/imageUploadService.js";
import { useAsync } from "../../hooks/useAsync.js";
import { money } from "../../utils/format.js";
import Pill from "../../components/Pill.jsx";

const blank = { name: "", description: "", price: "", veg: true, imageUrl: "" };

export default function MenuAdmin({ restaurant, run }) {
  const { data, reload } = useAsync(() => restaurantService.menu(restaurant.id), [restaurant.id]);
  const [form, setForm] = useState(blank);
  const [editId, setEditId] = useState(null);
  const [uploading, setUploading] = useState(false);
  const fileRef = useRef(null);

  const handleFile = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    await run(async () => {
      const url = await uploadImage(file);
      setForm((prev) => ({ ...prev, imageUrl: url }));
    }, "Image uploaded");
    setUploading(false);
    e.target.value = "";
  };

  const reset = () => {
    setEditId(null);
    setForm(blank);
    if (fileRef.current) fileRef.current.value = "";
  };

  const save = async (e) => {
    e.preventDefault();
    const body = { ...form, price: Number(form.price), imageUrl: form.imageUrl || null };
    const ok = await run(
      () => (editId ? restaurantService.updateItem(editId, body) : restaurantService.addItem(restaurant.id, body)),
      editId ? "Item updated" : "Item added"
    );
    if (ok) { reset(); reload(); }
  };

  const toggle = async (i) => { await run(() => restaurantService.setAvailability(i.id, !i.available)); reload(); };
  const del = async (i) => { if (await run(() => restaurantService.removeItem(i.id), "Item removed")) reload(); };

  return (
    <section style={{ marginBottom: 24 }}>
      <h2>Menu for {restaurant.name}</h2>
      <form className="filters" onSubmit={save}>
        <input className="input" placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        <input className="input" placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        <input className="input" type="number" min="0.01" step="0.01" placeholder="Price" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} required />
        <label className="muted" style={{ display: "flex", alignItems: "center", gap: 6 }}>
          <input type="checkbox" checked={form.veg} onChange={(e) => setForm({ ...form, veg: e.target.checked })} /> Veg
        </label>
        <label className="btn ghost" style={{ display: "inline-flex", alignItems: "center", gap: 6 }}>
          {uploading ? "Uploading..." : form.imageUrl ? "Change photo" : "Upload photo"}
          <input ref={fileRef} type="file" accept="image/*" hidden disabled={uploading} onChange={handleFile} />
        </label>
        {form.imageUrl && (
          <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
            <img src={form.imageUrl} alt="Preview" className="thumb" />
            <button type="button" className="btn ghost sm" onClick={() => setForm({ ...form, imageUrl: "" })}>✕</button>
          </div>
        )}
        <button className="btn" disabled={uploading}>{editId ? "Save item" : "Add item"}</button>
        {editId && <button type="button" className="btn ghost" onClick={reset}>Cancel</button>}
      </form>
      <div className="card">
        {data?.length === 0 && <div className="row muted">No items yet.</div>}
        {(data || []).map((i) => (
          <div className="row" key={i.id} style={{ flexWrap: "wrap" }}>
            {i.imageUrl ? <img src={i.imageUrl} alt={i.name} className="thumb" /> : <div className="thumb empty">🍲</div>}
            <div className="grow"><span className={`veg ${i.veg ? "" : "non"}`} /><strong>{i.name}</strong> · {money(i.price)}<div className="muted">{i.description}</div></div>
            <Pill tone={i.available ? "" : "closed"}>{i.available ? "Available" : "Unavailable"}</Pill>
            <button className="btn ghost sm" onClick={() => toggle(i)}>{i.available ? "Mark unavailable" : "Mark available"}</button>
            <button
              className="btn ghost sm"
              onClick={() => {
                setEditId(i.id);
                setForm({ name: i.name, description: i.description || "", price: i.price, veg: i.veg, imageUrl: i.imageUrl || "" });
              }}
            >
              Edit
            </button>
            <button className="btn ghost sm" onClick={() => del(i)}>Remove</button>
          </div>
        ))}
      </div>
    </section>
  );
}