package com.cabService.controller;

import com.cabService.service.FareCalculator;
import com.cabService.service.FareCalculator.FareQuote;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@WebServlet("/soap/fare")
public class SoapFareServlet extends HttpServlet {
    private final FareCalculator calculator = new FareCalculator();

    private static String extractTag(String xml, String tag) {
        Pattern p = Pattern.compile("<(?:[a-zA-Z0-9_]+:)?" + tag + ">([^<]*)</(?:[a-zA-Z0-9_]+:)?" + tag + ">");
        Matcher m = p.matcher(xml);
        return m.find() ? m.group(1).trim() : null;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/xml; charset=UTF-8");
        String endpoint = req.getRequestURL().toString();
        String wsdl = """
            <?xml version="1.0" encoding="UTF-8"?>
            <definitions xmlns="http://schemas.xmlsoap.org/wsdl/"
                         xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/"
                         xmlns:tns="http://cabservice.com/soap/fare"
                         xmlns:xsd="http://www.w3.org/2001/XMLSchema"
                         targetNamespace="http://cabservice.com/soap/fare"
                         name="CabFareService">
              <message name="FareQuoteRequest">
                <part name="vehicleType" type="xsd:string"/>
                <part name="distanceKm" type="xsd:double"/>
                <part name="peak" type="xsd:boolean"/>
              </message>
              <message name="FareQuoteResponse">
                <part name="totalFareLkr" type="xsd:double"/>
                <part name="currency" type="xsd:string"/>
              </message>
              <portType name="CabFarePortType">
                <operation name="GetFareQuote">
                  <input message="tns:FareQuoteRequest"/>
                  <output message="tns:FareQuoteResponse"/>
                </operation>
              </portType>
              <binding name="CabFareBinding" type="tns:CabFarePortType">
                <soap:binding style="rpc" transport="http://schemas.xmlsoap.org/soap/http"/>
                <operation name="GetFareQuote">
                  <soap:operation soapAction="GetFareQuote"/>
                  <input><soap:body use="literal"/></input>
                  <output><soap:body use="literal"/></output>
                </operation>
              </binding>
              <service name="CabFareService">
                <port name="CabFarePort" binding="tns:CabFareBinding">
                  <soap:address location="%s"/>
                </port>
              </service>
            </definitions>
            """.formatted(endpoint);
        resp.getWriter().write(wsdl);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("text/xml; charset=UTF-8");
        String body = req.getReader().lines().collect(Collectors.joining("\n"));
        try {
            String vehicleType = extractTag(body, "vehicleType");
            String distStr = extractTag(body, "distanceKm");
            String peakStr = extractTag(body, "peak");
            double distanceKm = distStr != null ? Double.parseDouble(distStr) : 5.0;
            boolean peak = Boolean.parseBoolean(peakStr);

            FareQuote quote = calculator.calculate(vehicleType, distanceKm, peak);
            String xml = String.format(
                java.util.Locale.ROOT,
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://cabservice.com/soap/fare">
                  <soapenv:Body>
                    <tns:FareQuoteResponse>
                      <vehicleType>%s</vehicleType>
                      <distanceKm>%.2f</distanceKm>
                      <peakHours>%s</peakHours>
                      <totalFareLkr>%.2f</totalFareLkr>
                      <currency>LKR</currency>
                    </tns:FareQuoteResponse>
                  </soapenv:Body>
                </soapenv:Envelope>
                """,
                quote.vehicleType(),
                quote.distanceKm(),
                quote.peakHours(),
                quote.totalFareLkr()
            );
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(xml);
        } catch (IllegalArgumentException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write(
                "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\"><soapenv:Body><soapenv:Fault><faultcode>Client</faultcode><faultstring>"
                + ex.getMessage().replace("<", "").replace(">", "")
                + "</faultstring></soapenv:Fault></soapenv:Body></soapenv:Envelope>"
            );
        }
    }
}
