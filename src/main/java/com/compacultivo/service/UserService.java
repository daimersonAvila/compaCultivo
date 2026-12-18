package com.compacultivo.service;

import com.compacultivo.Entity.Role;
import com.compacultivo.Entity.SubscriptionStatus;
import com.compacultivo.Entity.User;
import com.compacultivo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {

    // Días de acceso que se dan cuando el administrador aprueba a alguien
    private static final int ACCESS_DAYS = 30;

    private final UserRepository userRepository;

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public User activate(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        user.setActive(true);
        user.setSubscriptionStatus(SubscriptionStatus.ACTIVE);
        user.setSubscriptionEndDate(LocalDateTime.now().plusDays(ACCESS_DAYS));
        return userRepository.save(user);
    }

    public User deactivate(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        user.setActive(false);
        user.setSubscriptionStatus(SubscriptionStatus.EXPIRED);
        return userRepository.save(user);
    }

    public User changeRole(Long userId, Role role) {
        User user = userRepository.findById(userId).orElseThrow();
        user.setRole(role);
        return userRepository.save(user);
    }

    public User activateByEmail(String email) {
        User user = userRepository.findByEmail(email).orElseThrow();
        return activate(user.getId());
    }

    // Aprueba un correo SIN que la persona haya pagado ni iniciado sesión.
    // - Si el correo ya existe, lo activa.
    // - Si no existe, crea el registro ya activo: cuando la persona entre con Google,
    //   CustomOAuth2UserService la encuentra por correo y conserva el acceso.
    public User preapproveEmail(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User nuevo = new User();
            nuevo.setEmail(email);
            nuevo.setRole(Role.USER);
            return nuevo;
        });
        user.setActive(true);
        user.setSubscriptionStatus(SubscriptionStatus.ACTIVE);
        user.setSubscriptionEndDate(LocalDateTime.now().plusDays(ACCESS_DAYS));
        return userRepository.save(user);
    }

    // Quita espacios y pasa a minúsculas para que coincida con el correo de Google
    static String normalizeEmail(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            throw new IllegalArgumentException("Escribe un correo");
        }
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("El correo no es válido: " + rawEmail.trim());
        }
        return email;
    }
}
