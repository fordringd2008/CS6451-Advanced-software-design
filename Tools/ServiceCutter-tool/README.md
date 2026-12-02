# Service Cutter (local, Docker)

Source: https://github.com/ServiceCutter/ServiceCutter (Apache 2.0, no longer maintained).
Setup follows the Docker route in R. Guo, MSc dissertation (2025), section 3.1.2.

- Start: double-click `start-service-cutter.command` -> opens http://localhost:8090
- Stop:  double-click `stop-service-cutter.command`
- Log of the last start: `service-cutter-start.log`

Changes for this Mac: `ServiceCutter/docker-compose.mac.yml` (amd64 images, host port 8090).
Sample inputs: `ServiceCutter/Samples/` (booking, cargo tracking, trading system).
