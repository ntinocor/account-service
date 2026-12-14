# account-service
Reactive banking account management using Java 17, WebFlux, MongoDB and OpenAPI.

Local port: 8082. Customer service: 8081. Credit service: 8083.

## MongoDB
CRUD can use a standalone MongoDB instance, but deposits, withdrawals and transfers
require a replica set because balance and ledger writes run in one transaction.
Set MONGODB_URI to mongodb://127.0.0.1:27017/account_db?replicaSet=rs0 after configuring it.
Do not disable transactions to work around a standalone MongoDB error.

Commercial product catalog is initialized on startup. Monetary amounts are in PEN.
Opening amounts, profile upgrades, monthly maintenance and VIP reports remain pending.
