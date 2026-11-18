package com.sharewise.identity.api;

import com.sharewise.identity.application.AccountService;
import com.sharewise.identity.application.CurrentAccount;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Runs before every controller. Reads the "Authorization: Bearer <token>" header,
 * finds the logged-in account and stores it in the request (CurrentAccount.REQUEST_ATTRIBUTE).
 * Requests without a valid session get 401, except the public endpoints listed below.
 */
@Component
public class AuthenticationFilter extends OncePerRequestFilter {

    private final AccountService accounts;

    public AuthenticationFilter(AccountService accounts) {
        this.accounts = accounts;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean invitationPreview = "GET".equals(request.getMethod()) && path.matches("^/invitations/[^/]+$");
        return "OPTIONS".equals(request.getMethod())
                || path.equals("/auth/register")
                || path.equals("/auth/login")
                || path.equals("/auth/logout")
                || path.startsWith("/api/health")
                || path.startsWith("/h2-console")
                || path.equals("/error")
                || invitationPreview;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<CurrentAccount> account = accounts.authenticate(bearerToken(request));
        if (account.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Please log in to continue\"}");
            return;
        }
        request.setAttribute(CurrentAccount.REQUEST_ATTRIBUTE, account.get());
        chain.doFilter(request, response);
    }

    static String bearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        return header.substring("Bearer ".length()).trim();
    }
}
