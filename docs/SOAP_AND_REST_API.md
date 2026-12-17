# Enterprise REST & SOAP/WSDL APIs

## REST Endpoints

- `GET /health` — Service readiness probe
- `GET /api/v1/metrics` — JVM uptime, heap usage, and Java runtime telemetry
- `GET /api/v1/fare?vehicleType=Car&distanceKm=12.5&peak=false` — JSON fare quote (`Bike`, `Tuk`, `Car`, `Van`)

## SOAP / WSDL Endpoint (SoapUI & Enterprise Integration)

- **WSDL:** `GET /soap/fare?wsdl`
- **Endpoint:** `POST /soap/fare` (`Content-Type: text/xml`)

Example SOAP 1.1 Envelope:
```xml
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://cabservice.com/soap/fare">
  <soapenv:Body>
    <tns:FareQuoteRequest>
      <vehicleType>Car</vehicleType>
      <distanceKm>12.5</distanceKm>
      <peak>true</peak>
    </tns:FareQuoteRequest>
  </soapenv:Body>
</soapenv:Envelope>
```
