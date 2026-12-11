import { http, qs } from "./http.js";

export const restaurantService = {
  list: ({ city, cuisine } = {}) => http(`/api/restaurants${qs({ city, cuisine })}`),
  get: (id) => http(`/api/restaurants/${id}`),
  create: (body) => http("/api/restaurants", { method: "POST", body }),            // admin
  update: (id, body) => http(`/api/restaurants/${id}`, { method: "PUT", body }),   // admin
  setOpen: (id, open) => http(`/api/restaurants/${id}/status${qs({ open })}`, { method: "PATCH" }), // admin
  remove: (id) => http(`/api/restaurants/${id}`, { method: "DELETE" }),            // admin

  menu: (restaurantId) => http(`/api/restaurants/${restaurantId}/menu-items`),
  addItem: (restaurantId, body) => http(`/api/restaurants/${restaurantId}/menu-items`, { method: "POST", body }), // admin
  updateItem: (id, body) => http(`/api/menu-items/${id}`, { method: "PUT", body }),                              // admin
  setAvailability: (id, available) => http(`/api/menu-items/${id}/availability${qs({ available })}`, { method: "PATCH" }), // admin
  removeItem: (id) => http(`/api/menu-items/${id}`, { method: "DELETE" }),                                       // admin
};
