<%@ page contentType="text/html;charset=UTF-8" language="java" %>
    <!DOCTYPE html>
    <html>

    <head>
        <title>Server Info</title>
    </head>

    <body>
        <h1>Server Information</h1>
        <p><strong>Server Info:</strong>
            <%= application.getServerInfo() %>
        </p>
        <p><strong>Servlet Version:</strong>
            <%= application.getMajorVersion() %>.<%= application.getMinorVersion() %>
        </p>
        <p><strong>Java Version:</strong>
            <%= System.getProperty("java.version") %>
        </p>
    </body>

    </html>