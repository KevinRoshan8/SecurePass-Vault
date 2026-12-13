package services;

import analyzer.DictionaryChecker;
import analyzer.PasswordAnalyzer;
import analyzer.StrengthReport;
import authentication.AuthenticationManager;
import authentication.Session;
import breach.BreachChecker;
import breach.BreachResult;
import storage.FileManager;
import storage.VaultManager;
import utils.Validators;

public class AuthService {

    public record AuthResult(boolean success, String message, Session session) {}

    public record PasswordValidation(
            boolean minLength,
            boolean hasUpper,
            boolean hasLower,
            boolean hasDigit,
            boolean hasSpecial,
            boolean notCommon,
            boolean strong
    ) {
        public boolean allLocalPassed() {
            return minLength && hasUpper && hasLower && hasDigit && hasSpecial && notCommon && strong;
        }
    }

    private final PasswordAnalyzer analyzer = new PasswordAnalyzer();
    private final BreachChecker breachChecker = new BreachChecker();
    private final DictionaryChecker dictionaryChecker = new DictionaryChecker();
    private final AuditService auditService;

    public AuthService() {
        this.auditService = new AuditService();
    }

    public AuthService(AuditService auditService) {
        this.auditService = auditService != null ? auditService : new AuditService();
    }

    public AuditService getAuditService() {
        return auditService;
    }

    public boolean hasRegisteredUsers() {
        return !FileManager.loadUserRegistry().isEmpty();
    }

    /**
     * Checks master password against local security constraints without external API calls.
     */
    public PasswordValidation validateLocalPassword(String password) {
        if (password == null) {
            return new PasswordValidation(false, false, false, false, false, false, false);
        }

        boolean minLength = password.length() >= 12;
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }

        boolean isCommon = dictionaryChecker.isCommonPassword(password);
        boolean notCommon = !isCommon;

        StrengthReport report = analyzer.analyze(password);
        boolean strong = report.getScore() >= 70 && !isCommon;

        return new PasswordValidation(minLength, hasUpper, hasLower, hasDigit, hasSpecial, notCommon, strong);
    }

    /**
     * Checks master password against HIBP breach repository using k-anonymity.
     */
    public BreachResult verifyPasswordBreach(String password) {
        return breachChecker.checkPassword(password);
    }

    /**
     * Strict master password registration enforcing all UX, security, and breach checks.
     */
    public AuthResult register(String username, String password) {
        if (username == null || username.isBlank()) {
            return new AuthResult(false, "Username cannot be empty.", null);
        }
        String cleanUsername = username.strip();
        if (!Validators.isValidUsername(cleanUsername)) {
            return new AuthResult(false, "Username must be 3-20 characters (alphanumeric, dot, dash, underscore).", null);
        }
        if (password == null || password.isBlank()) {
            return new AuthResult(false, "Master password cannot be empty.", null);
        }

        // 1. Enforce local password security requirements
        PasswordValidation val = validateLocalPassword(password);
        if (!val.minLength()) {
            return new AuthResult(false, "Master password must be at least 12 characters long.", null);
        }
        if (!val.hasUpper()) {
            return new AuthResult(false, "Master password must contain at least one uppercase letter (A-Z).", null);
        }
        if (!val.hasLower()) {
            return new AuthResult(false, "Master password must contain at least one lowercase letter (a-z).", null);
        }
        if (!val.hasDigit()) {
            return new AuthResult(false, "Master password must contain at least one number (0-9).", null);
        }
        if (!val.hasSpecial()) {
            return new AuthResult(false, "Master password must contain at least one special character (!@#$%...).", null);
        }
        if (!val.notCommon()) {
            return new AuthResult(false, "Master password rejected: This is a known common weak password.", null);
        }
        if (!val.strong()) {
            return new AuthResult(false, "Master password is too weak. Ensure high complexity and sufficient entropy.", null);
        }

        // 2. Enforce HIBP k-anonymity breach check
        BreachResult breachResult = verifyPasswordBreach(password);
        // Offline checks are unverified, not proof of safety. Local policy still applies.
        if (breachResult.isBreached()) {
            return new AuthResult(false, "Master password rejected: This password has appeared in known breach data. Choose a different master password.", null);
        }

        try {
            boolean success = AuthenticationManager.register(cleanUsername, password);
            if (!success) {
                return new AuthResult(false, "Username '" + cleanUsername + "' is already registered.", null);
            }

            auditService.logAuthentication(cleanUsername, true, "Master vault initialized and registered");

            // Auto login after registration
            Session session = AuthenticationManager.login(cleanUsername, password);
            if (session != null) {
                VaultManager vaultManager = new VaultManager(session);
                AppState.getInstance().setSession(session, vaultManager);
                return new AuthResult(true, "Registration successful!", session);
            }
            return new AuthResult(true, "Registration successful! Please log in.", null);
        } catch (Exception e) {
            return new AuthResult(false, "Registration failed: " + e.getMessage(), null);
        }
    }

    public AuthResult login(String username, String password) {
        if (username == null || username.isBlank()) {
            return new AuthResult(false, "Username cannot be empty.", null);
        }
        if (password == null || password.isBlank()) {
            return new AuthResult(false, "Password cannot be empty.", null);
        }

        String cleanUsername = username.strip();
        try {
            Session session = AuthenticationManager.login(cleanUsername, password);
            if (session == null) {
                auditService.logAuthentication(cleanUsername, false, "Invalid credentials entered");
                return new AuthResult(false, "Invalid username or master password.", null);
            }
            VaultManager vaultManager = new VaultManager(session);
            auditService.logAuthentication(cleanUsername, true, "Successful login");
            AppState.getInstance().setSession(session, vaultManager);
            return new AuthResult(true, "Login successful.", session);
        } catch (Exception e) {
            // Do not write audit data after a failed integrity check.
            return new AuthResult(false, "Authentication error: " + e.getMessage(), null);
        }
    }

    public void logout() {
        Session session = AppState.getInstance().getCurrentSession();
        AppState.getInstance().logout();
        if (session != null) {
            try { auditService.logLogout(session.getUsername()); }
            catch (IllegalStateException ignored) { /* An unreadable registry must not prevent locking. */ }
        }
    }
}
