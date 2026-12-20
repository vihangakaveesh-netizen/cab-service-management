package com.cabservice.web;

import com.cabservice.dto.FareQuote;
import com.cabservice.service.FareService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/** Lightweight SOAP 1.1 fare service (document/literal) compatible with the legacy Postman collection. */
@RestController
public class SoapFareController {

    static final String TNS = "http://cabservice.com/soap/fare";
    static final String SOAP_ENV = "http://schemas.xmlsoap.org/soap/envelope/";
    private static final MediaType XML = new MediaType("text", "xml", StandardCharsets.UTF_8);

    private final FareService fares;

    public SoapFareController(FareService fares) {
        this.fares = fares;
    }

    @GetMapping(value = "/soap/fare", params = "wsdl")
    public ResponseEntity<String> wsdl(HttpServletRequest request) {
        String location = ServletUriComponentsBuilder.fromRequestUri(request).build().toUriString();
        return ResponseEntity.ok().contentType(XML).body(buildWsdl(escape(location)));
    }

    @PostMapping("/soap/fare")
    public ResponseEntity<String> quote(@RequestBody String body) {
        try {
            Document doc = parse(body);
            String vehicleType = required(doc, "vehicleType");
            BigDecimal distance = new BigDecimal(required(doc, "distanceKm"));
            boolean peak = Boolean.parseBoolean(optional(doc, "peak"));
            FareQuote quote = fares.quote(vehicleType, distance, peak);
            return ResponseEntity.ok().contentType(XML).body(buildResponse(quote));
        } catch (IllegalArgumentException | SAXException | IOException | ParserConfigurationException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).contentType(XML)
                    .body(buildFault("soapenv:Client", faultMessage(ex)));
        }
    }

    private static String faultMessage(Exception ex) {
        return ex instanceof IllegalArgumentException && ex.getMessage() != null
                ? ex.getMessage() : "Invalid SOAP request";
    }

    private static Document parse(String xml) throws ParserConfigurationException, SAXException, IOException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
    }

    private static String optional(Document doc, String name) {
        NodeList nodes = doc.getElementsByTagNameNS("*", name);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().trim();
    }

    private static String required(Document doc, String name) {
        String value = optional(doc, name);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Missing element: " + name);
        }
        return value;
    }

    private static String buildResponse(FareQuote q) {
        return "<soapenv:Envelope xmlns:soapenv=\"" + SOAP_ENV + "\" xmlns:tns=\"" + TNS + "\">"
                + "<soapenv:Body><tns:FareQuoteResponse>"
                + "<vehicleType>" + escape(q.vehicleType()) + "</vehicleType>"
                + "<distanceKm>" + q.distanceKm().toPlainString() + "</distanceKm>"
                + "<peak>" + q.peakHours() + "</peak>"
                + "<totalFareLkr>" + q.totalFareLkr().toPlainString() + "</totalFareLkr>"
                + "<currency>" + q.currency() + "</currency>"
                + "</tns:FareQuoteResponse></soapenv:Body></soapenv:Envelope>";
    }

    private static String buildFault(String code, String message) {
        return "<soapenv:Envelope xmlns:soapenv=\"" + SOAP_ENV + "\"><soapenv:Body><soapenv:Fault>"
                + "<faultcode>" + code + "</faultcode>"
                + "<faultstring>" + escape(message) + "</faultstring>"
                + "</soapenv:Fault></soapenv:Body></soapenv:Envelope>";
    }

    private static String buildWsdl(String location) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://schemas.xmlsoap.org/wsdl/"
                             xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/"
                             xmlns:xsd="http://www.w3.org/2001/XMLSchema"
                             xmlns:tns="%1$s" targetNamespace="%1$s" name="CabFareService">
                  <types>
                    <xsd:schema targetNamespace="%1$s" elementFormDefault="unqualified">
                      <xsd:element name="FareQuoteRequest">
                        <xsd:complexType>
                          <xsd:sequence>
                            <xsd:element name="vehicleType" type="xsd:string"/>
                            <xsd:element name="distanceKm" type="xsd:decimal"/>
                            <xsd:element name="peak" type="xsd:boolean" minOccurs="0"/>
                          </xsd:sequence>
                        </xsd:complexType>
                      </xsd:element>
                      <xsd:element name="FareQuoteResponse">
                        <xsd:complexType>
                          <xsd:sequence>
                            <xsd:element name="vehicleType" type="xsd:string"/>
                            <xsd:element name="distanceKm" type="xsd:decimal"/>
                            <xsd:element name="peak" type="xsd:boolean"/>
                            <xsd:element name="totalFareLkr" type="xsd:decimal"/>
                            <xsd:element name="currency" type="xsd:string"/>
                          </xsd:sequence>
                        </xsd:complexType>
                      </xsd:element>
                    </xsd:schema>
                  </types>
                  <message name="GetFareQuoteInput"><part name="parameters" element="tns:FareQuoteRequest"/></message>
                  <message name="GetFareQuoteOutput"><part name="parameters" element="tns:FareQuoteResponse"/></message>
                  <portType name="CabFarePortType">
                    <operation name="GetFareQuote">
                      <input message="tns:GetFareQuoteInput"/>
                      <output message="tns:GetFareQuoteOutput"/>
                    </operation>
                  </portType>
                  <binding name="CabFareBinding" type="tns:CabFarePortType">
                    <soap:binding style="document" transport="http://schemas.xmlsoap.org/soap/http"/>
                    <operation name="GetFareQuote">
                      <soap:operation soapAction="GetFareQuote"/>
                      <input><soap:body use="literal"/></input>
                      <output><soap:body use="literal"/></output>
                    </operation>
                  </binding>
                  <service name="CabFareService">
                    <port name="CabFarePort" binding="tns:CabFareBinding">
                      <soap:address location="%2$s"/>
                    </port>
                  </service>
                </definitions>
                """.formatted(TNS, location);
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
}
