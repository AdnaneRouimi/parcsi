package com.BAM.parcflow.utilisateur;

import com.BAM.parcflow.security.JwtService;
import com.BAM.parcflow.security.CustomUserDetailsService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthentificationService authService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public AuthController(
            AuthentificationService authService,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            CustomUserDetailsService userDetailsService) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    // ==================== ENDPOINT DE CONNEXION AVEC JWT ====================

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        try {

            Optional<UtilisateurDTO> userOpt = authService.login(request.getEmail(), request.getPassword());


            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Email ou mot de passe incorrect"));
            }


            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
            

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();


            String token = jwtService.generateToken(userDetails);


            UtilisateurDTO user = userOpt.get();


            Map<String, Object> response = new HashMap<>();
            response.put("token", token);
            response.put("type", "Bearer");
            response.put("user", user);


            response.put("expiresIn", 86400000); // 24h en ms

            return ResponseEntity.ok(response);

        } catch (CompteInactifException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            // En cas d'échec de l'authentification
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    // ==================== NOUVEL ENDPOINT: Rafraîchir le token ====================

    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@RequestBody Map<String, String> request) {
        try {
            String oldToken = request.get("token");
            if (oldToken == null || oldToken.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Token manquant"));
            }


            String email = jwtService.extractUsername(oldToken);


            UserDetails userDetails = userDetailsService.loadUserByUsername(email);


            if (jwtService.validateToken(oldToken, userDetails)) {

                String newToken = jwtService.generateToken(userDetails);

                Map<String, Object> response = new HashMap<>();
                response.put("token", newToken);
                response.put("type", "Bearer");

                return ResponseEntity.ok(response);
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Token invalide ou expiré"));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Impossible de rafraîchir le token"));
        }
    }

    // ==================== NOUVEL ENDPOINT: Valider le token ====================

    @PostMapping("/validate-token")
    public ResponseEntity<?> validateToken(@RequestBody Map<String, String> request) {
        try {
            String token = request.get("token");
            if (token == null || token.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Token manquant"));
            }

            String email = jwtService.extractUsername(token);
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);

            boolean isValid = jwtService.validateToken(token, userDetails);

            return ResponseEntity.ok(Map.of(
                    "valid", isValid,
                    "email", email
            ));
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("valid", false));
        }
    }

    // ==================== GESTION DES EXCEPTIONS (conservées) ====================

    @ExceptionHandler(CompteInactifException.class)
    public ResponseEntity<?> handleCompteInactif(CompteInactifException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> handleIllegalArgument(IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleGenericException(Exception e) {
        e.printStackTrace(); // Pour le débogage
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Une erreur inattendue s'est produite"));
    }
}