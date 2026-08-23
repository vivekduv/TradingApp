"""Minimal dependency-free HTTP backend for APISIX route 2."""

import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

HOST = "0.0.0.0"
PORT = 8080
USERS_PATH = "/v1/testendpoint/users"


class SampleBackendHandler(BaseHTTPRequestHandler):
    server_version = "sample-backend/1.0"

    def do_GET(self):
        if self.path.split("?", 1)[0] == USERS_PATH:
            self._respond(200, {"users": ["alice", "bob"], "served_by": "sample-backend"})
        else:
            self._respond(404, {"error": "not found", "path": self.path})

    def _respond(self, status, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, fmt, *args):
        print("%s - %s" % (self.address_string(), fmt % args), flush=True)


def main():
    server = ThreadingHTTPServer((HOST, PORT), SampleBackendHandler)
    print("sample-backend listening on %s:%d%s" % (HOST, PORT, USERS_PATH), flush=True)
    server.serve_forever()


if __name__ == "__main__":
    main()
