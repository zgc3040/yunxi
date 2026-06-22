# DDoS and origin protection

Application and Nginx rate limits protect CPU, threads, database connections, and sensitive APIs. They cannot absorb a volumetric attack that saturates the server's network link. A public production deployment must also use a CDN/WAF or the cloud provider's DDoS protection service.

## Required production topology

1. Point public DNS to the CDN/WAF, not directly to the origin.
2. Keep the origin address out of public DNS, logs, email headers, and client bundles.
3. On the origin firewall, allow HTTPS only from the CDN/WAF's current published egress ranges.
4. Do not expose ports `8080`, `3306`, or `6379` publicly. The backend binds to `127.0.0.1` by default; MySQL and Redis in `docker-compose.yml` are also bound to loopback.
5. Configure authenticated origin pulls or a provider origin certificate when available.
6. Enable provider alerts and automatic mitigation for L3/L4 and HTTP floods.

## Nginx installation

Include `nginx/ddos-zones.conf` once in the global `http` block. Include `nginx/security-headers.conf` and `nginx/ddos-server.conf` in each public HTTPS server. Copy the location-specific examples from `ddos-server.conf` into the matching proxy locations rather than defining duplicate locations.

If Nginx is behind a CDN, never trust arbitrary `X-Forwarded-For` input. Configure `set_real_ip_from` only for the selected provider's official network ranges and use that provider's authenticated client-IP header. Keep those ranges updated automatically.

## Operational checks

- A burst above the configured Nginx limit returns HTTP 429, not 500.
- Payment callbacks remain in their independent bucket and continue passing signature verification.
- Redis contains keys prefixed with `yunxi:rate-limit:` and is configured to start automatically.
- The backend health endpoint is reachable through the reverse proxy but port 8080 is not reachable externally.
- MySQL and Redis reject connections from outside the host/private network.
- Review `sensitive_access_audit` and CDN/WAF events for sequential pagination and repeated account searches.

The exact CDN firewall rule cannot be committed generically because provider IP ranges and authenticated headers differ. Apply it only after choosing the provider and domain.
