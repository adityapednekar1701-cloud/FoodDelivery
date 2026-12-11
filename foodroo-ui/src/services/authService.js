import { http } from "./http.js";

export const authService = {
  register: ({ userName, userEmail, userPassword }) =>
    http("/auth/register", { method: "POST", auth: false, body: { userName, userEmail, userPassword } }),
  login: (userEmail, userPassword) =>
    http("/auth/login", { method: "POST", auth: false, body: { userEmail, userPassword } }), // -> { token }
};
