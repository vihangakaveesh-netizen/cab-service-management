package com.cabService.controller;

import com.cabService.service.FareCalculator;
import com.cabService.service.FareCalculator.FareQuote;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/v1/fare")
public class ApiFareServlet extends HttpServlet {
    private final FareCalculator calculator = new FareCalculator();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String vehicleType = req.getParameter("vehicleType");
        String distParam = req.getParameter("distanceKm");
        boolean peak = Boolean.parseBoolean(req.getParameter("peak"));

        try {
            double distanceKm = (distParam == null || distParam.isBlank()) ? 5.0 : Double.parseDouble(distParam);
            FareQuote quote = calculator.calculate(vehicleType, distanceKm, peak);
            resp.setStatus(HttpServletResponse.SC_OK);
            resp.getWriter().write(String.format(
                java.util.Locale.ROOT,
                "{\"vehicleType\":\"%s\",\"distanceKm\":%.2f,\"peakHours\":%s,\"baseFareLkr\":%.2f,\"perKmRateLkr\":%.2f,\"multiplier\":%.2f,\"totalFareLkr\":%.2f,\"currency\":\"LKR\"}",
                quote.vehicleType(),
                quote.distanceKm(),
                quote.peakHours(),
                quote.baseFareLkr(),
                quote.perKmRateLkr(),
                quote.multiplier(),
                quote.totalFareLkr()
            ));
        } catch (IllegalArgumentException ex) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"" + ex.getMessage().replace("\"", "'") + "\"}");
        }
    }
}
