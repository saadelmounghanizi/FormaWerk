# API catalogue

All portal calls use http://localhost:7000. JSON envelope: `{code, message, data}`. Login is open. All other business routes require a Bearer JWT; internal financial/material writes also require the authenticated Work Order service caller and cannot be invoked directly by portal users. OPTIONS requests are permitted for configured local origins.

|Method|Gateway path|Controller|
|---|---|---|
|POST|`/service-dealer/auth/login`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|GET|`/service-dealer/dealer/{id}`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|GET|`/service-dealer/dealer/{id}/deposit`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|GET|`/service-dealer/dealer/{id}/invoices`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|POST|`/service-dealer/dealer/deposit/record`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|POST|`/service-dealer/dealer/deposit/refund`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|POST|`/service-dealer/dealer/deposit/forfeit`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|POST|`/service-dealer/dealer/invoice`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|POST|`/service-dealer/dealer/users`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|GET|`/service-dealer/dealer`|`service-dealer/src/main/java/com/formawerk/dealer/web/DealerController.java`|
|GET|`/service-catalog/catalog/templates`|`service-catalog/src/main/java/com/formawerk/catalog/web/CatalogController.java`|
|GET|`/service-catalog/catalog/templates/{code}`|`service-catalog/src/main/java/com/formawerk/catalog/web/CatalogController.java`|
|POST|`/service-catalog/catalog/configure`|`service-catalog/src/main/java/com/formawerk/catalog/web/CatalogController.java`|
|POST|`/service-catalog/catalog/quote`|`service-catalog/src/main/java/com/formawerk/catalog/web/CatalogController.java`|
|GET|`/service-catalog/catalog/lb/port`|`service-catalog/src/main/java/com/formawerk/catalog/web/CatalogController.java`|
|GET|`/service-catalog/catalog/rates`|`service-catalog/src/main/java/com/formawerk/catalog/web/CatalogController.java`|
|GET|`/service-material/material/inventory`|`service-material/src/main/java/com/formawerk/material/web/MaterialController.java`|
|GET|`/service-material/material/availability`|`service-material/src/main/java/com/formawerk/material/web/MaterialController.java`|
|POST|`/service-material/material/reserve`|`service-material/src/main/java/com/formawerk/material/web/MaterialController.java`|
|POST|`/service-material/material/release`|`service-material/src/main/java/com/formawerk/material/web/MaterialController.java`|
|POST|`/service-material/material/issue`|`service-material/src/main/java/com/formawerk/material/web/MaterialController.java`|
|POST|`/service-material/material/finish`|`service-material/src/main/java/com/formawerk/material/web/MaterialController.java`|
|GET|`/service-material/material/movements`|`service-material/src/main/java/com/formawerk/material/web/MaterialController.java`|
|POST|`/service-workorder/assistant/chat`|`service-workorder/src/main/java/com/formawerk/workorder/web/AssistantController.java`|
|GET|`/service-workorder/governance/instances`|`service-workorder/src/main/java/com/formawerk/workorder/web/DiscoveryController.java`|
|POST|`/service-workorder/quotes`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/orders`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|GET|`/service-workorder/orders`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|GET|`/service-workorder/orders/{id}`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/orders/{id}/release`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/orders/{id}/cancel`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/orders/{id}/amend`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/orders/{id}/milestone`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/orders/{id}/quality`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/orders/{id}/ship`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|GET|`/service-workorder/lines/{date}`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|POST|`/service-workorder/lines/{id}/capacity`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|
|GET|`/service-workorder/orders/degrade/{fail}`|`service-workorder/src/main/java/com/formawerk/workorder/web/OrderController.java`|

## Business codes

0 success; 40001 invalid/incomplete configuration or transition; 40101 missing/invalid/expired authentication; 40301 role or dealership denied; 40901 material shortage; 40902 no slot; 40903 insufficient deposit; 40904 amendment closed; 40905 expired quote; 42901 rate limited; 50301 unavailable downstream.

## Core payloads

Login: `{ "phone": "13900000001", "password": "<documented demo password>" }`.

Specification: `{ "templateCode":"TABLE", "length":180, "width":90, "height":75, "options":{"finish":"oak","legs":"black","upholstery":"none"}, "serviceLevel":"STANDARD", "zone":"LOCAL", "line":"A", "workDate":"YYYY-MM-DD" }`. Select a current/future date in the seeded 90-day window.

Create a quote using POST /service-workorder/quotes. Place the returned quote using POST /service-workorder/orders with `{ "quoteId":"Q-..." }`. The order response includes an `order.ID`, which identifies later workflow calls.

Milestone: `{ "action":"assembly|cutting|packing|rework-complete", "note":"..." }`. Quality: `{ "passed":true, "note":"..." }`. Shipping: `{ "action":"ship|install|settle", "note":"..." }`. Capacity: `{ "capacity":8 }`.

Assistant: `{ "message":"...", "language":"en|zh-CN", "orderId":"optional authorized order" }`.

Configuration mutation is an operations-only map of known keys to string values. All price values are DEMO amounts. The template configuration supports existing template names, dimensions and status.
