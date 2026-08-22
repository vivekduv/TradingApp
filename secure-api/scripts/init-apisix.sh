#!/bin/sh

set -eu

admin_url="http://apisix:9180/apisix/admin"
admin_key="secure-api-admin-key"

echo "Waiting for the APISIX Admin API..."
until curl -fsS -H "X-API-KEY: ${admin_key}" "${admin_url}/routes" >/dev/null; do
  sleep 2
done

echo "Creating protected route 1..."
curl --fail-with-body -sS \
  -X PUT \
  -H "X-API-KEY: ${admin_key}" \
  -H "Content-Type: application/json" \
  "${admin_url}/routes/1" \
  -d '{
    "name": "keycloak-protected-echo",
    "uri": "/api/*",
    "plugins": {
      "openid-connect": {
        "client_id": "apisix",
        "client_secret": "apisix-secret",
        "discovery": "http://keycloak:8080/realms/demo/.well-known/openid-configuration",
        "bearer_only": true,
        "realm": "demo",
        "scope": "openid profile",
        "ssl_verify": false
      }
    },
    "upstream": {
      "type": "roundrobin",
      "nodes": {
        "backend:8080": 1
      }
    }
  }'

echo
echo "Route 1 is ready."
curl --fail-with-body -sS \
  -H "X-API-KEY: ${admin_key}" \
  "${admin_url}/routes/1"
echo
