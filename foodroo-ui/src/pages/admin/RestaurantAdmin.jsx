import { useRef, useState } from "react";
import { restaurantService } from "../../services/restaurantService.js";
import { uploadImage } from "../../services/imageUploadService.js";
import { useAsync } from "../../hooks/useAsync.js";
import Pill from "../../components/Pill.jsx";

const blank = { name: "", cuisine: "", city: "", address: "", imageUrl: "" };
const TEXT_FIELDS = ["name", "cuisine", "city", "address"];

export default function RestaurantAdmin({ run, onSelect, selectedId }) {
  const { data, reload } = useAsync(() => restaurantService.list(), []);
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
    const payload = { ...form, imageUrl: form.imageUrl || null };
    const ok = await run(
      () => (editId ? restaurantService.update(editId, payload) : restaurantService.create(payload)),
      editId ? "Restaurant updated" : "Restaurant created"
    );
    if (ok) {
      if (editId && selectedId === editId) onSelect({ id: editId, ...payload });
      reset();
      reload();
    }
  };

  const toggle = async (r) => { await run(() => restaurantService.setOpen(r.id, !r.open)); reload(); };
  const del = async (r) => {
    if (!window.confirm(`Delete ${r.name} and its menu?`)) return;
    if (await run(() => restaurantService.remove(r.id), "Restaurant deleted")) {
      if (selectedId === r.id) onSelect(null);
      reload();
    }
  };

  return (
    <section style={{ marginBottom: 24 }}>
      <h2>{editId ? "Edit restaurant" : "Add a restaurant"}</h2>
      <form className="filters" onSubmit={save}>
        {TEXT_FIELDS.map((k) => (
          <input
            key={k}
            className="input"
            placeholder={k[0].toUpperCase() + k.slice(1)}
            value={form[k]}
            onChange={(e) => setForm({ ...form, [k]: e.target.value })}
            required
          />
        ))}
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
        <button className="btn" disabled={uploading}>{editId ? "Save changes" : "Create"}</button>
        {editId && <button type="button" className="btn ghost" onClick={reset}>Cancel</button>}
      </form>
      <p className="muted">New restaurants start closed. Open one so customers can order.</p>
      <div className="card">
        {data?.length === 0 && <div className="row muted">No restaurants yet.</div>}
        {(data || []).map((r) => (
          <div className="row" key={r.id} style={{ flexWrap: "wrap" }}>
            {r.imageUrl ? <img src={r.imageUrl} alt={r.name} className="thumb" /> : <div className="thumb empty">🍽️</div>}
            <div className="grow"><strong>{r.name}</strong><div className="muted">{r.cuisine} · {r.city}</div></div>
            <Pill tone={r.open ? "" : "closed"}>{r.open ? "Open" : "Closed"}</Pill>
            <button className="btn ghost sm" onClick={() => toggle(r)}>{r.open ? "Close" : "Open"}</button>
            <button
              className="btn ghost sm"
              onClick={() => {
                setEditId(r.id);
                setForm({ name: r.name, cuisine: r.cuisine, city: r.city, address: r.address, imageUrl: r.imageUrl || "" });
              }}
            >
              Edit
            </button>
            <button className="btn sm" onClick={() => onSelect(r)}>Menu</button>
            <button className="btn ghost sm" onClick={() => del(r)}>Delete</button>
          </div>
        ))}
      </div>
    </section>
  );
}