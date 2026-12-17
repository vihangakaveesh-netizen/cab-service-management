package com.cabService.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.management.ManagementFactory;

@WebServlet("/api/v1/metrics")
public class ApiMetricsServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        Runtime rt = Runtime.getRuntime();
        long heapUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        long heapMaxMb = rt.maxMemory() / (1024 * 1024);
        long uptimeMs = ManagementFactory.getRuntimeMXBean().getUptime();

        resp.getWriter().write(String.format(
            "{\"service\":\"cab-service\",\"javaVersion\":\"%s\",\"uptimeMs\":%d,\"heapUsedMb\":%d,\"heapMaxMb\":%d,\"availableProcessors\":%d}",
            System.getProperty("java.version"),
            uptimeMs,
            heapUsedMb,
            heapMaxMb,
            rt.availableProcessors()
        ));
    }
}
