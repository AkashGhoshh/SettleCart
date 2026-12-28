# Environment Variables & Secret Setup (`SettleCart`)

`SettleCart` never commits real credentials or secrets to Git. Instead, all sensitive configuration is loaded via environment variables:

- **Local development:** Stored in a local `.env` file at the project root (ignored by `.gitignore`). Spring Boot loads it automatically via `spring.config.import: optional:file:.env[.properties]` in `src/main/resources/application.yaml`.
- **Production:** There is no `.env` file. Variables are injected directly from a secret manager (e.g., AWS/GCP Secrets Manager, HashiCorp Vault, Kubernetes Secrets, or CI/CD secrets).

---

## Required Variables

| Variable | Example / Placeholder | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/settlecart` | PostgreSQL JDBC connection URL |
| `DB_USERNAME` | `settlecart` | PostgreSQL username |
| `DB_PASSWORD` | `<your-db-password>` | PostgreSQL password |
| `MONGODB_URI` | `mongodb://localhost:27017/settlecart_catalog` | MongoDB catalog connection URI |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `ELASTICSEARCH_URI` | `http://localhost:9200` | Elasticsearch node URL |
| `JWT_SECRET` | `<32-byte-base64-secret>` | HMAC-SHA256 signing key (minimum 256 bits / 32 bytes, Base64 encoded) |

## Optional Variables

| Variable | Default | Purpose |
|---|---|---|
| `JWT_ACCESS_EXPIRATION_SECONDS` | `900` (15 min) | Lifetime of access JWTs |
| `JWT_REFRESH_EXPIRATION_SECONDS` | `604800` (7 days) | Lifetime of refresh JWTs |
| `BOOTSTRAP_ADMIN_EMAIL` | *(empty)* | Used only on first boot to create the initial `ADMIN` account |
| `BOOTSTRAP_ADMIN_PASSWORD` | *(empty)* | Strong password (12–72 chars) for the initial `ADMIN` account |
| `BOOTSTRAP_ADMIN_NAME` | `Platform Admin` | Display name for the initial `ADMIN` account |

---

## Generating a Fresh `JWT_SECRET`

- **Mac / Linux / Git Bash:**
  ```bash
  openssl rand -base64 32
  ```
- **Windows PowerShell (cryptographically secure):**
  ```powershell
  $bytes = New-Object byte[] 32; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes); [Convert]::ToBase64String($bytes)
  ```

---

## Security Rules

1. **Never commit `.env`** — verify `git status` never lists it.
2. **Rotate secrets immediately** if one is ever accidentally pushed to Git (deleting it in a later commit does **not** remove it from Git history).
3. **Never reuse dev secrets in production.**
4. **Clear `BOOTSTRAP_ADMIN_PASSWORD`** after the initial `ADMIN` account is created.
