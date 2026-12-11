# foodroo-ui

React (Vite) frontend for the FoodDelivery microservices. Every call goes through the API gateway.

    npm install
    npm run dev        # http://localhost:5173

Start Eureka, all services and the gateway (8080) first.

## 1. Talking to the gateway
Default (`.env` has `VITE_API_BASE_URL=` empty): the browser calls the Vite dev server, which proxies `/auth`, `/users`
and `/api` to the gateway on :8080. No backend change is needed.

Direct mode (optional): set `VITE_API_BASE_URL=http://localhost:8080` in `.env`, paste `gateway-cors.properties` into the
gateway's `application.properties`, and restart the gateway. Restart `npm run dev` after editing `.env`.

## 2. Debugging failed calls
Open DevTools. Every request logs `[API] METHOD url -> status` (Console, "Verbose" level on) and shows in the Network tab.
Status 0 / "Cannot reach the API gateway" = gateway down or CORS missing.

## 3. Making an admin
Registration creates CUSTOMER only. Promote in MySQL, then log in again:

    UPDATE user_db.users SET role = 'ADMIN' WHERE user_email = 'you@example.com';

## Structure
    src/
      config.js                 API base URL
      services/                 one file per backend service + http.js (fetch wrapper, token, logging)
      context/AuthContext.jsx   login / register / logout / role from JWT
      hooks/                    useAsync (load + error state), useCart
      components/               Navbar, ProtectedRoute, Pill, ErrorMessage, Loading
      pages/                    Auth, Restaurants, Menu, Orders, Payments, Notifications, Account
      pages/admin/              Admin page + restaurant, menu and order-status managers
      utils/format.js           money, dates, labels, idempotency keys

## Endpoint map
| UI | Call |
|---|---|
| Sign up / log in | POST /auth/register, POST /auth/login |
| Account | GET /users/me |
| Browse | GET /api/restaurants?city&cuisine, GET /api/restaurants/{id} |
| Menu | GET /api/restaurants/{id}/menu-items |
| Place order | POST /api/orders (Idempotency-Key) |
| Pay / cancel | POST /api/orders/{id}/pay?method= (Idempotency-Key), POST /api/orders/{id}/cancel |
| Orders | GET /api/orders |
| Payments | GET /api/payments |
| Alerts | GET /api/notifications?unread, PATCH /api/notifications/{id}/read, GET /api/notifications/unread-count |
| Admin | restaurants and menu-items writes, PATCH /api/orders/{id}/status |
