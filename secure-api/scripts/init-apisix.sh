#!/bin/sh

set -eu

admin_url="http://apisix:9180/apisix/admin"
admin_key="secure-api-admin-key"

echo "Waiting for the APISIX Admin API..."
until curl -fsS -H "X-API-KEY: ${admin_key}" "${admin_url}/routes" >/dev/null; do
  sleep 2
done

echo "Creating protected httpbin route 1..."
curl --fail-with-body -sS \
  -X PUT \
  -H "X-API-KEY: ${admin_key}" \
  -H "Content-Type: application/json" \
  "${admin_url}/routes/1" \
  -d '{
    "name": "keycloak-protected-httpbin",
    "uri": "/api/get",
    "plugins": {
      "openid-connect": {
        "client_id": "apisix",
        "client_secret": "apisix-secret",
        "discovery": "http://keycloak:8080/realms/demo/.well-known/openid-configuration",
        "bearer_only": true,
        "realm": "demo",
        "scope": "openid profile",
        "ssl_verify": false
      },
      "proxy-rewrite": {
        "uri": "/get"
      }
    },
    "upstream": {
      "type": "roundrobin",
      "scheme": "https",
      "pass_host": "node",
      "nodes": {
        "httpbin.org:443": 1
      }
    }
  }'

echo
echo "Route 1 is ready."
curl --fail-with-body -sS \
  -H "X-API-KEY: ${admin_key}" \
  "${admin_url}/routes/1"
echo

echo "Creating protected Spring Boot route 2..."
curl --fail-with-body -sS \
  -X PUT \
  -H "X-API-KEY: ${admin_key}" \
  -H "Content-Type: application/json" \
  "${admin_url}/routes/2" \
  -d '{
    "name": "keycloak-protected-spring-users",
    "uri": "/v1/testendpoint/users",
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
      "scheme": "http",
      "pass_host": "node",
      "nodes": {
        "192.168.0.62:8080": 1
      }
    }
  }'

echo
echo "Route 2 is ready."
curl --fail-with-body -sS \
  -H "X-API-KEY: ${admin_key}" \
  "${admin_url}/routes/2"
echo
