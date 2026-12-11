import { http } from "./http.js";

export const userService = { me: () => http("/users/me") };
