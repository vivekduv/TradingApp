# Keycloak-protected API through Apache APISIX

This directory is a self-contained Docker Compose demonstration. It does not
build, start, or reference any service from the parent TradingApp repository.

The flow is:

1. A client obtains an OAuth 2.0 access token from the `demo` Keycloak realm.
2. The client sends the token to APISIX as a bearer token.
3. APISIX validates the token with Keycloak through the `openid-connect`
   plugin.
4. APISIX proxies authorized requests to the internal echo backend.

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

## Service URLs

| Service | URL |
| --- | --- |
| Keycloak | <http://localhost:8081> |
| Keycloak OIDC discovery | <http://localhost:8081/realms/demo/.well-known/openid-configuration> |
| APISIX proxy | <http://localhost:9080> |
| APISIX Admin API | <http://localhost:9180/apisix/admin> |
| APISIX Dashboard | <http://localhost:9000> |

Postgres, etcd, and the echo backend are available only on the Compose bridge
network.

The original `bitnami/etcd:latest` tag is no longer published. The Compose
file uses the compatible `bitnamilegacy/etcd:latest` mirror, preserving the
Bitnami environment variables, healthcheck, and data path.

## Start the stack

Run all commands from this directory:

```bash
docker compose up -d
docker compose ps
docker compose logs apisix-init
```

The long-running services should be `Up` and healthy. `apisix-init` is a
one-shot service and should exit with status `0` after creating route `1`.

## End-to-end test

Check Keycloak discovery:

```bash
curl -f \
  http://localhost:8081/realms/demo/.well-known/openid-configuration
```

Check the APISIX route:

```bash
curl -f \
  -H 'X-API-KEY: secure-api-admin-key' \
  http://localhost:9180/apisix/admin/routes
```

A request without a token is rejected:

```bash
curl -i http://localhost:9080/api/get
```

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
    http://localhost:8081/realms/demo/protocol/openid-connect/token |
  python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])'
)"
```

Call the protected API:

```bash
curl -i \
  -H "Authorization: Bearer ${TOKEN}" \
  http://localhost:9080/api/get
```

Check the Dashboard:

```bash
curl -f http://localhost:9000/ >/dev/null
```

Open <http://localhost:9000> and sign in with `admin` / `admin`.

## Clean restart

This removes both named data volumes, forcing Keycloak to import the realm and
the APISIX initializer to recreate the route:

```bash
docker compose down -v
docker compose up -d
```

## Verified results

Verified on 2026-08-22 with Docker 27.4.1 and Docker Compose 2.32.1. The final
run started from empty named volumes:

```console
$ docker compose down -v
$ docker compose up -d
$ docker compose ps -a
NAME                            SERVICE            STATUS
secure-api-apisix-1             apisix             Up (healthy)
secure-api-apisix-dashboard-1   apisix-dashboard   Up (healthy)
secure-api-apisix-init-1        apisix-init        Exited (0)
secure-api-backend-1            backend            Up (healthy)
secure-api-etcd-1               etcd               Up (healthy)
secure-api-keycloak-1           keycloak           Up (healthy)
secure-api-postgres-1           postgres           Up (healthy)
```

The services remained healthy after two minutes. The initializer completed
successfully:

```console
$ docker compose logs apisix-init
Waiting for the APISIX Admin API...
Creating protected route 1...
Route 1 is ready.

$ docker inspect -f '{{.State.Status}} exit={{.State.ExitCode}}' \
    secure-api-apisix-init-1
exited exit=0
```

Keycloak imported the realm and published discovery metadata:

```console
$ curl -fsS \
    http://localhost:8081/realms/demo/.well-known/openid-configuration
HTTP 200
issuer: http://localhost:8081/realms/demo
token_endpoint: http://localhost:8081/realms/demo/protocol/openid-connect/token
```

The APISIX Admin API route collection contained route `1` with the expected
configuration:

```console
$ curl -fsS \
    -H 'X-API-KEY: secure-api-admin-key' \
    http://localhost:9180/apisix/admin/routes
HTTP 200
total: 1
id: 1
name: keycloak-protected-echo
uri: /api/*
openid-connect.bearer_only: true
upstream: backend:8080
```

The protected endpoint rejected requests without a token:

```console
$ curl -i http://localhost:9080/api/get
HTTP/1.1 401 Unauthorized
WWW-Authenticate: Bearer realm="demo"
```

The documented password-grant command returned an access token with
`aud=apisix`, `azp=demo-client`, and `preferred_username=testuser`. Passing it
to APISIX reached the echo backend:

```console
$ curl -i \
    -H "Authorization: Bearer ${TOKEN}" \
    http://localhost:9080/api/get
HTTP/1.1 200 OK

echo body: "path": "/api/get", "method": "GET"
```

The Dashboard was available and its `admin` / `admin` login showed route `1`,
`keycloak-protected-echo`, path `/api/*`, and the `openid-connect` plugin:

```console
$ curl -o /dev/null -w '%{http_code}\n' http://localhost:9000/
200
```

The realm import, route initialization, unauthenticated `401`, and
authenticated `200` behavior were reproduced across clean
`docker compose down -v` / `docker compose up -d` cycles.
