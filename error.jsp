<%@ page contentType="text/html;charset=UTF-8" language="java" %>
    <!DOCTYPE html>
    <html lang="en">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Error - JAM-RAFT</title>
        <link rel="stylesheet" href="<%= request.getContextPath() %>/css/styles.css">
    </head>

    <body class="error-page">
        <div class="error-container">
            <h1>⚠️ Error</h1>
            <p>Something went wrong. Please try again.</p>
            <a href="<%= request.getContextPath() %>/" class="btn btn-primary">Go Home</a>
        </div>
    </body>

    </html>