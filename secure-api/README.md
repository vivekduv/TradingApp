# Keycloak-protected APIs through Apache APISIX

This directory is a self-contained Docker Compose demonstration. It does not
build, start, or reference any service from the parent TradingApp repository.

Two bearer-token-protected APISIX routes are created automatically:

| APISIX route | Upstream |
| --- | --- |
| `/api/get` | `https://httpbin.org/get` |
| `/v1/testendpoint/users` | `http://${SPRING_HOST}:${SPRING_PORT}/v1/testendpoint/users` (defaults to the bundled `sample-backend` container at `http://sample-backend:8080`) |

The request flow is:

1. A client obtains an OAuth 2.0 access token from the `demo` Keycloak realm.
2. The client sends the token to APISIX as a bearer token.
3. APISIX validates the token with Keycloak through `openid-connect`.
4. APISIX rewrites `/api/get` to `/get` for httpbin, or forwards the Spring
   Boot path unchanged to the configured Spring host and port.

The stack bundles a small dependency-free Python backend
(`sample-backend/sample_backend.py`) that serves
`GET /v1/testendpoint/users` on the Compose `secure-api` network, so route `2`
works out of the box with no external Spring Boot app.

## Network addresses

The stack defaults to `localhost` for client-facing URLs. Configure the two
host addresses by copying the example environment file:

```bash
cp .env.example .env
```

For the LAN addresses discussed in this example, set:

```dotenv
GATEWAY_HOST=192.168.0.32
SPRING_HOST=192.168.0.62
SPRING_PORT=8080
```

`GATEWAY_HOST` configures Keycloak's public issuer and the address clients use
for Keycloak, APISIX, and Dashboard. `SPRING_HOST` and `SPRING_PORT` configure
route `2`'s upstream. Without a `.env` file, `GATEWAY_HOST` defaults to
`localhost`, `SPRING_HOST` defaults to `sample-backend`, and `SPRING_PORT`
defaults to `8080`, which routes to the bundled sample backend container.

To use a real Spring Boot app instead, override `SPRING_HOST` and
`SPRING_PORT` in `.env` with a LAN host or IP (for example
`SPRING_HOST=192.168.0.62`), or with `host.docker.internal` for a Spring
service running on the same development machine; container-local `localhost`
would point back to APISIX itself.

Run a clean restart after changing `GATEWAY_HOST` so Keycloak reimports realm
URLs using the new value:

```bash
docker compose down -v
docker compose up -d
```

With the LAN example above, the service URLs are:

| Service | URL |
| --- | --- |
| Keycloak | <http://192.168.0.32:8081> |
| Keycloak admin | <http://192.168.0.32:8081/admin> |
| Keycloak OIDC discovery | <http://192.168.0.32:8081/realms/demo/.well-known/openid-configuration> |
| APISIX proxy | <http://192.168.0.32:9080> |
| APISIX Admin API | <http://192.168.0.32:9180/apisix/admin> |
| APISIX Dashboard | <http://192.168.0.32:9000> |
| Spring Boot upstream (override) | <http://192.168.0.62:8080> |

Postgres, etcd, and `sample-backend` are available only on the Compose bridge
network named `secure-api`. The
original `bitnami/etcd:latest` tag is no longer published, so the Compose file
uses the compatible `bitnamilegacy/etcd:latest` mirror.

When an external Spring Boot app is used instead of the bundled backend, it
must listen on `0.0.0.0:8080`, and its host firewall must allow TCP port `8080`
from the APISIX host. No such setup is needed for the default in-network
`sample-backend`.

## Demo credentials

| Purpose | Value |
| --- | --- |
| Keycloak admin | `admin` / `admin` |
| Test user | `testuser` / `testpassword` |
| Public OAuth client | `demo-client` |
| APISIX OAuth client | `apisix` / `apisix-secret` |
| APISIX Admin API key | `secure-api-admin-key` |
| Dashboard | `admin` / `admin` |

These fixed credentials are for local demonstration only.

## Start the stack

Run all commands from this directory:

```bash
docker compose down -v
docker compose up -d
docker compose ps -a
docker compose logs apisix-init
```

The long-running services should be `Up` and healthy. `apisix-init` is a
one-shot service and should exit with status `0` after creating routes `1` and
`2`.

## End-to-end test

Set the address used by clients:

```bash
export GATEWAY_HOST="${GATEWAY_HOST:-localhost}"
```

Check Keycloak discovery:

```bash
curl -f \
  "http://${GATEWAY_HOST}:8081/realms/demo/.well-known/openid-configuration"
```

Confirm that the APISIX route collection contains routes `1` and `2`:

```bash
curl -f \
  -H 'X-API-KEY: secure-api-admin-key' \
  "http://${GATEWAY_HOST}:9180/apisix/admin/routes"
```

Both routes reject requests without a token:

```bash
curl -i "http://${GATEWAY_HOST}:9080/api/get"
curl -i "http://${GATEWAY_HOST}:9080/v1/testendpoint/users"
```

Both responses should be `HTTP/1.1 401 Unauthorized`.

Obtain a token with the public client and test user:

```bash
TOKEN="$(
  curl -fsS \
    -X POST \
    -H 'Content-Type: application/x-www-form-urlencoded' \
    --data-urlencode 'grant_type=password' \
    --data-urlencode 'client_id=demo-client' \
    --data-urlencode 'username=testuser' \
    --data-urlencode 'password=testpassword' \
    --data-urlencode 'scope=openid' \
    "http://${GATEWAY_HOST}:8081/realms/demo/protocol/openid-connect/token" |
  python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])'
)"
```

Call the public httpbin upstream through APISIX:

```bash
curl -i \
  -H "Authorization: Bearer ${TOKEN}" \
  "http://${GATEWAY_HOST}:9080/api/get"
```

The response should be `HTTP/1.1 200 OK` with httpbin JSON showing `/get`.

Call the route `2` upstream through APISIX:

```bash
curl -i \
  -H "Authorization: Bearer ${TOKEN}" \
  http://localhost:9080/v1/testendpoint/users
```

With the defaults, this returns `HTTP/1.1 200 OK` and the sample JSON from the
bundled backend:

```json
{"users": ["alice", "bob"], "served_by": "sample-backend"}
```

When `SPRING_HOST`/`SPRING_PORT` are overridden, the expected result is the
response from that Spring Boot endpoint. A `504` means authentication
succeeded but APISIX could not connect to the configured Spring host and port;
check the Spring binding, firewall, and routing.

Open `http://${GATEWAY_HOST}:9000`, sign in with `admin` / `admin`, and open
the route list to view both routes.

## Automated routes and Dashboard edits

The route initializer is the source of truth for clean starts. Dashboard edits
are stored in etcd and take effect immediately, but `docker compose down -v`
deletes etcd data. The next start then recreates the routes from
`scripts/init-apisix.sh`.

## Verified results

Verified on 2026-08-22 with Docker 27.4.1 and Docker Compose 2.32.1. No `.env`
file was present, so the development defaults were used:

```console
GATEWAY_HOST: localhost
KC_HOSTNAME: http://localhost:8081
SPRING_HOST: host.docker.internal
SPRING_PORT: 8080
```

The run started from empty Postgres and etcd volumes:

```console
$ docker compose down -v
$ docker compose up -d
$ docker compose ps -a
apisix             Up (healthy)
apisix-dashboard   Up (healthy)
apisix-init        Exited (0)
etcd               Up (healthy)
keycloak           Up (healthy)
postgres           Up (healthy)
```

The initializer created both protected routes:

```console
$ docker compose logs apisix-init
Waiting for the APISIX Admin API...
Creating protected httpbin route 1...
Route 1 is ready.
Creating protected Spring Boot route 2...
Route 2 is ready.
```

Keycloak substituted `GATEWAY_HOST` while importing the realm. The imported
`apisix` client used `http://localhost:9080/*`, the `demo-client` used
`http://localhost:*/*`, and no literal `${GATEWAY_HOST}` placeholder remained.

Discovery and the APISIX Admin API returned the default host and routes:

```console
discovery: HTTP 200
issuer: http://localhost:8081/realms/demo

admin routes: HTTP 200, total: 2
route 1: /api/get -> https://httpbin.org:443/get
route 2: /v1/testendpoint/users -> http://host.docker.internal:8080
openid-connect.bearer_only: true on both routes
```

Both routes returned `401` without a token or with an invalid token, and the
Spring mock received no unauthenticated requests. The password-grant token
contained `iss=http://localhost:8081/realms/demo`, `aud=apisix`,
`azp=demo-client`, and `preferred_username=testuser`.

Both authenticated routes passed end to end:

```console
$ curl -i -H "Authorization: Bearer ${TOKEN}" \
    http://localhost:9080/api/get
HTTP/1.1 200 OK
httpbin response path: /get
httpbin upstream Host: httpbin.org

$ curl -i -H "Authorization: Bearer ${TOKEN}" \
    http://localhost:9080/v1/testendpoint/users
HTTP/1.1 200 OK
{"users":["alice","bob"],"served_by":"mock-spring-host"}
```

The Spring test used a mock service on the Docker host to verify that
`host.docker.internal` resolves through the configured `host-gateway` entry.
The mock observed the unchanged `/v1/testendpoint/users` path and
`Host: host.docker.internal:8080`.

The LAN values also rendered correctly without starting a second stack:

```console
$ GATEWAY_HOST=192.168.0.32 \
  SPRING_HOST=192.168.0.62 \
  SPRING_PORT=8080 \
  docker compose config
KC_HOSTNAME: http://192.168.0.32:8081
SPRING_HOST: 192.168.0.62
SPRING_PORT: 8080
```

The Dashboard returned HTTP `200`; the `admin` / `admin` login showed both
routes, their paths, plugins, and the default Spring upstream. The verification
ended with containers and named volumes removed.
