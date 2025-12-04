<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ page import="java.io.PrintWriter" %>
<%@ page import="java.io.StringWriter" %>
    <!DOCTYPE html>
    <html lang="en">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Error - JAM-RAFT</title>
        <link rel="stylesheet" href="<%= request.getContextPath() %>/css/styles.css">
        <style>
            .error-details {
                background-color: #f8d7da;
                border: 1px solid #f5c6cb;
                border-radius: 5px;
                padding: 15px;
                margin: 20px 0;
                text-align: left;
                max-width: 800px;
                margin-left: auto;
                margin-right: auto;
            }
            .error-details h3 {
                color: #721c24;
                margin-top: 0;
            }
            .error-details p {
                color: #721c24;
                margin: 10px 0;
            }
            .error-details pre {
                background-color: #fff;
                padding: 10px;
                border-radius: 3px;
                overflow-x: auto;
                font-size: 12px;
                max-height: 400px;
                overflow-y: auto;
            }
            .error-label {
                font-weight: bold;
                color: #721c24;
            }
        </style>
    </head>

    <body class="error-page">
        <div class="error-container">
            <h1>⚠️ Error</h1>
            <p>Something went wrong. Please try again.</p>

            <div class="error-details">
                <h3>Error Details:</h3>

                <%
                    // Obtener información del error
                    Integer statusCode = (Integer) request.getAttribute("jakarta.servlet.error.status_code");
                    String message = (String) request.getAttribute("jakarta.servlet.error.message");
                    String requestUri = (String) request.getAttribute("jakarta.servlet.error.request_uri");
                    Throwable throwable = (Throwable) request.getAttribute("jakarta.servlet.error.exception");

                    // Fallback para servidores que usan javax en lugar de jakarta
                    if (statusCode == null) {
                        statusCode = (Integer) request.getAttribute("javax.servlet.error.status_code");
                        message = (String) request.getAttribute("javax.servlet.error.message");
                        requestUri = (String) request.getAttribute("javax.servlet.error.request_uri");
                        throwable = (Throwable) request.getAttribute("javax.servlet.error.exception");
                    }

                    if (statusCode != null) {
                %>
                    <p><span class="error-label">Status Code:</span> <%= statusCode %></p>
                <%
                    }

                    if (message != null && !message.isEmpty()) {
                %>
                    <p><span class="error-label">Message:</span> <%= message %></p>
                <%
                    }

                    if (requestUri != null) {
                %>
                    <p><span class="error-label">Request URI:</span> <%= requestUri %></p>
                <%
                    }

                    if (throwable != null) {
                %>
                    <p><span class="error-label">Exception:</span> <%= throwable.getClass().getName() %></p>
                    <p><span class="error-label">Exception Message:</span> <%= throwable.getMessage() %></p>

                    <p><span class="error-label">Stack Trace:</span></p>
                    <pre><%
                        StringWriter sw = new StringWriter();
                        PrintWriter pw = new PrintWriter(sw);
                        throwable.printStackTrace(pw);
                        out.print(sw.toString());
                    %></pre>
                <%
                    }
                %>
            </div>

            <a href="<%= request.getContextPath() %>/" class="btn btn-primary">Go Home</a>
        </div>
    </body>

    </html>