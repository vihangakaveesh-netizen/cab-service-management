<%-- 
    Document   : login
    Created on : Feb 23, 2025, 1:50:48 PM
    Author     : vihan
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
    <head>
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
      <title>Login</title>
        <style>
            body { 
                font-family: Arial, sans-serif; 
                text-align: center; 
                background-color: #f2f2f2;
            }
            .login-container { 
                width: 300px; 
                margin: 100px auto; 
                padding: 20px; 
                background: white;
                border: 1px solid #ccc; 
                border-radius: 5px; 
                box-shadow: 0px 0px 10px 0px gray;
            }
            input { 
                width: 90%; 
                padding: 8px; 
                margin: 10px 0; 
            }
            button { 
                padding: 10px 15px; 
                cursor: pointer; 
                background: blue; 
                color: white; 
                border: none;
            }
            button:hover { 
                background: darkblue; 
            }
            .register-link {
                margin-top: 15px;
                display: block;
                font-size: 14px;
            }
            .register-link a {
                text-decoration: none;
                color: blue;
                font-weight: bold;
            }
            .register-link a:hover {
                text-decoration: underline;
            }
            .fare-card {
                max-width: 420px;
                margin: -60px auto 40px auto;
                padding: 20px;
                background: white;
                border: 1px solid #ccc;
                border-radius: 5px;
                box-shadow: 0px 0px 10px 0px gray;
                text-align: left;
            }
            .fare-card h3 { margin-top: 0; text-align: center; }
            .fare-card .note { font-size: 12px; color: #555; text-align: center; }
            .fare-card label { display: block; margin-top: 8px; font-size: 14px; }
            .fare-card select, .fare-card input[type=number] {
                width: 100%;
                box-sizing: border-box;
                padding: 8px;
                margin: 4px 0;
            }
            .fare-card .row { display: flex; gap: 8px; margin-top: 12px; }
            .fare-card .row button { flex: 1; }
            .fare-card .peak { display: flex; align-items: center; gap: 6px; }
            .fare-card .peak input { width: auto; margin: 0; }
            #fareResult {
                margin-top: 12px;
                padding: 10px;
                background: #f7f7f7;
                border-radius: 4px;
                font-size: 14px;
                min-height: 20px;
                white-space: pre-wrap;
                word-break: break-word;
            }
            #fareResult.error { color: #b00020; }
               </style>
               
<!-- to handle responses from the register page-->
                <script>
            window.onload = function() {
                const urlParams = new URLSearchParams(window.location.search);
                if (urlParams.has('message')) {
                    alert(urlParams.get('message'));
                }
            };
            
        </script>
    </head>
    <body>
      <div class="login-container">
            <h2>Login</h2>
            <form action="${pageContext.request.contextPath}/LoginServlet" method="post">
                <label for="email">Email:</label>
                <input type="email" name="email" required>

                <label for="password">Password:</label>
                <input type="password" name="password" required>

                <button type="submit">Login</button>
            </form>

            <% if(request.getParameter("error") != null) { %>
                <p style="color:red;"><%= request.getParameter("error") %></p>
            <% } %>

            <!-- Register Link -->
          <p class="register-link">Don't have an account? <a href="${pageContext.request.contextPath}/pages/register.jsp">Register here</a></p>

        </div>

        <!-- Public fare estimator: calls the Java REST + SOAP endpoints directly, no login or DB needed -->
        <div class="fare-card">
            <h3>Live REST / SOAP Fare Estimator</h3>
            <p class="note">Try the Java backend without signing in. Fares are in LKR.</p>

            <label for="fareVehicle">Vehicle type</label>
            <select id="fareVehicle">
                <option value="Bike">Bike</option>
                <option value="Tuk">Tuk</option>
                <option value="Car" selected>Car</option>
                <option value="Van">Van</option>
            </select>

            <label for="fareDistance">Distance (km)</label>
            <input type="number" id="fareDistance" value="12.5" min="0" max="1000" step="0.1">

            <label class="peak"><input type="checkbox" id="farePeak"> Peak hours (x1.25)</label>

            <div class="row">
                <button type="button" id="fareRestBtn">Estimate via REST</button>
                <button type="button" id="fareSoapBtn">Estimate via SOAP</button>
            </div>
            <div id="fareResult" aria-live="polite">Choose an option and press a button.</div>
            <p class="note">
                <a href="${pageContext.request.contextPath}/soap/fare?wsdl" target="_blank" rel="noopener">View WSDL</a> |
                <a href="${pageContext.request.contextPath}/api/v1/metrics" target="_blank" rel="noopener">JVM metrics</a>
            </p>
        </div>

        <script>
            (function () {
                var base = '<%= request.getContextPath().replace("\\", "\\\\").replace("'", "\\'") %>';
                var resultEl = document.getElementById('fareResult');
                var restBtn = document.getElementById('fareRestBtn');
                var soapBtn = document.getElementById('fareSoapBtn');

                function show(text, isError) {
                    resultEl.textContent = text;
                    resultEl.className = isError ? 'error' : '';
                }

                function readInputs() {
                    var distance = parseFloat(document.getElementById('fareDistance').value);
                    if (isNaN(distance) || distance < 0 || distance > 1000) {
                        show('Distance must be a number between 0 and 1000.', true);
                        return null;
                    }
                    return {
                        vehicle: document.getElementById('fareVehicle').value,
                        distance: distance,
                        peak: document.getElementById('farePeak').checked
                    };
                }

                function setBusy(busy) {
                    restBtn.disabled = busy;
                    soapBtn.disabled = busy;
                }

                restBtn.addEventListener('click', function () {
                    var input = readInputs();
                    if (!input) { return; }
                    setBusy(true);
                    show('Calling REST endpoint...', false);
                    var url = base + '/api/v1/fare?vehicleType=' + encodeURIComponent(input.vehicle)
                        + '&distanceKm=' + encodeURIComponent(input.distance)
                        + '&peak=' + input.peak;
                    fetch(url, { headers: { 'Accept': 'application/json' } })
                        .then(function (r) {
                            return r.json().then(function (j) { return { ok: r.ok, body: j }; });
                        })
                        .then(function (res) {
                            if (!res.ok) { show('REST error: ' + (res.body.error || 'request failed'), true); return; }
                            var j = res.body;
                            show('REST: ' + j.vehicleType + ', ' + j.distanceKm + ' km'
                                + (j.peakHours ? ' (peak)' : '') + '\nTotal fare: LKR ' + j.totalFareLkr, false);
                        })
                        .catch(function () { show('Could not reach the REST endpoint.', true); })
                        .then(function () { setBusy(false); });
                });

                soapBtn.addEventListener('click', function () {
                    var input = readInputs();
                    if (!input) { return; }
                    setBusy(true);
                    show('Calling SOAP endpoint...', false);
                    var envelope = '<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:tns="http://cabservice.com/soap/fare">'
                        + '<soapenv:Body><tns:FareQuoteRequest>'
                        + '<vehicleType>' + input.vehicle + '</vehicleType>'
                        + '<distanceKm>' + input.distance + '</distanceKm>'
                        + '<peak>' + input.peak + '</peak>'
                        + '</tns:FareQuoteRequest></soapenv:Body></soapenv:Envelope>';
                    fetch(base + '/soap/fare', {
                        method: 'POST',
                        headers: { 'Content-Type': 'text/xml; charset=UTF-8', 'SOAPAction': 'GetFareQuote' },
                        body: envelope
                    })
                        .then(function (r) { return r.text().then(function (t) { return { ok: r.ok, text: t }; }); })
                        .then(function (res) {
                            var doc = new DOMParser().parseFromString(res.text, 'text/xml');
                            if (!res.ok) {
                                var fault = doc.getElementsByTagName('faultstring')[0];
                                show('SOAP fault: ' + (fault ? fault.textContent : 'request failed'), true);
                                return;
                            }
                            var total = doc.getElementsByTagName('totalFareLkr')[0];
                            var type = doc.getElementsByTagName('vehicleType')[0];
                            if (!total) { show('Unexpected SOAP response.', true); return; }
                            show('SOAP: ' + (type ? type.textContent : input.vehicle) + ', ' + input.distance + ' km'
                                + (input.peak ? ' (peak)' : '') + '\nTotal fare: LKR ' + total.textContent, false);
                        })
                        .catch(function () { show('Could not reach the SOAP endpoint.', true); })
                        .then(function () { setBusy(false); });
                });
            })();
        </script>
    </body>
</html>