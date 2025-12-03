package com.jamraft.controller;

import com.jamraft.dao.UserDAO;
import com.jamraft.model.User;
import com.jamraft.service.raft.RaftService;
import com.jamraft.util.PasswordUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;

import java.io.IOException;

/**
 * Login servlet - handles user authentication
 */
public class LoginServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    // private final RaftService raftService = RaftService.getInstance(); // Moved
    // to doPost

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        try {
            // Initialize RaftService here to catch potential initialization errors
            RaftService raftService = RaftService.getInstance();

            String username = request.getParameter("username");
            String password = request.getParameter("password");

            if (username == null || password == null || username.trim().isEmpty() || password.trim().isEmpty()) {
                request.setAttribute("error", "Username and password are required");
                request.getRequestDispatcher("/login.jsp").forward(request, response);
                return;
            }

            User user = userDAO.findByUsername(username);

            if (user != null && PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
                // Create session
                HttpSession session = request.getSession();
                session.setAttribute("userId", user.getUserId());
                session.setAttribute("username", user.getUsername());

                // Register node in Raft cluster
                raftService.registerNode(user.getUserId());

                System.out.println("User logged in: " + username + " (ID: " + user.getUserId() + ")");

                // Redirect to dashboard
                response.sendRedirect(request.getContextPath() + "/dashboard");
            } else {
                request.setAttribute("error", "Invalid username or password");
                request.getRequestDispatcher("/login.jsp").forward(request, response);
            }
        } catch (Throwable e) {
            e.printStackTrace();
            // Log to file
            try {
                String logPath = getServletContext().getRealPath("/") + "error_log.txt";
                java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.FileWriter(logPath, true));
                pw.println("Login Error at " + new java.util.Date());
                e.printStackTrace(pw);
                pw.close();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            throw new ServletException("Login failed", e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
    }
}
